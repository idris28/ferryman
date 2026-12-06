package dev.ferryman.bench;

import static org.assertj.core.api.Assertions.assertThat;

import dev.ferryman.baseline.BaselineResult;
import dev.ferryman.baseline.BaselineRunner;
import dev.ferryman.baseline.TestSummary;
import dev.ferryman.bench.BenchResult.Mode;
import dev.ferryman.bench.BenchResult.Outcome;
import dev.ferryman.fix.FixLoopResult;
import dev.ferryman.fix.FixStage;
import dev.ferryman.git.DiffStats;
import dev.ferryman.git.GitRepository;
import dev.ferryman.git.TestRepos;
import dev.ferryman.llm.ModelReply;
import dev.ferryman.llm.TokenUsage;
import dev.ferryman.report.ReportGenerator;
import dev.ferryman.report.SummaryWriter;
import dev.ferryman.rewrite.RecipeStage;
import dev.ferryman.rewrite.RecipeStagePlan;
import dev.ferryman.rewrite.RecipeStageResult;
import dev.ferryman.sandbox.SandboxResult;
import dev.ferryman.upgrade.UpgradePipeline;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * The runner with fake stages (no Docker, no model): real clones of a local fixture repository, and checks of what
 * lands in the results folder. {@code BenchDockerTest} runs the real stages.
 */
class BenchRunnerTest {

    @TempDir
    Path tempDir;

    private Path origin;
    private String pinned;
    private Path results;
    private final List<String> progress = Collections.synchronizedList(new ArrayList<>());
    private final List<Boolean> fixUsedModel = Collections.synchronizedList(new ArrayList<>());
    private BaselineResult baseline;
    private boolean failModelAfterOneCall;
    private final List<String> pipelinesFor = Collections.synchronizedList(new ArrayList<>());

    @BeforeEach
    void setUp() throws IOException {
        origin = TestRepos.fromFixture(Path.of("src/test/projects/jackson3"), tempDir.resolve("origin")).toRealPath();
        pinned = GitRepository.open(origin).head();
        results = tempDir.resolve("results/2026-12-02");
        baseline = green(5);
    }

    private static BaselineResult green(int tests) {
        return new BaselineResult(BaselineResult.Status.GREEN, Optional.of(new TestSummary(tests, 0, 0, 1)),
                new SandboxResult(0, "[INFO] BUILD SUCCESS\n", "", false, Duration.ofSeconds(1)));
    }

    private BenchApp app(String id, boolean heldout) {
        return new BenchApp(id, "file://" + origin, pinned, "", BenchApp.Size.SMALL, List.of("jackson"), null,
                heldout, "");
    }

    /** Stage 1 "succeeds" in the clone itself; the fix loop is green in full mode, blocked in recipe-only mode. */
    private UpgradePipeline pipeline(Path runStoreRoot) {
        BaselineRunner baselines = (project, timeout) -> baseline;
        RecipeStage stage = new RecipeStage() {
            @Override
            public RecipeStagePlan prepare(Path project) {
                return new RecipeStagePlan(GitRepository.open(project), Path.of(""), project.resolveSibling("x"),
                        "ferryman/boot4");
            }

            @Override
            public RecipeStageResult run(RecipeStagePlan plan, Duration timeout) {
                return RecipeStageResult.success(plan.repository().root(), "ferryman/boot4", pinned, Optional.empty(),
                        new DiffStats(List.of()), List.of("Recipe applied"));
            }
        };
        FixStage fix = (target, options, out) -> {
            fixUsedModel.add(options.useModel());
            out.accept("[1] working");
            Path runDir;
            try {
                runDir = Files.createDirectories(runStoreRoot.resolve("20261202-120000-abcd"));
            } catch (IOException e) {
                throw new java.io.UncheckedIOException(e);
            }
            boolean full = options.useModel();
            if (full && failModelAfterOneCall) {
                // One paid call recorded, then the API fails.
                dev.ferryman.runstore.RunStore store = dev.ferryman.runstore.RunStore.open(runDir);
                store.record(new dev.ferryman.runstore.Attempt(store.runId(), 1, "classify", "k", "UNKNOWN",
                        List.of(), "", "", dev.ferryman.runstore.Attempt.Outcome.CLASSIFIED, "", "claude-opus-5-5",
                        1000, 50, new BigDecimal("0.02"), "t"));
                throw new dev.ferryman.llm.ModelException("Model call failed: Request failed", null);
            }
            return new FixLoopResult(full ? FixLoopResult.Outcome.GREEN : FixLoopResult.Outcome.BLOCKED,
                    full ? "build is green" : "recipe-only: the errors left need the fix loop", List.of(), List.of(),
                    List.of(), List.of(), 0, BigDecimal.ZERO, runDir,
                    full ? Optional.of(new TestSummary(5, 0, 0, 1)) : Optional.empty());
        };
        SummaryWriter summaries = new SummaryWriter(request -> new ModelReply("GREEN.", "claude-opus-5-5", "end_turn",
                new TokenUsage(10, 0, 0, 1), BigDecimal.ZERO));
        return new UpgradePipeline(baselines, stage, fix, new ReportGenerator(summaries));
    }

