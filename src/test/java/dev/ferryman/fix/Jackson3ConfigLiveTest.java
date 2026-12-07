package dev.ferryman.fix;

import static dev.ferryman.git.TestRepos.git;
import static org.assertj.core.api.Assertions.assertThat;

import dev.ferryman.git.GitRepository;
import dev.ferryman.git.TestRepos;
import dev.ferryman.llm.AnthropicModelClient;
import dev.ferryman.rewrite.OpenRewriteStage;
import dev.ferryman.rewrite.RecipeStagePlan;
import dev.ferryman.rewrite.RecipeStageResult;
import dev.ferryman.sandbox.SandboxConfig;
import dev.ferryman.sandbox.SandboxRunner;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * The jackson3-config fixture for real: recipe, then the fix loop with Claude (budget US$3). Jackson 3 writes enums
 * with toString(), so two JSON-contract tests fail; the loop must restore the old behaviour app-wide, in the
 * existing JacksonConfig, with the tests unchanged.
 *
 * <p>Needs Docker and Anthropic credentials; costs money. Run with
 * {@code mvn test -Dgroups=live -DexcludedTestGroups=none -Dtest=Jackson3ConfigLiveTest}.
 * Prompts and replies are saved to {@code target/live-recordings/jackson3-config/}.
 */
@Tag("live")
class Jackson3ConfigLiveTest {

    private static final BigDecimal MAX_COST = new BigDecimal("3.00");
    private static final String TEST = "src/test/java/demo/AccountsJsonTest.java";

    @TempDir
    Path tempDir;

    @Test
    void restoresEnumNamesInTheAppsOwnJacksonConfig() throws IOException {
        Path project = TestRepos.fromFixture(Path.of("src/test/projects/jackson3-config"), tempDir.resolve("jackson3-config"))
                .toRealPath();
        SandboxRunner sandbox = new SandboxRunner(SandboxConfig.defaults());

        OpenRewriteStage recipe = new OpenRewriteStage(sandbox, tempDir.resolve("work"));
        RecipeStagePlan plan = recipe.prepare(project);
        RecipeStageResult stage1 = recipe.run(plan, Duration.ofMinutes(15));
        assertThat(stage1.succeeded()).as(String.join("\n", stage1.log())).isTrue();
        Path worktree = stage1.workFolder();
        // The recipe itself changes pom.xml and the test's imports; the fix loop must change neither.
        String afterStage1 = git(worktree, "rev-parse", "HEAD").strip();
        String testAfterStage1 = Files.readString(worktree.resolve(TEST));

        FixLoop loop = new FixLoop(sandbox,
                new RecordingModelClient(new AnthropicModelClient(), Path.of("target/live-recordings/jackson3-config")),
                FailureClasses.bundled(), tempDir.resolve("runs"));
        FixLoopResult result = loop.run(
                new FixTarget(GitRepository.open(worktree), "", List.of(plan.repository().commonGitDir())),
                new FixOptions(Duration.ofMinutes(15), MAX_COST, false), System.out::println);
        System.out.println("Result: " + result);

        assertThat(result.outcome()).as(result.toString()).isEqualTo(FixLoopResult.Outcome.GREEN);
        assertThat(result.costUsd()).isLessThanOrEqualTo(MAX_COST);
        assertThat(Files.readString(worktree.resolve("src/main/java/demo/JacksonConfig.java")))
                .contains("JsonMapperBuilderCustomizer");
        assertThat(Files.readString(worktree.resolve(TEST))).isEqualTo(testAfterStage1);
        String changed = git(worktree, "diff", "--name-only", afterStage1 + "..HEAD");
        assertThat(changed.lines()).containsExactly("src/main/java/demo/JacksonConfig.java");
        assertThat(git(project, "branch", "--show-current").strip()).isEqualTo("main");
    }
}
