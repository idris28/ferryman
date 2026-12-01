package dev.ferryman.errors;

import dev.ferryman.errors.BuildError.Kind;
import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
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
    private static final Pattern JAVAC_DETAIL = Pattern.compile("^(?:\\[ERROR\\])?\\s{2,}(symbol|location):\\s+(.*)$");
    private static final Pattern MISSING_PACKAGE = Pattern.compile("^package (\\S+) does not exist$");
    private static final String COMPILATION_ERROR_HEADER = "[ERROR] COMPILATION ERROR";

    // Surefire / Failsafe
    private static final Pattern TEST_START =
            Pattern.compile("^\\[ERROR\\] (\\S+) -- Time elapsed: .*<<< (?:FAILURE|ERROR)!\\s*$");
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
                    if (line.startsWith("[INFO] Results:")) {
                        inResults = true;
                    } else if (RESULTS_SUMMARY.matcher(line).matches()) {
                        inResults = false;
                    }
                } else if (goal != null && !line.isBlank()) {
                    goal.lines.add(i);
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

            String file = relative(javac.group(1));
            String key = file + ":" + javac.group(2) + ":" + javac.group(3) + ":" + message;
            Draft existing = compileErrors.get(key);
            if (existing != null) {
                // Maven repeats every compiler error in its "Failed to execute goal" summary.
                existing.lines.addAll(raw);
            } else {
                Draft draft = new Draft(Kind.COMPILE, message);
                draft.file = file;
                draft.line = Integer.valueOf(javac.group(2));
                draft.column = Integer.valueOf(javac.group(3));
                draft.symbol = symbol;
                draft.lines.addAll(raw);
                compileErrors.put(key, draft);
                drafts.add(draft);
            }
            return j - 1;
        }

        /** A failed test: the start line, the exception and its stack trace up to the next blank or log line. */
        private int onTest(int i, String name) {
            int j = i + 1;
            while (j < lines.size() && !lines.get(j).isBlank() && !lines.get(j).startsWith("[")) {
                j++;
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
            Draft firstCompile = first(Kind.COMPILE);
            Draft firstTest = first(Kind.TEST);
            for (Draft goalDraft : goals) {
                String plugin = goalDraft.symbol == null ? "" : goalDraft.symbol;
                if (plugin.contains("maven-compiler-plugin") && firstCompile != null) {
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
        if (dot < 0 || Character.isUpperCase(name.charAt(dot + 1))) {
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
