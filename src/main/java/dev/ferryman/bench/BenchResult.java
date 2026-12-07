package dev.ferryman.bench;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.json.JsonMapper;
import dev.ferryman.baseline.TestSummary;
import dev.ferryman.errors.BuildError;
import dev.ferryman.fix.FixLoopResult;
import dev.ferryman.runstore.Attempt;
import dev.ferryman.upgrade.UpgradeResult;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

/**
 * One app in one mode of a benchmark run, saved as {@code bench/results/<date>/<app>/<mode>/run.json}.
 *
 * @param compiles            see {@link #compiles(FixLoopResult)}; null when nothing was built
 * @param testsBefore         tests executed (run minus skipped) on the baseline, or null
 * @param testsAfter          tests executed in the last build, or null
 * @param failuresAfter       failures plus errors in the last build, or null
 * @param testGuardRejections patches refused because they removed or weakened a test
 * @param keptByClass         kept patches per failure class ({@code FORMATTING} for the formatter)
 * @param upstream            comparison with the maintainers' Boot 4 upgrade, or null
 * @param detail              why the run stopped, or what went wrong
 * @param excludedTests       tests left out of every build of this app (from {@code exclude_tests})
 * @param classifiedByClass   error groups per failure class, as the classifier put them ({@code FORMATTING} for
 *                            errors the project formatter handled)
 * @param blocked             errors a person must decide on, with the reason
 * @param environment         environment problems the fix loop reported and didn't patch
 * @param ferrymanVersion     the Ferryman version that produced this result ({@code dev} outside a packaged jar);
 *                            null in results written before it was recorded
 */
