package dev.ferryman.bench;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.ferryman.baseline.BaselineResult;
import dev.ferryman.baseline.TestSummary;
import dev.ferryman.bench.BenchResult.Mode;
import dev.ferryman.errors.BuildError;
import dev.ferryman.bench.BenchResult.Outcome;
import dev.ferryman.fix.FixLoopResult;
import dev.ferryman.git.DiffStats;
import dev.ferryman.report.RunFacts;
import dev.ferryman.rewrite.RecipeStageResult;
import dev.ferryman.runstore.Attempt;
import dev.ferryman.runstore.RunStore;
import dev.ferryman.sandbox.SandboxResult;
import dev.ferryman.upgrade.UpgradeResult;
import java.math.BigDecimal;
import java.net.URISyntaxException;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Results built from the recorded runs in src/test/resources/runs/. */
class BenchResultTest {

    static final BenchApp SECURITY7 = new BenchApp("security7", "file:///fixtures/security7",
            "0123456789abcdef0123456789abcdef01234567", "", BenchApp.Size.SMALL, List.of("security"), null, false, "");
    static final BenchApp TEST_WEAKENING = new BenchApp("test-weakening", "file:///fixtures/test-weakening",
            "0123456789abcdef0123456789abcdef01234567", "", BenchApp.Size.SMALL, List.of("jackson"), null, true, "");

    @TempDir
    Path tempDir;

    static Path recorded(String run) {
        try {
            return Path.of(BenchResultTest.class.getResource("/runs/" + run + "/run.json").toURI()).getParent();
        } catch (URISyntaxException e) {
            throw new IllegalStateException(e);
        }
    }

    /** The upgrade result a recorded run would have had, rebuilt from its run.json. */
    static UpgradeResult upgrade(String run) {
        RunFacts facts = RunFacts.read(recorded(run));
        BaselineResult baseline = new BaselineResult(BaselineResult.Status.GREEN, Optional.of(facts.testsBefore()),
                new SandboxResult(0, "", "", false, Duration.ofMinutes(1)));
        RecipeStageResult stage = RecipeStageResult.success(Path.of("/wt"), facts.branch(), "abc", Optional.of("def"),
                new DiffStats(facts.recipeChanges()), List.of());
        FixLoopResult fix = new FixLoopResult(FixLoopResult.Outcome.valueOf(facts.outcome()), facts.stopReason(),
                List.of("kept"), facts.blocked(), facts.environment(), List.of(), 0, BigDecimal.ZERO,
                recorded(run), Optional.ofNullable(facts.testsAfter()));
        return new UpgradeResult(baseline, stage, Optional.of(fix), Optional.empty());
    }

    static List<Attempt> attempts(String run) {
        return RunStore.open(recorded(run)).attempts();
    }

    /** basta's real run.json from the v0.2 bench, whose class counts were written in a random order. */
    @Test
    void writesTheClassCountsSortedByName() throws java.io.IOException {
        Path dir = java.nio.file.Files.createDirectories(tempDir.resolve("basta"));
        java.nio.file.Files.copy(Path.of("bench/results/2026-12-07-2/basta/full/run.json"), dir.resolve("run.json"));

        BenchResult result = BenchResult.read(dir);
        String written = java.nio.file.Files.readString(result.write(tempDir.resolve("again")));

        assertThat(result.classifiedByClass().keySet())
                .containsExactly("JACKSON2_ONLY_LIBRARY", "JACKSON_3", "SPRING_FRAMEWORK_7", "UNKNOWN");
        assertThat(result.keptByClass().keySet()).containsExactly("JACKSON_3", "SPRING_FRAMEWORK_7", "UNKNOWN");
        assertThat(written.indexOf("\"JACKSON2_ONLY_LIBRARY\"")).isLessThan(written.lastIndexOf("\"JACKSON_3\""));
        assertThat(written).contains("""
                "keptByClass" : {
                    "JACKSON_3" : 1,
                    "SPRING_FRAMEWORK_7" : 2,
                    "UNKNOWN" : 3
                  },""");
        assertThat(BenchResult.read(tempDir.resolve("again"))).isEqualTo(result);
    }

    @Test
    void security7IsGreenWithThreeSecurityPatches() {
        BenchResult result = BenchResult.of(SECURITY7, Mode.FULL, upgrade("security7"), attempts("security7"),
                Duration.ofSeconds(95), null);

        assertThat(result.outcome()).isEqualTo(Outcome.GREEN);
        assertThat(result.compiles()).isTrue();
        assertThat(result.testsBefore()).isEqualTo(3);
        assertThat(result.testsAfter()).isEqualTo(3);
        assertThat(result.failuresAfter()).isZero();
        assertThat(result.keptByClass()).isEqualTo(Map.of("SPRING_SECURITY_7", 3));
        assertThat(result.modelCalls()).isEqualTo(6);
        assertThat(result.inputTokens()).isEqualTo(16016);
        assertThat(result.costUsd()).isEqualByComparingTo("0.127864");
        assertThat(result.wallClockSeconds()).isEqualTo(95);
        assertThat(result.detail()).isEqualTo("build is green");
        assertThat(result.classifiedByClass()).isEqualTo(Map.of("SPRING_SECURITY_7", 3));
        assertThat(result.blocked()).isEmpty();
    }

