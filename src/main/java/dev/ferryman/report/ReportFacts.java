package dev.ferryman.report;

import dev.ferryman.baseline.TestSummary;
import dev.ferryman.git.DiffStats.FileChange;
import dev.ferryman.runstore.Attempt;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Every fact in the report, worked out in Java from {@code run.json} and {@code attempts.jsonl}. The model only
 * writes the short summary on top, from these facts serialised as JSON; it never decides what goes in the report.
 *
 * @param errorsLeft   errors still in the last build
 * @param lookClosely  changes a reviewer should read line by line, in the order of {@link Concern}
 */
public record ReportFacts(
        String runId,
        String outcome,
        String stopReason,
        String branch,
        String fromVersion,
        String toVersion,
        Tests tests,
        Changes recipe,
        Changes formatter,
        List<KeptPatch> kept,
        List<Blocked> blocked,
        List<String> environment,
        int errorsLeft,
        ModelUse model,
        List<LookClosely> lookClosely) {

    /** Marks a file a Spring Security class uses, in code or a diff. */
    static final String SECURITY_PACKAGE = "org.springframework.security";

    private static final Pattern OPTION = Pattern.compile("^\\s*(?:\\d+[.)]|[-*])\\s+(.+)$");

    public ReportFacts {
        kept = List.copyOf(kept);
        blocked = List.copyOf(blocked);
        environment = List.copyOf(environment);
        lookClosely = List.copyOf(lookClosely);
    }

    /**
     * Tests executed (run minus skipped) before and after: skipped tests aren't compared, since Boot 4 counts
     * some tests Boot 3 didn't report at all (see the petclinic live test). Null when that build never got to
     * the tests.
     */
    public record Tests(Integer executedBefore, Integer executedAfter, TestSummary before, TestSummary after) {

        static Tests of(TestSummary before, TestSummary after) {
            return new Tests(executed(before), executed(after), before, after);
        }

        private static Integer executed(TestSummary tests) {
            return tests == null ? null : tests.testsRun() - tests.skipped();
        }
    }

    /** Files one commit changed. */
    public record Changes(int files, int added, int deleted, List<String> paths) {

        public Changes {
            paths = List.copyOf(paths);
        }

        static Changes of(List<FileChange> changes) {
            return new Changes(changes.size(),
                    changes.stream().mapToInt(FileChange::added).sum(),
                    changes.stream().mapToInt(FileChange::deleted).sum(),
                    changes.stream().map(FileChange::path).toList());
        }
    }

    /**
     * A committed fix-loop change.
     *
     * @param failureClass the class it was fixed as ({@code FORMATTING} for the project formatter)
     * @param error        the error it fixed, e.g. {@code COMPILE SecurityConfig.java}
     * @param files        files the patch changed, relative to the repository (empty for the formatter)
     * @param added        lines the patch added (0 for the formatter, whose changes aren't recorded)
     * @param deleted      lines the patch deleted
     * @param why          the patch's WHY line
     * @param attempts     fix attempts on this error, including the kept one
     * @param call         the model call that wrote it (0 for the formatter)
     */
    public record KeptPatch(String failureClass, String error, List<String> files, int added, int deleted, String why,
            int attempts, int call, BigDecimal costUsd, List<String> flags) {

        public KeptPatch {
            files = List.copyOf(files);
            flags = List.copyOf(flags);
        }
    }

    /**
     * An error a person has to decide on.
     *
     * @param error   e.g. {@code TEST PlatformTest.java:14}
     * @param reason  why Ferryman stopped, without the options
     * @param options numbered choices, when the model gave any
     */
    public record Blocked(String error, String reason, List<String> options) {

        public Blocked {
            options = List.copyOf(options);
        }
    }

    /** Model calls, in all and per step ({@code classify}, {@code fix}, {@code report}). */
    public record ModelUse(int calls, BigDecimal costUsd, long inputTokens, long outputTokens, List<Step> steps) {

        public ModelUse {
            steps = List.copyOf(steps);
        }

        public record Step(String step, int calls, BigDecimal costUsd) {}
    }

    /** Why a change is in "Look closely", in the order the report lists them. */
    public enum Concern {
        SECURITY("Security-related"),
        POM("pom.xml"),
        TEST_FILE("Test file"),
        TEST_FIXED_IN_MAIN_CODE("Main code changed to fix a test failure");

        private final String title;

        Concern(String title) {
            this.title = title;
        }

        public String title() {
            return title;
        }
    }

    /**
     * One file a reviewer should read.
     *
     * @param changedBy what changed it, e.g. {@code recipe}, {@code Stage 1b formatter}, {@code patch (call 2, SPRING_SECURITY_7)}
     */
    public record LookClosely(Concern concern, String file, List<String> changedBy) {

        public LookClosely {
            changedBy = List.copyOf(changedBy);
        }
    }

    /** Builds the facts of one run. */
    public static ReportFacts from(RunFacts run, List<Attempt> attempts) {
        List<KeptPatch> kept = kept(run, attempts);
        return new ReportFacts(
                run.runId(),
                run.outcome(),
                run.stopReason(),
                run.branch(),
                run.fromVersion(),
                run.toVersion(),
                Tests.of(run.testsBefore(), run.testsAfter()),
                Changes.of(run.recipeChanges()),
                Changes.of(run.formatterChanges()),
                kept,
                run.blocked().stream().map(ReportFacts::blocked).toList(),
                run.environment(),
                run.errorsLeft(),
                modelUse(attempts),
                lookClosely(run, kept, attempts));
    }

    private static List<KeptPatch> kept(RunFacts run, List<Attempt> attempts) {
        List<KeptPatch> kept = new ArrayList<>();
        Map<String, Integer> tries = new LinkedHashMap<>();
        for (Attempt attempt : attempts) {
            if (attempt.step().equals(Attempt.FIX)) {
                tries.merge(attempt.errorKey(), 1, Integer::sum);
            }
            boolean fixKept = attempt.step().equals(Attempt.FIX) && attempt.outcome() == Attempt.Outcome.KEPT;
            boolean formatKept = attempt.step().equals(Attempt.FORMAT) && attempt.outcome() == Attempt.Outcome.KEPT;
            if (fixKept || formatKept) {
                kept.add(new KeptPatch(
                        attempt.failureClass(),
                        errorLabel(attempt.errorKey()),
                        diffFiles(attempt.diff()).stream().map(run::inRepository).toList(),
                        diffLines(attempt.diff(), '+'),
                        diffLines(attempt.diff(), '-'),
                        attempt.why(),
                        fixKept ? tries.getOrDefault(attempt.errorKey(), 1) : 1,
                        fixKept ? attempt.number() : 0,
                        attempt.costUsd(),
                        attempt.flags()));
            }
        }
        return kept;
    }

    /** {@code COMPILE|src/main/java/demo/A.java|sym|msg} becomes {@code COMPILE A.java}. */
    static String errorLabel(String errorKey) {
        String[] parts = errorKey.split("\\|", -1);
        if (parts.length < 2 || parts[1].isEmpty()) {
            return parts[0];
        }
        return parts[0] + " " + Path.of(parts[1]).getFileName();
    }

    /** The files a unified diff changes (the new path, or the old one for a deletion), in order. */
    static List<String> diffFiles(String diff) {
        Set<String> files = new LinkedHashSet<>();
        String oldPath = null;
        for (String line : diff.split("\\R")) {
            if (line.startsWith("--- ")) {
                oldPath = path(line.substring(4));
            } else if (line.startsWith("+++ ")) {
                String newPath = path(line.substring(4));
                String file = newPath != null ? newPath : oldPath;
                if (file != null) {
                    files.add(file);
                }
            }
        }
        return List.copyOf(files);
    }

    /** Added ({@code '+'}) or deleted ({@code '-'}) lines of a unified diff, without the file headers. */
    static int diffLines(String diff, char sign) {
        String header = sign == '+' ? "+++ " : "--- ";
        return (int) diff.lines().filter(line -> line.startsWith(String.valueOf(sign)) && !line.startsWith(header))
                .count();
    }

    private static String path(String header) {
        String path = header.split("\t")[0].strip();
        if (path.equals("/dev/null")) {
            return null;
        }
        return path.startsWith("a/") || path.startsWith("b/") ? path.substring(2) : path;
    }

    /** {@code TEST PlatformTest.java:14: model says ...: reason\n1. a\n2. b} split into its parts. */
    static Blocked blocked(String line) {
        int colon = line.indexOf(": ");
        String error = colon < 0 ? line : line.substring(0, colon);
        String rest = colon < 0 ? "" : line.substring(colon + 2);
        List<String> reason = new ArrayList<>();
        List<String> options = new ArrayList<>();
        for (String part : rest.split("\\R")) {
            var option = OPTION.matcher(part);
            if (option.matches()) {
                options.add(option.group(1).strip());
            } else if (!part.isBlank()) {
                reason.add(part.strip());
            }
        }
        return new Blocked(error, String.join(" ", reason), options);
    }

    private static ModelUse modelUse(List<Attempt> attempts) {
        Map<String, List<Attempt>> bySteps = new LinkedHashMap<>();
        attempts.stream()
                .filter(ReportFacts::isModelCall)
                .forEach(attempt -> bySteps.computeIfAbsent(attempt.step(), step -> new ArrayList<>()).add(attempt));
        List<ModelUse.Step> steps = bySteps.entrySet().stream()
                .map(entry -> new ModelUse.Step(entry.getKey(), entry.getValue().size(), sum(entry.getValue())))
                .toList();
        List<Attempt> calls = attempts.stream().filter(ReportFacts::isModelCall).toList();
        return new ModelUse(calls.size(), sum(calls),
                calls.stream().mapToLong(Attempt::inputTokens).sum(),
                calls.stream().mapToLong(Attempt::outputTokens).sum(),
                steps);
    }

    private static boolean isModelCall(Attempt attempt) {
        return !attempt.step().equals(Attempt.FORMAT);
    }

    private static BigDecimal sum(List<Attempt> attempts) {
        return attempts.stream().map(Attempt::costUsd).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private static List<LookClosely> lookClosely(RunFacts run, List<KeptPatch> kept, List<Attempt> attempts) {
        Map<Concern, Map<String, List<String>>> found = new LinkedHashMap<>();
        for (Concern concern : Concern.values()) {
            found.put(concern, new LinkedHashMap<>());
        }
        Set<String> security = Set.copyOf(run.securityFiles());

        Map<String, RecipeTestChecks.Check> testChecks = new LinkedHashMap<>();
        run.recipeTestChecks().forEach(check -> testChecks.put(check.file(), check));
        for (FileChange change : run.recipeChanges()) {
            note(found, change.path(), "recipe", security.contains(change.path()));
            RecipeTestChecks.Check check = testChecks.get(change.path());
            if (check != null && isTestFile(change.path())) {
                // Only the test-file entry says what TestGuard found.
                List<String> sources = found.get(Concern.TEST_FILE).get(change.path());
                sources.set(sources.lastIndexOf("recipe"), "recipe; " + check.describe());
            }
        }
        for (FileChange change : run.formatterChanges()) {
            note(found, change.path(), "Stage 1b formatter", security.contains(change.path()));
        }
        for (KeptPatch patch : kept) {
            String source = "patch (call " + patch.call() + ", " + patch.failureClass() + ")";
            String diff = attempts.stream()
                    .filter(attempt -> attempt.number() == patch.call() && attempt.step().equals(Attempt.FIX))
                    .map(Attempt::diff)
                    .findFirst()
                    .orElse("");
            boolean securityPatch = patch.failureClass().equals("SPRING_SECURITY_7") || diff.contains(SECURITY_PACKAGE);
            for (String file : patch.files()) {
                note(found, file, source, securityPatch || security.contains(file));
                if (patch.flags().contains(Attempt.FIXES_TEST_FAILURE) && !isTestFile(file)) {
                    found.get(Concern.TEST_FIXED_IN_MAIN_CODE).computeIfAbsent(file, f -> new ArrayList<>()).add(source);
                }
            }
        }

        List<LookClosely> items = new ArrayList<>();
        found.forEach((concern, files) -> files.forEach(
                (file, sources) -> items.add(new LookClosely(concern, file, sources))));
        return items;
    }

    private static void note(Map<Concern, Map<String, List<String>>> found, String file, String source,
            boolean security) {
        if (security) {
            found.get(Concern.SECURITY).computeIfAbsent(file, f -> new ArrayList<>()).add(source);
        }
        if (file.equals("pom.xml") || file.endsWith("/pom.xml")) {
            found.get(Concern.POM).computeIfAbsent(file, f -> new ArrayList<>()).add(source);
        }
        if (isTestFile(file)) {
            found.get(Concern.TEST_FILE).computeIfAbsent(file, f -> new ArrayList<>()).add(source);
        }
    }

    private static boolean isTestFile(String file) {
        return file.startsWith("src/test/") || file.contains("/src/test/");
    }
}
