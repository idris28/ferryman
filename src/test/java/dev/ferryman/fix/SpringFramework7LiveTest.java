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
 * The spring-framework7 fixture for real: recipe, then the fix loop with Claude (budget US$3). The recipe leaves four
 * Spring Framework 7 removals (6 compile errors); the loop must get the build green with the behaviour tests
 * unchanged, so trailing-slash matching and the audit log keep working.
 *
 * <p>Needs Docker and Anthropic credentials; costs money. Run with
 * {@code mvn test -Dgroups=live -DexcludedTestGroups=none -Dtest=SpringFramework7LiveTest}.
 * Prompts and replies are saved to {@code target/live-recordings/spring-framework7/}.
 */
@Tag("live")
class SpringFramework7LiveTest {

    private static final BigDecimal MAX_COST = new BigDecimal("3.00");
    private static final String TEST = "src/test/java/demo/FrameworkBehaviourTest.java";

    @TempDir
    Path tempDir;

    @Test
    void replacesTheRemovedFrameworkApisAndKeepsTheBehaviour() throws IOException {
        Path project = TestRepos.fromFixture(Path.of("src/test/projects/spring-framework7"), tempDir.resolve("spring-framework7"))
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
                new RecordingModelClient(new AnthropicModelClient(), Path.of("target/live-recordings/spring-framework7")),
                FailureClasses.bundled(), tempDir.resolve("runs"));
        FixLoopResult result = loop.run(
                new FixTarget(GitRepository.open(worktree), "", List.of(plan.repository().commonGitDir())),
                new FixOptions(Duration.ofMinutes(15), MAX_COST, false), System.out::println);
        System.out.println("Result: " + result);

        assertThat(result.outcome()).as(result.toString()).isEqualTo(FixLoopResult.Outcome.GREEN);
        assertThat(result.costUsd()).isLessThanOrEqualTo(MAX_COST);
        assertThat(Files.readString(worktree.resolve("src/main/java/demo/WebConfig.java")))
                .doesNotContain("orm.hibernate5").doesNotContain("setUseTrailingSlashMatch");
        assertThat(Files.readString(worktree.resolve(TEST))).isEqualTo(testAfterStage1);
        String changed = git(worktree, "diff", "--name-only", afterStage1 + "..HEAD");
        assertThat(changed.lines()).doesNotContain(TEST, "pom.xml");
        assertThat(git(project, "branch", "--show-current").strip()).isEqualTo("main");
    }
}