    private BenchRunner runner() {
        return new BenchRunner((app, root) -> {
            pipelinesFor.add(app.id() + " " + app.excludeTests());
            return pipeline(root);
        }, new GitClones("git", tempDir.resolve("cache")), tempDir.resolve("work"));
    }

    private BenchRunner.Options options(Mode... modes) {
        return new BenchRunner.Options(EnumSet.copyOf(List.of(modes)), new BigDecimal("3"), Duration.ofMinutes(1), 2);
    }

    @Test
    void runsBothModesPerAppAndWritesEveryResult() {
        BenchSummary summary = runner().run(List.of(app("one", false), app("two", true)),
                options(Mode.RECIPE_ONLY, Mode.FULL), results, progress::add);

        assertThat(summary.results()).extracting(BenchResult::app, BenchResult::mode, BenchResult::outcome)
                .containsExactly(
                        org.assertj.core.groups.Tuple.tuple("one", Mode.RECIPE_ONLY, Outcome.RED),
                        org.assertj.core.groups.Tuple.tuple("one", Mode.FULL, Outcome.GREEN),
                        org.assertj.core.groups.Tuple.tuple("two", Mode.RECIPE_ONLY, Outcome.RED),
                        org.assertj.core.groups.Tuple.tuple("two", Mode.FULL, Outcome.GREEN));
        assertThat(fixUsedModel).containsExactlyInAnyOrder(false, true, false, true);
        assertThat(summary.results().get(1).testsBefore()).isEqualTo(4);
        assertThat(summary.totals().get("full").get("heldout").apps()).isEqualTo(1);

        Path full = results.resolve("one/full");
        assertThat(BenchResult.read(full).outcome()).isEqualTo(Outcome.GREEN);
        assertThat(full.resolve("report.md")).exists();
        assertThat(full.resolve("run-facts.json")).exists();
        assertThat(full.resolve("logs/stage1.log")).content().isEqualTo("Recipe applied\n");
        assertThat(full.resolve("logs/progress.log")).content().contains("[1] working");
        assertThat(results.resolve("one/recipe-only/report.md")).content()
                .contains("Summary not available: " + UpgradePipeline.RECIPE_ONLY);
        assertThat(results.resolve("one/logs/baseline.log")).content().isEqualTo("[INFO] BUILD SUCCESS\n");
        assertThat(BenchSummary.read(results)).isEqualTo(summary);
        assertThat(progress).contains("[one] baseline green, 4 test(s) executed", "[two/full] GREEN (build is green)");
        // The user's repository is never touched.
        assertThat(GitRepository.open(origin).head()).isEqualTo(pinned);
    }

    @Test
    void buildsEachAppsPipelinesWithItsExcludedTests() {
        BenchApp app = new BenchApp("ex", "file://" + origin, pinned, "", BenchApp.Size.SMALL, List.of(), null, false,
                "", List.of("DatabaseScriptsTest"));

        BenchSummary summary = runner().run(List.of(app), options(Mode.FULL), results, progress::add);

        assertThat(pipelinesFor).containsExactly("ex [DatabaseScriptsTest]", "ex [DatabaseScriptsTest]");
        assertThat(summary.results().get(0).excludedTests()).containsExactly("DatabaseScriptsTest");
        assertThat(progress).contains("[ex] baseline (leaving out DatabaseScriptsTest)");
    }

    @Test
    void addsToAnEarlierRunKeepingWhatIsNotRunAgain() {
        BenchRunner runner = runner();
        runner.run(List.of(app("one", false), app("two", false)), options(Mode.RECIPE_ONLY), results, progress::add);

        BenchSummary summary = runner.run(List.of(app("one", false)), options(Mode.FULL), results, progress::add);

        assertThat(summary.results()).extracting(BenchResult::app, BenchResult::mode).containsExactly(
                org.assertj.core.groups.Tuple.tuple("one", Mode.RECIPE_ONLY),
                org.assertj.core.groups.Tuple.tuple("one", Mode.FULL),
                org.assertj.core.groups.Tuple.tuple("two", Mode.RECIPE_ONLY));
        assertThat(BenchSummary.read(results)).isEqualTo(summary);

        BenchSummary again = runner.run(List.of(app("two", false)), options(Mode.RECIPE_ONLY), results, progress::add);
        assertThat(again.results()).hasSize(3);
    }

