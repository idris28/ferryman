package dev.ferryman.fix;

import static dev.ferryman.git.TestRepos.git;
import static org.assertj.core.api.Assertions.assertThat;

import dev.ferryman.git.GitRepository;
import dev.ferryman.git.TestRepos;
import dev.ferryman.llm.AnthropicModelClient;
import dev.ferryman.llm.ModelClient;
import dev.ferryman.llm.ModelReply;
import dev.ferryman.llm.ModelRequest;
import dev.ferryman.rewrite.OpenRewriteStage;
import dev.ferryman.rewrite.RecipeStagePlan;
import dev.ferryman.rewrite.RecipeStageResult;
import dev.ferryman.sandbox.SandboxConfig;
import dev.ferryman.sandbox.SandboxRunner;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Stream;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * The red-to-green test for step 7, for real: the OpenRewrite recipe in the sandbox, then the fix loop calling
 * Claude. Needs Docker and Anthropic credentials, and costs money (at most US$3).
 * Run with {@code mvn test -Dgroups=live -DexcludedTestGroups=none}.
 *
 * <p>Every prompt and reply is saved to {@code target/live-recordings/} to use as test data.
 */
@Tag("live")
class Jackson3LiveTest {

    private static final BigDecimal MAX_COST = new BigDecimal("3.00");
    private static final List<String> TESTS = List.of(
            "src/test/java/demo/OrderControllerTest.java", "src/test/java/demo/OrderJsonServiceTest.java");

    @TempDir
    Path tempDir;

    @Test
    void migratesTheFixtureToJackson3UntilBothTestsPass() throws IOException {
        Path project = TestRepos.fromFixture(Path.of("src/test/projects/jackson3"), tempDir.resolve("jackson3")).toRealPath();
        SandboxRunner sandbox = new SandboxRunner(SandboxConfig.defaults());

        OpenRewriteStage recipe = new OpenRewriteStage(sandbox);
        RecipeStagePlan plan = recipe.prepare(project);
        RecipeStageResult stage1 = recipe.run(plan, Duration.ofMinutes(15));
        assertThat(stage1.succeeded()).as(String.join("\n", stage1.log())).isTrue();
        Path worktree = stage1.worktree();

        Path recordings = Files.createDirectories(Path.of("target/live-recordings"));
        FixLoop loop = new FixLoop(sandbox, recording(new AnthropicModelClient(), recordings),
                FailureClasses.bundled(), tempDir.resolve("runs"));
        FixTarget target = new FixTarget(GitRepository.open(worktree), "", List.of(plan.repository().commonGitDir()));
        FixLoopResult result = loop.run(target, new FixOptions(Duration.ofMinutes(15), MAX_COST, false), System.out::println);
        System.out.println("Result: " + result);

        assertThat(result.outcome()).as(result.toString()).isEqualTo(FixLoopResult.Outcome.GREEN);
        assertThat(result.costUsd()).isLessThanOrEqualTo(MAX_COST);
        assertThat(jackson2Imports(worktree)).as("Jackson 2 core/databind imports left").isEmpty();
        for (String test : TESTS) {
            assertThat(checks(worktree.resolve(test))).as(test + " assertions").isEqualTo(checks(project.resolve(test)));
        }
        assertThat(git(project, "branch", "--show-current").strip()).isEqualTo("main");
    }

    /** Lines that check something: they must be identical before and after the upgrade. */
    private static List<String> checks(Path testFile) throws IOException {
        return Files.readAllLines(testFile).stream()
                .map(String::strip)
                .filter(line -> line.matches(".*(assert|[Ee]xpect|@Test).*"))
                .filter(line -> !line.startsWith("import "))
                .toList();
    }

    private static List<String> jackson2Imports(Path worktree) throws IOException {
        try (Stream<Path> files = Files.walk(worktree.resolve("src"))) {
            return files.filter(path -> path.toString().endsWith(".java"))
                    .flatMap(path -> {
                        try {
                            return Files.readAllLines(path).stream().map(line -> path.getFileName() + ": " + line);
                        } catch (IOException e) {
                            throw new UncheckedIOException(e);
                        }
                    })
                    .filter(line -> line.contains("import com.fasterxml.jackson.core.")
                            || line.contains("import com.fasterxml.jackson.databind."))
                    .toList();
        }
    }

    private static ModelClient recording(ModelClient client, Path dir) {
        AtomicInteger counter = new AtomicInteger();
        return (ModelRequest request) -> {
            ModelReply reply = client.send(request);
            int n = counter.incrementAndGet();
            try {
                Files.writeString(dir.resolve(String.format("%02d-prompt.md", n)), request.prompt());
                Files.writeString(dir.resolve(String.format("%02d-reply.txt", n)),
                        "model: " + reply.model() + "\nstop: " + reply.stopReason() + "\nusage: " + reply.usage()
                                + "\ncost: " + reply.costUsd() + "\n---\n" + reply.text());
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
            return reply;
        };
    }
}