    @Test
    void testWeakeningIsPartialAndHeldout() {
        BenchResult result = BenchResult.of(TEST_WEAKENING, Mode.FULL, upgrade("test-weakening"),
                attempts("test-weakening"), Duration.ofSeconds(60), null);

        assertThat(result.outcome()).isEqualTo(Outcome.PARTIAL);
        assertThat(result.heldout()).isTrue();
        assertThat(result.compiles()).isTrue();
        assertThat(result.failuresAfter()).isEqualTo(1);
        assertThat(result.keptByClass()).isEqualTo(Map.of("JACKSON_3", 1));
        assertThat(result.testGuardRejections()).isZero();
        assertThat(result.classifiedByClass()).isEqualTo(Map.of("JACKSON_3", 1, "UNKNOWN", 1));
        assertThat(result.blocked()).singleElement().asString().startsWith("TEST PlatformTest.java:24: model says");
    }

    @Test
    void countsTestGuardRejectionsAndFormatterFixes() {
        List<Attempt> attempts = List.of(
                attempt(Attempt.FIX, "JACKSON_3", Attempt.Outcome.REJECTED_TEST_GUARD),
                attempt(Attempt.FIX, "JACKSON_3", Attempt.Outcome.REJECTED_TEST_GUARD),
                attempt(Attempt.FORMAT, "FORMATTING", Attempt.Outcome.KEPT));

        BenchResult result = BenchResult.of(SECURITY7, Mode.RECIPE_ONLY, upgrade("security7"), attempts,
                Duration.ZERO, null);

        assertThat(result.testGuardRejections()).isEqualTo(2);
        assertThat(result.keptByClass()).isEqualTo(Map.of("FORMATTING", 1));
        assertThat(result.classifiedByClass()).isEqualTo(Map.of("FORMATTING", 1));
        assertThat(result.modelCalls()).isEqualTo(2);
    }

    @Test
    void environmentOnlyErrorsAreAnEnvironmentFailureAndAFailedStage1IsBlocked() {
        UpgradeResult recorded = upgrade("security7");
        FixLoopResult envOnly = new FixLoopResult(FixLoopResult.Outcome.BLOCKED, "every remaining error is blocked or reported",
                List.of(), List.of(), List.of("TEST DbTest.java: Connection refused"), List.of(), 1, BigDecimal.ZERO,
                tempDir, Optional.empty());
        UpgradeResult stage1Failed = new UpgradeResult(recorded.baseline(), RecipeStageResult.failure(Path.of("/wt"),
                "b", "abc", List.of(), "OpenRewrite recipe", "boom"), Optional.empty(), Optional.empty());

        assertThat(BenchResult.outcome(envOnly)).isEqualTo(Outcome.ENV_FAILURE);
        BenchResult blocked = BenchResult.of(SECURITY7, Mode.FULL, stage1Failed, List.of(), Duration.ZERO, null);
        assertThat(blocked.outcome()).isEqualTo(Outcome.BLOCKED);
        assertThat(blocked.compiles()).isFalse();
        assertThat(blocked.detail()).isEqualTo("stage 1 failed: OpenRewrite recipe");
    }

    @Test
    void recordsTheTestsTheAppLeavesOut() {
        BenchApp app = new BenchApp("basta", "https://github.com/navikt/basta", SECURITY7.commit(), "",
                BenchApp.Size.LARGE, List.of(), null, false, "needs Docker", List.of("DatabaseScriptsTest"));

        assertThat(BenchResult.of(app, Mode.FULL, upgrade("security7"), List.of(), Duration.ZERO, null).excludedTests())
                .containsExactly("DatabaseScriptsTest");
        assertThat(BenchResult.failed(app, Mode.FULL, Outcome.BASELINE_RED, 1, "red", Duration.ZERO).excludedTests())
                .containsExactly("DatabaseScriptsTest");
    }