    @Test
    void aModelFailureKeepsThePaidCallsAndReplacesTheEarlierRunsFiles() throws IOException {
        Path stale = Files.createDirectories(results.resolve("one/full"));
        Files.writeString(stale.resolve("attempts.jsonl"), "from an earlier run\n");
        Files.writeString(stale.resolve("report.md"), "earlier report\n");
        failModelAfterOneCall = true;

        BenchSummary summary = runner().run(List.of(app("one", false)), options(Mode.FULL), results, progress::add);

        BenchResult result = summary.results().get(0);
        assertThat(result.outcome()).isEqualTo(Outcome.ENV_FAILURE);
        assertThat(result.detail()).isEqualTo("ModelException: Model call failed: Request failed");
        assertThat(result.modelCalls()).isEqualTo(1);
        assertThat(result.costUsd()).isEqualByComparingTo("0.02");
        assertThat(result.inputTokens()).isEqualTo(1000);
        assertThat(results.resolve("one/full/attempts.jsonl")).content().contains("\"step\":\"classify\"")
                .doesNotContain("earlier run");
        assertThat(results.resolve("one/full/report.md")).doesNotExist();
    }

    @Test
    void logsAndDetailsNeverContainTheHomeFolder() {
        String home = System.getProperty("user.home");

        assertThat(BenchRunner.withoutHome("Run store: " + home + "/.ferryman/bench-work/x"))
                .isEqualTo("Run store: ~/.ferryman/bench-work/x");
        assertThat(BenchRunner.withoutHome("in " + home)).isEqualTo("in ~");
        assertThat(BenchRunner.withoutHome("/work/src/A.java")).isEqualTo("/work/src/A.java");
    }

    @Test
    void withNoModesOnlyTheBaselineRuns() {
        BenchRunner.Options baselineOnly = new BenchRunner.Options(EnumSet.noneOf(Mode.class), new BigDecimal("3"),
                Duration.ofMinutes(1), 2);

        BenchSummary summary = runner().run(List.of(app("fresh", true)), baselineOnly, results, progress::add);

        assertThat(summary.results()).isEmpty();
        assertThat(progress).anySatisfy(line -> assertThat(line).startsWith("[fresh] baseline green"));
        assertThat(results.resolve("fresh/logs/baseline.log")).exists();
        assertThat(results.resolve("fresh/recipe-only")).doesNotExist();
        assertThat(results.resolve("fresh/full")).doesNotExist();
        assertThat(fixUsedModel).isEmpty();
    }

    @Test
    void aRedBaselineSkipsBothModes() {
        baseline = new BaselineResult(BaselineResult.Status.RED, Optional.of(new TestSummary(6, 2, 0, 0)),
                new SandboxResult(1, "[ERROR] Tests run: 6, Failures: 2", "", false, Duration.ofSeconds(1)));

        BenchSummary summary = runner().run(List.of(app("red", false)), options(Mode.RECIPE_ONLY, Mode.FULL), results,
                progress::add);

        assertThat(summary.results()).extracting(BenchResult::outcome)
                .containsExactly(Outcome.BASELINE_RED, Outcome.BASELINE_RED);
        assertThat(summary.results().get(0).detail()).isEqualTo("baseline red: mvn exit code 1, 2 failure(s), 0 error(s)");
        assertThat(summary.results().get(0).testsBefore()).isEqualTo(6);
        assertThat(fixUsedModel).isEmpty();
        assertThat(results.resolve("red/full/run.json")).exists();
    }

    @Test
    void aTimedOutBaselineOrAFailedCloneIsAnEnvironmentFailure() {
        baseline = new BaselineResult(BaselineResult.Status.RED, Optional.empty(),
                new SandboxResult(137, "", "", true, Duration.ofMinutes(1)));
        BenchApp missing = new BenchApp("gone", "file://" + tempDir.resolve("nowhere"), pinned, "",
                BenchApp.Size.SMALL, List.of(), null, false, "");

        BenchSummary summary = runner().run(List.of(app("slow", false), missing), options(Mode.FULL), results,
                progress::add);

        assertThat(summary.results()).extracting(BenchResult::app, BenchResult::outcome).containsExactly(
                org.assertj.core.groups.Tuple.tuple("gone", Outcome.ENV_FAILURE),
                org.assertj.core.groups.Tuple.tuple("slow", Outcome.ENV_FAILURE));
        assertThat(summary.results().get(0).detail()).startsWith("clone or baseline failed: GitException");
        assertThat(summary.results().get(1).detail()).isEqualTo("the baseline build timed out");
    }
}
