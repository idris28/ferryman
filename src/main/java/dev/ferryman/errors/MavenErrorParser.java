package dev.ferryman.errors;

import dev.ferryman.errors.BuildError.Kind;
import java.util.ArrayList;
import java.util.Collection;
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

    private static final Pattern JAVAC = Pattern.compile("^\\[ERROR\\] (.+?\\.java):\\[(\\d+),(\\d+)\\] (.*)$");
    private static final Pattern JAVAC_DETAIL = Pattern.compile("^(?:\\[ERROR\\])?\\s{2,}(symbol|location):\\s+(.*)$");
    private static final Pattern MISSING_PACKAGE = Pattern.compile("^package (\\S+) does not exist$");
    private static final Pattern GOAL = Pattern.compile(
            "^\\[ERROR\\] Failed to execute goal (?:(\\S+) (?:\\(([^)]*)\\) )?)?on project (\\S+): ?(.*)$");
    private static final Pattern LISTED_FILE = Pattern.compile("^\\[ERROR\\]\\s+\\* (\\S.*)$");
    private static final String COMPILATION_ERROR_HEADER = "[ERROR] COMPILATION ERROR";

    private final String projectRoot;
    private final List<String> appPackages;

    /** For output from the sandbox, where the project is at {@value #SANDBOX_ROOT}. */
    public MavenErrorParser() {
        this(SANDBOX_ROOT, List.of());
    }

    /**
     * @param projectRoot absolute path of the project in the output; paths under it are made relative
     * @param appPackages packages of the project's own code, used to find the first app frame of a stack trace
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

    List<String> appPackages() {
        return appPackages;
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
        private final List<Draft> goals = new ArrayList<>();
        private final List<Integer> beforeFirstCompile = new ArrayList<>();
        private Draft goal;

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
            if (line.startsWith(COMPILATION_ERROR_HEADER)) {
                beforeFirstCompile.add(i);
                return i;
            }
            Draft other = new Draft(Kind.OTHER, withoutPrefix(line));
            other.lines.add(i);
            drafts.add(other);
            return i;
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

        private void finish() {
            Draft firstCompile = first(Kind.COMPILE);
            if (!beforeFirstCompile.isEmpty()) {
                if (firstCompile != null) {
                    firstCompile.lines.addAll(beforeFirstCompile);
                } else {
                    beforeFirstCompile.forEach(index -> {
                        Draft other = new Draft(Kind.OTHER, withoutPrefix(lines.get(index)));
                        other.lines.add(index);
                        drafts.add(other);
                    });
                }
            }
            for (Draft goalDraft : goals) {
                if (goalDraft.symbol != null && goalDraft.symbol.contains("maven-compiler-plugin") && firstCompile != null) {
                    goalDraft.absorbInto(firstCompile);
                } else {
                    describeOtherGoal(goalDraft);
                }
            }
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
}