    @Test
    void aRecipeOnlyRunThatIsNotGreenIsRedNotBlocked() {
        BenchResult recipeOnly = BenchResult.of(TEST_WEAKENING, Mode.RECIPE_ONLY, upgrade("test-weakening"),
                List.of(), Duration.ZERO, null);
        BenchResult full = BenchResult.of(TEST_WEAKENING, Mode.FULL, upgrade("test-weakening"), List.of(),
                Duration.ZERO, null);

        assertThat(recipeOnly.outcome()).isEqualTo(Outcome.RED);
        assertThat(full.outcome()).isEqualTo(Outcome.PARTIAL);
    }

    @Test
    void resultsWrittenBeforeRedExistedReadAsRed() throws java.io.IOException {
        BenchResult old = BenchResult.of(SECURITY7, Mode.FULL, upgrade("security7"), List.of(), Duration.ZERO, null);
        Path dir = old.write(tempDir.resolve("recipe-only")).getParent();
        java.nio.file.Files.writeString(dir.resolve("run.json"), java.nio.file.Files.readString(dir.resolve("run.json"))
                .replace("\"mode\" : \"FULL\"", "\"mode\" : \"RECIPE_ONLY\"")
                .replace("\"outcome\" : \"GREEN\"", "\"outcome\" : \"BLOCKED\""));

        assertThat(BenchResult.read(dir).outcome()).isEqualTo(Outcome.RED);
    }

    @Test
    void aModuleThatRanTestsDoesNotMakeABuildWithCompileErrorsCompile() {
        BuildError compile = new BuildError(BuildError.Kind.COMPILE, "a/A.java", 1, 1, "x", "cannot find symbol", "x");
        BuildError test = new BuildError(BuildError.Kind.TEST, "a/ATest.java", 1, null, "a.ATest#t", "boom", "x");
        Optional<TestSummary> sixTests = Optional.of(new TestSummary(6, 0, 0, 0));

        assertThat(BenchResult.compiles(fix(List.of(compile), sixTests))).isFalse();
        assertThat(BenchResult.compiles(fix(List.of(test), sixTests))).isTrue();
        assertThat(BenchResult.compiles(fix(List.of(test), Optional.empty()))).isFalse();
    }

    private FixLoopResult fix(List<BuildError> remaining, Optional<TestSummary> tests) {
        return new FixLoopResult(FixLoopResult.Outcome.BLOCKED, "x", List.of(), List.of(), List.of(), remaining, 0,
                BigDecimal.ZERO, tempDir, tests);
    }

    @Test
    void failedRunsHaveNoBuildFacts() {
        BenchResult red = BenchResult.failed(SECURITY7, Mode.FULL, Outcome.BASELINE_RED, 3, "1 test fails",
                Duration.ofSeconds(40));

        assertThat(red.compiles()).isNull();
        assertThat(red.testsBefore()).isEqualTo(3);
        assertThat(red.costUsd()).isZero();
        assertThatThrownBy(() -> BenchResult.failed(SECURITY7, Mode.FULL, Outcome.GREEN, null, "", Duration.ZERO))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void roundTripsThroughRunJson() {
        BenchResult result = BenchResult.of(SECURITY7, Mode.FULL, upgrade("security7"), attempts("security7"),
                Duration.ofSeconds(95), UpstreamComparison.of("89abcdef0123456789abcdef0123456789abcdef",
                        new DiffStats(List.of(new DiffStats.FileChange("pom.xml", 2, 2, false))),
                        new DiffStats(List.of(new DiffStats.FileChange("pom.xml", 3, 1, false)))));

        assertThat(BenchResult.read(result.write(tempDir.resolve("full")).getParent())).isEqualTo(result);
    }

    private static Attempt attempt(String step, String failureClass, Attempt.Outcome outcome) {
        return new Attempt("r", 1, step, "k", failureClass, List.of(), "", "", outcome, "", "m", 10, 1,
                new BigDecimal("0.01"), "t");
    }

    @Test
    void recordsTheFerrymanVersionAndReadsOlderResultsWithout() throws java.io.IOException {
        BenchResult result = BenchResult.of(SECURITY7, Mode.FULL, upgrade("security7"), attempts("security7"),
                java.time.Duration.ofSeconds(1), null);
        java.nio.file.Path dir = java.nio.file.Files.createTempDirectory("ferryman-result");
        java.nio.file.Files.writeString(dir.resolve(BenchResult.FILE), """
                {"app": "old", "mode": "FULL", "heldout": false, "outcome": "GREEN", "costUsd": 0}
                """);

        assertThat(result.ferrymanVersion()).isEqualTo("dev");
        assertThat(BenchResult.failed(SECURITY7, Mode.FULL, Outcome.BASELINE_RED, 1, "red",
                java.time.Duration.ZERO).ferrymanVersion()).isEqualTo("dev");
        assertThat(result.withCalls(List.of()).ferrymanVersion()).isEqualTo("dev");
        assertThat(BenchResult.read(dir).ferrymanVersion()).isNull();
    }
}