public record BenchResult(
        String app,
        Mode mode,
        boolean heldout,
        Outcome outcome,
        Boolean compiles,
        Integer testsBefore,
        Integer testsAfter,
        Integer failuresAfter,
        int testGuardRejections,
        Map<String, Integer> keptByClass,
        int modelCalls,
        long inputTokens,
        long outputTokens,
        BigDecimal costUsd,
        long wallClockSeconds,
        UpstreamComparison upstream,
        String detail,
        List<String> excludedTests,
        Map<String, Integer> classifiedByClass,
        List<String> blocked,
        List<String> environment,
        String ferrymanVersion) {

    public static final String FILE = "run.json";

    private static final ObjectMapper JSON = JsonMapper.builder().enable(SerializationFeature.INDENT_OUTPUT).build();

    public enum Mode {
        /** Recipe and project formatter, no model. */
        RECIPE_ONLY("recipe-only"),
        /** Recipe, formatter and the fix loop. */
        FULL("full");

        private final String folder;

        Mode(String folder) {
            this.folder = folder;
        }

        /** The results folder and {@code --mode} value. */
        public String folder() {
            return folder;
        }
    }

    public enum Outcome {
        GREEN,
        /** Recipe-only mode: the upgraded app doesn't compile, or tests fail. No human decision involved. */
        RED,
        PARTIAL,
        /** Full mode: errors are left that a person has to decide on. */
        BLOCKED,
        /** The untouched app doesn't build green in the sandbox. */
        BASELINE_RED,
        /** Clone, sandbox or timeout problems, or every error left is an environment problem. */
        ENV_FAILURE
    }

    public BenchResult {
        Objects.requireNonNull(app, "app");
        Objects.requireNonNull(mode, "mode");
        Objects.requireNonNull(outcome, "outcome");
        if (mode == Mode.RECIPE_ONLY && (outcome == Outcome.PARTIAL || outcome == Outcome.BLOCKED)) {
            // Recipe-only runs never ask a person anything: what's left is simply red. This also reads results
            // written before RED existed.
            outcome = Outcome.RED;
        }
        // Sorted by class name, so run.json and RESULTS.md come out the same on every run (Map.copyOf's order is
        // randomized per JVM).
        keptByClass = keptByClass == null ? Map.of() : Collections.unmodifiableMap(new TreeMap<>(keptByClass));
        Objects.requireNonNull(costUsd, "costUsd");
        detail = detail == null ? "" : detail;
        excludedTests = excludedTests == null ? List.of() : List.copyOf(excludedTests);
        classifiedByClass = classifiedByClass == null ? Map.of()
                : Collections.unmodifiableMap(new TreeMap<>(classifiedByClass));
        blocked = blocked == null ? List.of() : List.copyOf(blocked);
        environment = environment == null ? List.of() : List.copyOf(environment);
    }

    /** A run that got through stage 1 and 2. */
    public static BenchResult of(BenchApp app, Mode mode, UpgradeResult upgrade, List<Attempt> attempts,
            Duration wallClock, UpstreamComparison upstream) {
        Integer before = upgrade.baseline().tests().map(BenchResult::executed).orElse(null);
        if (upgrade.fix().isEmpty()) {
            return new BenchResult(app.id(), mode, app.heldout(), Outcome.BLOCKED, false, before, null, null, 0,
                    Map.of(), 0, 0, 0, BigDecimal.ZERO, wallClock.toSeconds(), upstream,
                    "stage 1 failed: " + upgrade.stage().failedStep(), app.excludeTests(), Map.of(), List.of(),
                    List.of(), currentVersion());
        }
        FixLoopResult fix = upgrade.fix().get();
        Map<String, Integer> kept = new TreeMap<>();
        attempts.stream()
                .filter(attempt -> attempt.outcome() == Attempt.Outcome.KEPT)
                .forEach(attempt -> kept.merge(attempt.failureClass(), 1, Integer::sum));
        List<Attempt> calls = attempts.stream().filter(attempt -> !attempt.step().equals(Attempt.FORMAT)).toList();
        Map<String, Integer> classified = new TreeMap<>();
        attempts.stream()
                .filter(attempt -> attempt.outcome() == Attempt.Outcome.CLASSIFIED || attempt.step().equals(Attempt.FORMAT))
                .forEach(attempt -> classified.merge(attempt.failureClass(), 1, Integer::sum));
        return new BenchResult(app.id(), mode, app.heldout(), outcome(fix),
                compiles(fix),
                before,
                fix.tests().map(BenchResult::executed).orElse(null),
                fix.tests().map(tests -> tests.failures() + tests.errors()).orElse(null),
                (int) attempts.stream().filter(a -> a.outcome() == Attempt.Outcome.REJECTED_TEST_GUARD).count(),
                kept,
                calls.size(),
                calls.stream().mapToLong(Attempt::inputTokens).sum(),
                calls.stream().mapToLong(Attempt::outputTokens).sum(),
                calls.stream().map(Attempt::costUsd).reduce(BigDecimal.ZERO, BigDecimal::add),
                wallClock.toSeconds(),
                upstream,
                fix.stopReason(),
                app.excludeTests(),
                classified,
                fix.blocked(),
                fix.reported(),
                currentVersion());
    }

    /** A run that never got to the upgrade: red baseline or an environment problem. */
    public static BenchResult failed(BenchApp app, Mode mode, Outcome outcome, Integer testsBefore, String detail,
            Duration wallClock) {
        if (outcome != Outcome.BASELINE_RED && outcome != Outcome.ENV_FAILURE) {
            throw new IllegalArgumentException("Only BASELINE_RED and ENV_FAILURE runs fail before the upgrade");
        }
        return new BenchResult(app.id(), mode, app.heldout(), outcome, null, testsBefore, null, null, 0, Map.of(), 0,
                0, 0, BigDecimal.ZERO, wallClock.toSeconds(), null, detail, app.excludeTests(), Map.of(), List.of(),
                List.of(), currentVersion());
    }

    /**
     * The upgraded app compiles: the build was green, or it got to the tests with no compile or dependency error
     * left. In a multi-module build some modules can run their tests while another doesn't compile.
     */
    static boolean compiles(FixLoopResult fix) {
        if (fix.outcome() == FixLoopResult.Outcome.GREEN) {
            return true;
        }
        return fix.tests().isPresent() && fix.remaining().stream().noneMatch(error ->
                error.kind() == BuildError.Kind.COMPILE || error.kind() == BuildError.Kind.DEPENDENCY);
    }

    /** The same result with the model calls of these attempts counted (e.g. made before a failure). */
    public BenchResult withCalls(List<Attempt> attempts) {
        List<Attempt> calls = attempts.stream().filter(attempt -> !attempt.step().equals(Attempt.FORMAT)).toList();
        return new BenchResult(app, mode, heldout, outcome, compiles, testsBefore, testsAfter, failuresAfter,
                testGuardRejections, keptByClass, calls.size(),
                calls.stream().mapToLong(Attempt::inputTokens).sum(),
                calls.stream().mapToLong(Attempt::outputTokens).sum(),
                calls.stream().map(Attempt::costUsd).reduce(BigDecimal.ZERO, BigDecimal::add),
                wallClockSeconds, upstream, detail, excludedTests, classifiedByClass, blocked, environment,
                ferrymanVersion);
    }

    /** Errors that are all environment problems make the run an environment failure, not a Ferryman one. */
    static Outcome outcome(FixLoopResult fix) {
        if (fix.outcome() != FixLoopResult.Outcome.GREEN && !fix.reported().isEmpty() && fix.blocked().isEmpty()
                && fix.kept().isEmpty()) {
            return Outcome.ENV_FAILURE;
        }
        return Outcome.valueOf(fix.outcome().name());
    }

    /** The running Ferryman's version, from the jar's manifest; {@code dev} when run from classes (tests). */
    static String currentVersion() {
        String version = BenchResult.class.getPackage().getImplementationVersion();
        return version == null ? "dev" : version;
    }

    static int executed(TestSummary tests) {
        return tests.testsRun() - tests.skipped();
    }

    public Path write(Path dir) {
        try {
            Files.createDirectories(dir);
            return Files.writeString(dir.resolve(FILE), JSON.writeValueAsString(this) + "\n");
        } catch (IOException e) {
            throw new UncheckedIOException("Could not write " + dir.resolve(FILE), e);
        }
    }

    public static BenchResult read(Path dir) {
        try {
            return JSON.readValue(Files.readString(dir.resolve(FILE)), BenchResult.class);
        } catch (IOException e) {
            throw new UncheckedIOException("Could not read " + dir.resolve(FILE), e);
        }
    }
}
