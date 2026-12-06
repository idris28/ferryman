package dev.ferryman.errors;

import dev.ferryman.errors.BuildError.Kind;
import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Turns Maven output into {@link BuildError}s.
 *
 * <p>Every {@code [ERROR]} line ends up in exactly one error's {@code rawExcerpt}: either as part of a parsed
 * error, attached to the error it repeats or explains (Maven's closing "Failed to execute goal" block, the test
 * summary), or as an {@link Kind#OTHER} error of its own. Nothing is dropped. {@code [INFO]} and
 * {@code [WARNING]} lines are not errors.
 */
public final class MavenErrorParser {

    /** Where the sandbox mounts the project; paths under it are reported relative to it. */
    public static final String SANDBOX_ROOT = "/work";

    static final String ERROR = "[ERROR]";

    // javac
    private static final Pattern JAVAC = Pattern.compile("^\\[ERROR\\] (.+?\\.java):\\[(\\d+),(\\d+)\\] (.*)$");
    private static final Pattern JAVAC_DETAIL = Pattern.compile("^(?:\\[ERROR\\])?\\s{2,}(symbol|location|required|found|reason):\\s+(.*)$");
    /** kotlinc through kotlin-maven-plugin 2.x: {@code [ERROR] file:///work/src/A.kt:13:26 Unresolved reference 'X'.} */
    private static final Pattern KOTLINC = Pattern.compile("^\\[ERROR\\] (?:e: )?file://(/.+?\\.kts?):(\\d+):(\\d+) (.*)$");
    private static final Pattern QUOTED_NAME = Pattern.compile("'([^']+)'");
    private static final Pattern MISSING_PACKAGE = Pattern.compile("^package (\\S+) does not exist$");
    private static final String COMPILATION_ERROR_HEADER = "[ERROR] COMPILATION ERROR";

    // Surefire / Failsafe
    private static final Pattern TEST_START =
            Pattern.compile("^\\[ERROR\\] (\\S.*?) -- Time elapsed: .*<<< (?:FAILURE|ERROR)!\\s*$");
    private static final Pattern CLASS_SUMMARY =
            Pattern.compile("^\\[ERROR\\] Tests run: .*<<< (?:FAILURE|ERROR)! -- in (\\S+)\\s*$");
    private static final Pattern RESULTS_SUMMARY = Pattern.compile(
            "^\\[(?:ERROR|WARNING|INFO)\\] Tests run: \\d+, Failures: \\d+, Errors: \\d+, Skipped: \\d+(?:, Flakes: \\d+)?\\s*$");
    private static final Pattern RESULTS_ITEM = Pattern.compile("^\\[ERROR\\]\\s{2,}([\\w$]+)\\.([\\w$]+)[:\\s(»].*$");
    private static final Pattern RESULTS_RERUN = Pattern.compile("^\\[ERROR\\]\\s{2,}Run \\d+: .*$");

    // goals
    private static final Pattern GOAL = Pattern.compile(
            "^\\[ERROR\\] Failed to execute goal (?:(\\S+) (?:\\(([^)]*)\\) )?)?on project (\\S+): ?(.*)$");
    private static final Pattern LISTED_FILE = Pattern.compile("^\\[ERROR\\]\\s+\\* (\\S.*)$");

    // dependencies
    private static final Pattern MISSING_ARTIFACT =
            Pattern.compile("(Could not (?:find|transfer) artifact ([\\w.-]+):([\\w.-]+):\\S+ .*)$");
    private static final Pattern DEPENDENCY_LINE = Pattern.compile("^\\[ERROR\\]\\s*dependency: ([\\w.-]+):([\\w.-]+):.*$");
    private static final String POM_PROBLEMS = "[ERROR] [ERROR] Some problems were encountered while processing the POMs:";
    private static final Pattern POM_PROBLEM = Pattern.compile("^\\[ERROR\\]\\s+(.+?) @ line (\\d+), column (\\d+)\\s*$");
    private static final Pattern POM_PROJECT = Pattern.compile("^\\[ERROR\\]\\s+The project \\S+ \\((.+)\\) has \\d+ errors?\\s*$");
    private static final Pattern COORDINATES_FOR = Pattern.compile("for ([\\w.-]+):([\\w.-]+)(?::[\\w.-]+)*");
    private static final Pattern DEPENDENCY_PROBLEM = Pattern.compile(
            "dependencies\\.dependency|dependencyManagement|Non-resolvable|Could not (?:find|transfer) artifact|parent");

    private final String projectRoot;
    private final List<String> appPackages;

    /** For output from the sandbox, where the project is at {@value #SANDBOX_ROOT}. */
    public MavenErrorParser() {
        this(SANDBOX_ROOT, List.of());
    }

    /**
     * @param projectRoot absolute path of the project in the output; paths under it are made relative
     * @param appPackages packages of the project's own code, used to find the first app frame of a stack
     *                    trace; when empty, the first frame outside well-known libraries is used
     */
    public MavenErrorParser(String projectRoot, Collection<String> appPackages) {
        this.projectRoot = stripTrailingSlash(Objects.requireNonNull(projectRoot, "projectRoot"));
        this.appPackages = List.copyOf(appPackages);
    }

    public List<BuildError> parse(String output) {
        return new Run(output.lines().toList()).parse();
    }

    String relative(String path) {
        String prefix = projectRoot + "/";
        return path.startsWith(prefix) ? path.substring(prefix.length()) : path;
    }

    static String withoutPrefix(String line) {
        return line.startsWith(ERROR) ? line.substring(ERROR.length()).strip() : line.strip();
    }

    private static String stripTrailingSlash(String path) {
        return path.endsWith("/") ? path.substring(0, path.length() - 1) : path;
    }

    /** One pass over the output. */
    private final class Run {

        private final List<String> lines;
        private final List<Draft> drafts = new ArrayList<>();
        private final Map<String, Draft> compileErrors = new LinkedHashMap<>();
        private final Map<String, Draft> testErrors = new LinkedHashMap<>();
        private final List<Draft> goals = new ArrayList<>();

        /** Lines that belong with the first error of a kind, e.g. headers and summaries. */
        private final Map<Kind, List<Integer>> toFirstOfKind = new EnumMap<>(Kind.class);
        /** Per-class "Tests run: ... -- in X" lines, keyed by line index, to the first failed test of class X. */
        private final Map<Integer, String> toTestClass = new LinkedHashMap<>();
        /** Results items such as "FooTest.bar:12 ...", keyed by line index, to the failed test FooTest.bar. */
        private final Map<Integer, String> toTestName = new LinkedHashMap<>();

        private Draft goal;
        private PomProblems pomProblems;
        private final List<PomProblems> allPomProblems = new ArrayList<>();
        private boolean inResults;
        private String lastResultsItem;

        Run(List<String> lines) {
            this.lines = lines;
        }

        List<BuildError> parse() {
            for (int i = 0; i < lines.size(); i++) {
                String line = lines.get(i);
                if (line.startsWith(ERROR)) {
                    i = onError(i);
                } else if (line.startsWith("[INFO]") || line.startsWith("[WARNING]")) {
                    goal = null;
                    pomProblems = null;
                    if (line.startsWith("[INFO] Results:")) {
                        inResults = true;
                    } else if (RESULTS_SUMMARY.matcher(line).matches()) {
                        inResults = false;
                    }
                } else if (goal != null && !line.isBlank()) {
                    goal.lines.add(i);
                } else if (pomProblems != null && !line.isBlank()) {
                    pomProblems.continuation(i);
                }
            }
            finish();
            return drafts.stream().filter(d -> d.absorbedInto == null).map(d -> d.build(lines)).toList();
        }

        /** Handles the {@code [ERROR]} line at {@code i}; returns the index of the last line it consumed. */
        private int onError(int i) {
            String line = lines.get(i);
            Matcher javac = JAVAC.matcher(line);
            if (javac.matches()) {
                return onJavac(i, javac);
            }
            Matcher kotlinc = KOTLINC.matcher(line);
            if (kotlinc.matches()) {
                Matcher quoted = QUOTED_NAME.matcher(kotlinc.group(4));
                return compileError(List.of(i), relative(kotlinc.group(1)), kotlinc.group(2), kotlinc.group(3),
                        kotlinc.group(4).strip(), quoted.find() ? quoted.group(1) : null, i);
            }
            Matcher goalStart = GOAL.matcher(line);
            if (goalStart.matches()) {
                goal = new Draft(Kind.OTHER, goalStart.group(4).strip());
                goal.symbol = goalStart.group(1);
                goal.lines.add(i);
                goals.add(goal);
                drafts.add(goal);
                return i;
            }
            if (goal != null) {
                goal.lines.add(i);
                return i;
            }
            if (line.startsWith(POM_PROBLEMS)) {
                pomProblems = new PomProblems(i);
                allPomProblems.add(pomProblems);
                return i;
            }
            if (pomProblems != null) {
                pomProblems.add(i, line);
                return i;
            }
            Matcher testStart = TEST_START.matcher(line);
            if (testStart.matches()) {
                return onTest(i, testStart.group(1));
            }
            Matcher classSummary = CLASS_SUMMARY.matcher(line);
            if (classSummary.matches()) {
                toTestClass.put(i, classSummary.group(1));
                return i;
            }
            if (inResults && onResults(i, line)) {
                return i;
            }
            if (line.startsWith(COMPILATION_ERROR_HEADER)) {
                toFirst(Kind.COMPILE, i);
                return i;
            }
            other(i);
            return i;
        }

        private boolean onResults(int i, String line) {
            if (RESULTS_SUMMARY.matcher(line).matches()) {
                inResults = false;
                toFirst(Kind.TEST, i);
                return true;
            }
            if (line.equals("[ERROR] Failures: ") || line.equals("[ERROR] Errors: ")
                    || line.equals("[ERROR] Failures:") || line.equals("[ERROR] Errors:")) {
                toFirst(Kind.TEST, i);
                return true;
            }
            Matcher item = RESULTS_ITEM.matcher(line);
            Optional<String> known = knownTestItem(line);
            if (known.isPresent()) {
                lastResultsItem = known.get();
                toTestName.put(i, lastResultsItem);
                return true;
            }
            if (RESULTS_RERUN.matcher(line).matches() && lastResultsItem != null) {
                toTestName.put(i, lastResultsItem);
                return true;
            }
            if (item.matches()) {
                lastResultsItem = item.group(1) + "." + item.group(2);
                toTestName.put(i, lastResultsItem);
                return true;
            }
            return false;
        }

        /**
         * A results item that names a failed test found earlier, matched by its whole name, so Kotlin test names
         * with spaces ({@code ShipsTest.finds one ship » ...}) are read too. The longest match wins.
         */
        private Optional<String> knownTestItem(String line) {
            if (!line.matches("^\\[ERROR\\]\\s{2,}\\S.*")) {
                return Optional.empty();
            }
            String text = withoutPrefix(line);
            return testErrors.values().stream().map(d -> simpleTestName(d.symbol))
                    .filter(name -> text.startsWith(name) && (text.length() == name.length()
                            || ":( »".indexOf(text.charAt(name.length())) >= 0))
                    .max(java.util.Comparator.comparingInt(String::length));
        }

        private int onJavac(int i, Matcher javac) {
            List<Integer> raw = new ArrayList<>(List.of(i));
            String symbol = null;
            int j = i + 1;
            while (j < lines.size()) {
                Matcher detail = JAVAC_DETAIL.matcher(lines.get(j));
                if (!detail.matches()) {
                    break;
                }
                if (detail.group(1).equals("symbol")) {
                    symbol = detail.group(2).strip();
                }
                raw.add(j);
                j++;
            }
            String message = javac.group(4).strip();
            Matcher missingPackage = MISSING_PACKAGE.matcher(message);
            if (symbol == null && missingPackage.matches()) {
                symbol = missingPackage.group(1);
            }

            return compileError(raw, relative(javac.group(1)), javac.group(2), javac.group(3), message, symbol, j - 1);
        }

        /** A javac or kotlinc error; returns {@code last}, the index of the last line it consumed. */
        private int compileError(List<Integer> raw, String file, String line, String column, String message,
                String symbol, int last) {
            String key = file + ":" + line + ":" + column + ":" + message;
            Draft existing = compileErrors.get(key);
            if (existing != null) {
                // Maven repeats every compiler error in its "Failed to execute goal" summary.
                existing.lines.addAll(raw);
            } else {
                Draft draft = new Draft(Kind.COMPILE, message);
                draft.file = file;
                draft.line = Integer.valueOf(line);
                draft.column = Integer.valueOf(column);
                draft.symbol = symbol;
                draft.lines.addAll(raw);
                compileErrors.put(key, draft);
                drafts.add(draft);
            }
            return last;
        }

        /**
         * A failed test: the start line, the exception and its stack trace up to the next Maven log line. Blank
         * lines inside are kept (AssertJ messages contain them); trailing blank lines are not.
         */
        private int onTest(int i, String name) {
            int j = i + 1;
            while (j < lines.size() && !lines.get(j).startsWith("[")) {
                j++;
            }
            while (j > i + 1 && lines.get(j - 1).isBlank()) {
                j--;
            }
            StackTrace trace = StackTrace.parse(lines.subList(i + 1, j));
            String[] classAndMethod = splitTestName(name);

            Draft draft = new Draft(Kind.TEST, trace.exception().isEmpty() ? withoutPrefix(lines.get(i)) : trace.exception());
            draft.symbol = classAndMethod[1] == null ? classAndMethod[0] : classAndMethod[0] + "#" + classAndMethod[1];
            trace.firstFrameIn(appPackages).ifPresent(frame -> {
                draft.file = frame.sourcePath();
                draft.line = frame.line();
            });
            for (int k = i; k < j; k++) {
                draft.lines.add(k);
            }
            testErrors.put(draft.symbol, draft);
            drafts.add(draft);
            return j - 1;
        }

        private void finish() {
            allPomProblems.forEach(PomProblems::finish);
            Draft firstCompile = first(Kind.COMPILE);
            Draft firstTest = first(Kind.TEST);
            for (Draft goalDraft : goals) {
                String plugin = goalDraft.symbol == null ? "" : goalDraft.symbol;
                if (goalDraft.message.contains("Could not resolve dependencies")
                        || goalDraft.message.contains("Failed to collect dependencies")) {
                    splitDependencyGoal(goalDraft);
                } else if ((plugin.contains("maven-compiler-plugin") || plugin.contains("kotlin-maven-plugin"))
                        && firstCompile != null) {
                    goalDraft.absorbInto(firstCompile);
                } else if ((plugin.contains("maven-surefire-plugin") || plugin.contains("maven-failsafe-plugin"))
                        && firstTest != null) {
                    goalDraft.absorbInto(firstTest);
                } else {
                    describeOtherGoal(goalDraft);
                }
            }
            toTestClass.forEach((index, className) -> attach(index, testErrors.values().stream()
                    .filter(d -> d.symbol.equals(className) || d.symbol.startsWith(className + "#"))
                    .findFirst()
                    .orElse(null)));
            toTestName.forEach((index, simpleName) -> attach(index, testErrors.values().stream()
                    .filter(d -> simpleTestName(d.symbol).equals(simpleName))
                    .findFirst()
                    .orElse(null)));
            toFirstOfKind.forEach((kind, indexes) -> indexes.forEach(index -> attach(index, first(kind))));
        }

        /**
         * "Could not resolve dependencies": one DEPENDENCY error per missing artifact, in place of the goal block.
         * The rest of the block goes with the first of them.
         */
        private void splitDependencyGoal(Draft goalDraft) {
            Map<String, Draft> byArtifact = new LinkedHashMap<>();
            Integer pendingDependencyLine = null;
            for (int index : goalDraft.lines) {
                String line = lines.get(index);
                if (DEPENDENCY_LINE.matcher(line).matches()) {
                    pendingDependencyLine = index;
                    continue;
                }
                Matcher missing = MISSING_ARTIFACT.matcher(line);
                if (missing.find()) {
                    String coordinates = missing.group(2) + ":" + missing.group(3);
                    Draft draft = byArtifact.computeIfAbsent(coordinates, c -> {
                        Draft d = new Draft(Kind.DEPENDENCY, missing.group(1).strip());
                        d.symbol = c;
                        return d;
                    });
                    draft.lines.add(index);
                    if (pendingDependencyLine != null) {
                        draft.lines.add(pendingDependencyLine);
                        pendingDependencyLine = null;
                    }
                }
            }
            if (byArtifact.isEmpty()) {
                goalDraft.kind = Kind.DEPENDENCY;
                return;
            }
            List<Draft> dependencies = new ArrayList<>(byArtifact.values());
            dependencies.forEach(d -> goalDraft.lines.removeAll(d.lines));
            drafts.addAll(drafts.indexOf(goalDraft), dependencies);
            goalDraft.absorbInto(dependencies.get(0));
        }

        /** One "Some problems were encountered while processing the POMs" section. */
        private final class PomProblems {

            private final Draft section;
            private final Map<String, Draft> problems = new LinkedHashMap<>();
            private final int position;
            private Draft lastProblem;
            private String file;

            PomProblems(int start) {
                section = new Draft(Kind.OTHER, withoutPrefix(lines.get(start)));
                section.lines.add(start);
                position = drafts.size();
            }

            void add(int index, String line) {
                Matcher project = POM_PROJECT.matcher(line);
                if (project.matches()) {
                    file = relative(project.group(1).strip());
                    section.lines.add(index);
                    lastProblem = null;
                    return;
                }
                Matcher problem = POM_PROBLEM.matcher(line);
                if (!problem.matches()) {
                    section.lines.add(index);
                    lastProblem = null;
                    return;
                }
                String message = problem.group(1).strip();
                String key = message + "@" + problem.group(2) + ":" + problem.group(3);
                lastProblem = problems.computeIfAbsent(key, k -> {
                    Draft draft = new Draft(
                            DEPENDENCY_PROBLEM.matcher(message).find() ? Kind.DEPENDENCY : Kind.OTHER, message);
                    draft.line = Integer.valueOf(problem.group(2));
                    draft.column = Integer.valueOf(problem.group(3));
                    Matcher coordinates = COORDINATES_FOR.matcher(message);
                    Matcher artifact = MISSING_ARTIFACT.matcher(message);
                    if (artifact.find()) {
                        draft.symbol = artifact.group(2) + ":" + artifact.group(3);
                    } else if (coordinates.find()) {
                        draft.symbol = coordinates.group(1) + ":" + coordinates.group(2);
                    }
                    return draft;
                });
                lastProblem.lines.add(index);
            }

            /** Unprefixed lines, such as the " @ " Maven prints under a problem. */
            void continuation(int index) {
                (lastProblem != null ? lastProblem : section).lines.add(index);
            }

            void finish() {
                List<Draft> found = new ArrayList<>(problems.values());
                found.forEach(problem -> problem.file = file);
                if (found.isEmpty()) {
                    drafts.add(Math.min(position, drafts.size()), section);
                    return;
                }
                drafts.addAll(Math.min(position, drafts.size()), found);
                section.absorbInto(found.get(0));
            }
        }

        private void attach(int index, Draft target) {
            if (target != null) {
                target.lines.add(index);
            } else {
                other(index);
            }
        }

        private void toFirst(Kind kind, int index) {
            toFirstOfKind.computeIfAbsent(kind, k -> new ArrayList<>()).add(index);
        }

        private void other(int index) {
            Draft other = new Draft(Kind.OTHER, withoutPrefix(lines.get(index)));
            other.lines.add(index);
            drafts.add(other);
        }

        private void describeOtherGoal(Draft goalDraft) {
            for (int index : goalDraft.lines) {
                Matcher listed = LISTED_FILE.matcher(lines.get(index));
                if (listed.matches()) {
                    goalDraft.file = relative(listed.group(1).strip());
                    break;
                }
            }
        }

        private Draft first(Kind kind) {
            return drafts.stream().filter(d -> d.kind == kind && d.absorbedInto == null).findFirst().orElse(null);
        }
    }

    /**
     * Splits {@code com.example.FooTest.method} into class and method. A name whose last part starts with an
     * upper-case letter is a class-level failure (e.g. in {@code @BeforeAll}) and has no method.
     */
    static String[] splitTestName(String name) {
        int paren = name.indexOf('(');
        int dot = name.lastIndexOf('.', paren < 0 ? name.length() : paren);
        // A Kotlin test name in backticks may start with a capital, but a class name never contains a space.
        if (dot < 0 || (Character.isUpperCase(name.charAt(dot + 1)) && !name.substring(dot + 1).contains(" "))) {
            return new String[] {name, null};
        }
        return new String[] {name.substring(0, dot), name.substring(dot + 1)};
    }

    /** {@code com.example.FooTest#bar} becomes {@code FooTest.bar}, as in Surefire's results summary. */
    static String simpleTestName(String symbol) {
        int hash = symbol.indexOf('#');
        String className = hash < 0 ? symbol : symbol.substring(0, hash);
        String simpleClass = className.substring(className.lastIndexOf('.') + 1);
        if (hash < 0) {
            return simpleClass;
        }
        String method = symbol.substring(hash + 1);
        int paren = method.indexOf('(');
        return simpleClass + "." + (paren < 0 ? method : method.substring(0, paren));
    }
}
