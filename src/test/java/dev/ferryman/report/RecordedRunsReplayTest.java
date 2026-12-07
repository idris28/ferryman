package dev.ferryman.report;

import static org.assertj.core.api.Assertions.assertThat;

import dev.ferryman.baseline.BaselineResult;
import dev.ferryman.baseline.MavenBaselineRunner;
import dev.ferryman.fix.FailureClasses;
import dev.ferryman.fix.FixLoop;
import dev.ferryman.fix.FixLoopResult;
import dev.ferryman.fix.FixOptions;
import dev.ferryman.fix.FixTarget;
import dev.ferryman.git.GitRepository;
import dev.ferryman.git.TestRepos;
import dev.ferryman.rewrite.OpenRewriteStage;
import dev.ferryman.rewrite.RecipeStagePlan;
import dev.ferryman.rewrite.RecipeStageResult;
import dev.ferryman.sandbox.SandboxConfig;
import dev.ferryman.sandbox.SandboxRunner;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Runs the three recorded live runs again without the model: baseline, recipe, Stage 1b and the fix loop all for
 * real in the sandbox, with the model's replies played back from {@code model-replies/<run>/}. It must end the way
 * the live run did, and it leaves a real run folder ({@code run.json}, {@code attempts.jsonl}) in
 * {@code target/replayed-runs/<run>/}: the source of the report test data in {@code src/test/resources/runs/}.
 *
 * <p>Needs Docker; no model calls. Run with {@code mvn test -Dgroups=docker -DexcludedTestGroups=none
 * -Dtest=RecordedRunsReplayTest}.
 */
@Tag("docker")
class RecordedRunsReplayTest {

    @TempDir
    Path tempDir;

    @ParameterizedTest
    @CsvSource({"jackson3, GREEN, 2", "security7, GREEN, 6", "test-weakening, PARTIAL, 4"})
    void replaysTheLiveRun(String run, FixLoopResult.Outcome expected, int calls) throws IOException {
        Path project = TestRepos.fromFixture(Path.of("src/test/projects", run), tempDir.resolve(run)).toRealPath();
        SandboxRunner sandbox = new SandboxRunner(SandboxConfig.defaults());

        BaselineResult baseline = new MavenBaselineRunner(sandbox).run(project, Duration.ofMinutes(15));
        assertThat(baseline.green()).isTrue();
        OpenRewriteStage recipe = new OpenRewriteStage(sandbox, tempDir.resolve("work"));
        RecipeStagePlan plan = recipe.prepare(project);
        RecipeStageResult stage = recipe.run(plan, Duration.ofMinutes(15));
        assertThat(stage.succeeded()).as(String.join("\n", stage.log())).isTrue();

        PlaybackModelClient model = new PlaybackModelClient(run);
        FixLoopResult result = new FixLoop(sandbox, model, FailureClasses.bundled(), tempDir.resolve("runs")).run(
                new FixTarget(GitRepository.open(stage.workFolder()), "", List.of(plan.repository().commonGitDir())),
                new FixOptions(Duration.ofMinutes(15), new BigDecimal("3.00"), false), System.out::println);
        System.out.println("Result: " + result);
        RunFacts.of(plan, baseline, stage, result).write(result.runDir());

        assertThat(result.outcome()).as(result.toString()).isEqualTo(expected);
        assertThat(model.calls()).isEqualTo(calls);

        Path saved = Files.createDirectories(Path.of("target/replayed-runs", run));
        for (String file : List.of(RunFacts.FILE, "attempts.jsonl")) {
            Files.copy(result.runDir().resolve(file), saved.resolve(file), StandardCopyOption.REPLACE_EXISTING);
        }
    }
}
