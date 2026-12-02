package dev.ferryman.upgrade;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.ferryman.baseline.BaselineResult;
import dev.ferryman.baseline.TestSummary;
import dev.ferryman.fix.FixLoopResult;
import dev.ferryman.fix.FixOptions;
import dev.ferryman.fix.FixStage;
import dev.ferryman.git.DiffStats;
import dev.ferryman.git.GitRepository;
import dev.ferryman.git.TestRepos;
import dev.ferryman.llm.ModelReply;
import dev.ferryman.llm.TokenUsage;
import dev.ferryman.report.ReportGenerator;
import dev.ferryman.report.RunFacts;
import dev.ferryman.report.SummaryWriter;
import dev.ferryman.rewrite.RecipeStage;
import dev.ferryman.rewrite.RecipeStagePlan;
import dev.ferryman.rewrite.RecipeStageResult;
import dev.ferryman.sandbox.SandboxResult;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** The pipeline with fake stages; the real stages have their own tests. */
class UpgradePipelineTest {

    private static final BaselineResult GREEN = new BaselineResult(BaselineResult.Status.GREEN,
            Optional.of(new TestSummary(3, 0, 0, 0)), new SandboxResult(0, "", "", false, Duration.ofSeconds(1)));

    @TempDir
    Path tempDir;

    private Path project;
    private RecipeStagePlan plan;
    private Path runDir;
    private final List<String> events = new ArrayList<>();
    private final List<FixOptions> fixOptions = new ArrayList<>();
    private int summaryCalls;
    private RecipeStageResult stageResult;

    @BeforeEach
    void setUp() throws IOException {
        project = TestRepos.create(tempDir.resolve("app"));
        plan = new RecipeStagePlan(GitRepository.open(project), Path.of(""), tempDir.resolve("app-ferryman"),
                "ferryman/boot4");
        runDir = Files.createDirectories(tempDir.resolve("runs/20261202-120000-abcd"));
        stageResult = RecipeStageResult.success(project, "ferryman/boot4", "abc1234", Optional.empty(),
                new DiffStats(List.of()), List.of("Recipe applied"));
    }

    private UpgradePipeline pipeline() {
        RecipeStage stage = new RecipeStage() {
            @Override
            public RecipeStagePlan prepare(Path path) {
                return plan;
            }

            @Override
            public RecipeStageResult run(RecipeStagePlan given, Duration timeout) {
                return stageResult;
            }
        };
        FixStage fix = (target, options, progress) -> {
            fixOptions.add(options);
            progress.accept("[1] classify ...");
            return new FixLoopResult(FixLoopResult.Outcome.GREEN, "build is green", List.of(), List.of(), List.of(),
                    List.of(), 1, new BigDecimal("0.01"), runDir, Optional.of(new TestSummary(3, 0, 0, 0)));
        };
        SummaryWriter summaries = new SummaryWriter(request -> {
            summaryCalls++;
            return new ModelReply("GREEN: done.", "claude-opus-5-5", "end_turn", new TokenUsage(100, 0, 0, 10),
                    new BigDecimal("0.001"));
        });
        return new UpgradePipeline((path, timeout) -> GREEN, stage, fix, new ReportGenerator(summaries));
    }

    private final UpgradePipeline.Events recorder = new UpgradePipeline.Events() {
        @Override
        public void stage1Done(RecipeStageResult stage) {
            events.add("stage1 " + stage.succeeded());
        }

        @Override
        public void fixLoopStarting(FixOptions options) {
            events.add("fix starting");
        }

        @Override
        public void fixLoopProgress(String line) {
            events.add("progress " + line);
        }

        @Override
        public void fixLoopDone(FixLoopResult result) {
            events.add("fix " + result.outcome());
        }

        @Override
        public void reportStarting() {
            events.add("report starting");
        }

        @Override
        public void reportDone(ReportGenerator.Report report) {
            events.add("report " + report.markdown().getFileName());
        }

        @Override
        public void problem(String message) {
            events.add("problem " + message);
        }
    };

    @Test
    void runsBothStagesThenSavesTheFactsAndTheReport() {
        FixOptions options = new FixOptions(Duration.ofMinutes(1), new BigDecimal("3"), false);

        UpgradeResult result = pipeline().upgrade(plan, GREEN, options, recorder);

        assertThat(result.green()).isTrue();
        assertThat(result.report()).isPresent();
        assertThat(events).containsExactly("stage1 true", "fix starting", "progress [1] classify ...", "fix GREEN",
                "report starting", "report report.md");
        assertThat(fixOptions).containsExactly(options);
        assertThat(RunFacts.read(runDir).testsBefore()).isEqualTo(new TestSummary(3, 0, 0, 0));
        assertThat(summaryCalls).isEqualTo(1);
    }

    @Test
    void recipeOnlyWritesTheReportWithoutAModelCall() throws IOException {
        pipeline().upgrade(plan, GREEN, FixOptions.recipeOnly(Duration.ofMinutes(1)), recorder);

        assertThat(fixOptions).singleElement().satisfies(options -> assertThat(options.useModel()).isFalse());
        assertThat(summaryCalls).isZero();
        assertThat(Files.readString(runDir.resolve("report.md"))).contains(UpgradePipeline.RECIPE_ONLY);
    }

    @Test
    void stopsAfterAFailedStage1() {
        stageResult = RecipeStageResult.failure(project, "ferryman/boot4", "abc1234", List.of(), "OpenRewrite recipe",
                "[ERROR] boom");

        UpgradeResult result = pipeline().upgrade(plan, GREEN, FixOptions.recipeOnly(Duration.ofMinutes(1)), recorder);

        assertThat(result.fix()).isEmpty();
        assertThat(result.green()).isFalse();
        assertThat(events).containsExactly("stage1 false");
    }

    @Test
    void aReportProblemIsReportedNotThrown() throws IOException {
        Files.delete(runDir);

        UpgradeResult result = pipeline().upgrade(plan, GREEN, FixOptions.recipeOnly(Duration.ofMinutes(1)), recorder);

        assertThat(result.green()).isTrue();
        assertThat(result.report()).isEmpty();
        assertThat(events).anySatisfy(event -> assertThat(event).startsWith("problem Could not save the run facts"))
                .anySatisfy(event -> assertThat(event).startsWith("problem Could not write the report"));
    }

    @Test
    void refusesARedBaseline() {
        BaselineResult red = new BaselineResult(BaselineResult.Status.RED, Optional.empty(),
                new SandboxResult(1, "", "", false, Duration.ZERO));

        assertThatThrownBy(() -> pipeline().upgrade(plan, red, FixOptions.recipeOnly(Duration.ofMinutes(1)), recorder))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
