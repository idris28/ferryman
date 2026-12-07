package dev.ferryman.fix;

import static dev.ferryman.git.TestRepos.git;
import static org.assertj.core.api.Assertions.assertThat;

import dev.ferryman.baseline.TestSummary;
import dev.ferryman.git.BranchReturn;
import dev.ferryman.git.GitRepository;
import dev.ferryman.git.TestRepos;
import dev.ferryman.sandbox.FakeDocker;
import dev.ferryman.sandbox.SandboxConfig;
import dev.ferryman.sandbox.SandboxRunner;
import java.io.IOException;
import java.math.BigDecimal;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * The loop on a real git repo of the jackson3 fixture. Builds come from a fake docker that plays back the
 * recorded jackson3 builds in order; the model is scripted.
 */
class FixLoopTest {

    private static final String CLASSIFY_JACKSON = "{\"class\": \"JACKSON_3\", \"confidence\": 0.95, \"reason\": \"Jackson 2 customizer\"}";
    private static final String CLASSIFY_ENVIRONMENT = "{\"class\": \"ENVIRONMENT\", \"confidence\": 0.6, \"reason\": \"port in use\"}";
    private static final String UNUSABLE = "Replace the customizer with JsonMapperBuilderCustomizer.";

    private static final String FIX = """
            ```diff
            diff --git a/src/main/java/demo/JacksonConfig.java b/src/main/java/demo/JacksonConfig.java
            --- a/src/main/java/demo/JacksonConfig.java
            +++ b/src/main/java/demo/JacksonConfig.java
            @@ -3,7 +3,7 @@
             import com.fasterxml.jackson.annotation.JsonInclude;
             import com.fasterxml.jackson.databind.module.SimpleModule;
            -import org.springframework.boot.autoconfigure.jackson.Jackson2ObjectMapperBuilderCustomizer;
            +import org.springframework.boot.jackson.autoconfigure.JsonMapperBuilderCustomizer;
             import org.springframework.context.annotation.Bean;
             import org.springframework.context.annotation.Configuration;
            @@ -16,3 +16,3 @@
                 @Bean
            -    Jackson2ObjectMapperBuilderCustomizer skipNullFields() {
            +    JsonMapperBuilderCustomizer skipNullFields() {
                     return builder -> builder.serializationInclusion(JsonInclude.Include.NON_NULL);
            ```
            WHY: Boot 4 replaces the Jackson 2 builder customizer with JsonMapperBuilderCustomizer.
            """;

    @TempDir
    Path tempDir;

    private Path project;
    private Path recorded;
    private Path queue;
    private FakeModelClient model;
    private FixLoop loop;
    private final List<String> progress = new ArrayList<>();

    @BeforeEach
    void setUp() throws IOException, URISyntaxException {
        project = TestRepos.fromFixture(Path.of("src/test/projects/jackson3"), tempDir.resolve("jackson3")).toRealPath();
        recorded = Path.of(getClass().getResource("/maven-output/jackson3-fixed.txt").toURI()).getParent();
        Path dockerDir = Files.createDirectories(tempDir.resolve("docker"));
        queue = dockerDir.resolve("queue");
        FakeDocker docker = FakeDocker.withRun(dockerDir, """
                first="$(head -n 1 "$DIR/queue")"; tail -n +2 "$DIR/queue" > "$DIR/queue.tmp"; mv "$DIR/queue.tmp" "$DIR/queue"
                cat "${first%|*}"; exit "${first##*|}\"""");
        model = new FakeModelClient();
        loop = new FixLoop(new SandboxRunner(SandboxConfig.defaults().withDocker(docker.executable())), model,
                FailureClasses.bundled(), tempDir.resolve("runs"));
    }

    /** The builds the sandbox returns, in order: sample name and exit code. */
    private void builds(String... samplesAndExitCodes) throws IOException {
        StringBuilder lines = new StringBuilder();
        for (String entry : samplesAndExitCodes) {
            String[] parts = entry.split(":");
            lines.append(recorded.resolve(parts[0])).append('|').append(parts[1]).append('\n');
        }
        Files.writeString(queue, lines.toString(), StandardCharsets.UTF_8);
    }

    private FixLoopResult run(String maxCost) {
        FixTarget target = new FixTarget(GitRepository.open(project), "", List.of());
        return loop.run(target, new FixOptions(Duration.ofMinutes(1), new BigDecimal(maxCost), false), progress::add);
    }

    @Test
    void recipeOnlyBuildsButNeverCallsTheModel() throws IOException {
        builds("jackson3-after-recipe.txt:1");

        FixLoopResult result = loop.run(new FixTarget(GitRepository.open(project), "", List.of()),
                FixOptions.recipeOnly(Duration.ofMinutes(1)), progress::add);

        assertThat(result.outcome()).isEqualTo(FixLoopResult.Outcome.BLOCKED);
        assertThat(result.stopReason()).isEqualTo("recipe-only: the errors left need the fix loop");
        assertThat(result.remaining()).hasSize(2);
        assertThat(result.modelCalls()).isZero();
        assertThat(model.requests).isEmpty();
    }

    @Test
    void onlyRunsThatUseTheModelNeedABudget() {
        assertThat(FixOptions.recipeOnly(Duration.ofMinutes(1)).useModel()).isFalse();
        assertThat(new FixOptions(Duration.ofMinutes(1), BigDecimal.ONE, false).useModel()).isTrue();
        org.assertj.core.api.Assertions.assertThatThrownBy(
                () -> new FixOptions(Duration.ofMinutes(1), BigDecimal.ZERO, false))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void aKeptPatchMovesTheBranchInTheUsersRepositoryToo() throws IOException {
        builds("jackson3-after-recipe.txt:1", "jackson3-fixed.txt:0");
        model.reply(CLASSIFY_JACKSON).reply(FIX);
        GitRepository home = GitRepository.open(project);
        GitRepository clone = home.cloneForUpgrade(tempDir.resolve("work/run/jackson3"), "ferryman/boot4");

        FixLoopResult result = loop.run(new FixTarget(clone, "", List.of(),
                        BranchReturn.of(home, clone.root(), "ferryman/boot4")),
                new FixOptions(Duration.ofMinutes(1), new BigDecimal("3"), false), progress::add);

        assertThat(result.outcome()).isEqualTo(FixLoopResult.Outcome.GREEN);
        assertThat(git(project, "rev-parse", "ferryman/boot4").strip()).isEqualTo(clone.head());
        assertThat(git(project, "log", "-1", "--format=%s", "ferryman/boot4").strip())
                .isEqualTo("Stage 2: fix JACKSON_3 in JacksonConfig.java");
        assertThat(git(project, "branch", "--show-current").strip()).isEqualTo("main");
    }

    @Test
    void classifiesFixesAndEndsGreen() throws IOException {
        builds("jackson3-after-recipe.txt:1", "jackson3-fixed.txt:0");
        model.reply(CLASSIFY_JACKSON).reply(FIX);
        String head = git(project, "rev-parse", "HEAD").strip();

        FixLoopResult result = run("3");

        assertThat(result.outcome()).isEqualTo(FixLoopResult.Outcome.GREEN);
        assertThat(result.stopReason()).isEqualTo("build is green");
        assertThat(result.kept()).containsExactly("JACKSON_3 COMPILE JacksonConfig.java:5: "
                + "Boot 4 replaces the Jackson 2 builder customizer with JsonMapperBuilderCustomizer.");
        assertThat(result.modelCalls()).isEqualTo(2);
        assertThat(result.costUsd()).isEqualByComparingTo("0.10");
        assertThat(result.remaining()).isEmpty();
        assertThat(result.tests()).contains(new TestSummary(2, 0, 0, 0));
        assertThat(git(project, "rev-parse", "HEAD~1").strip()).isEqualTo(head);
        assertThat(git(project, "log", "-1", "--format=%s").strip()).isEqualTo("Stage 2: fix JACKSON_3 in JacksonConfig.java");
        assertThat(model.requests.get(0).effort()).isEqualTo(dev.ferryman.llm.ModelRequest.Effort.LOW);
        assertThat(model.requests.get(1).prompt()).contains("Class: JACKSON_3");
    }

    @Test
    void logsEveryCallToTheRunStore() throws IOException {
        builds("jackson3-after-recipe.txt:1", "jackson3-fixed.txt:0");
        model.reply(CLASSIFY_JACKSON).reply(FIX);

        FixLoopResult result = run("3");

        assertThat(Files.readAllLines(result.runDir().resolve("attempts.jsonl")))
                .hasSize(2)
                .satisfiesExactly(
                        classify -> assertThat(classify)
                                .contains("\"step\":\"classify\"")
                                .contains("\"failureClass\":\"JACKSON_3\"")
                                .contains("\"outcome\":\"CLASSIFIED\""),
                        fix -> assertThat(fix)
                                .contains("\"step\":\"fix\"")
                                .contains("\"outcome\":\"KEPT\"")
                                .contains("\"filesSent\":[\"src/main/java/demo/JacksonConfig.java\",\"pom.xml\"")
                                .contains("\"costUsd\":0.05"));
    }

    @Test
    void retriesWithEarlierFailedAttemptsInThePrompt() throws IOException {
        builds("jackson3-after-recipe.txt:1", "jackson3-new-error.txt:1", "jackson3-fixed.txt:0");
        model.reply(CLASSIFY_JACKSON).reply(UNUSABLE).reply(FIX).reply(FIX);

        FixLoopResult result = run("3");

        assertThat(result.outcome()).isEqualTo(FixLoopResult.Outcome.GREEN);
        assertThat(result.modelCalls()).isEqualTo(4);
        String thirdFixPrompt = model.requests.get(3).prompt();
        assertThat(thirdFixPrompt)
                .contains("### Attempt 2\nResult: NO_PATCH\nno diff code block in reply")
                .contains("### Attempt 3\n```diff\ndiff --git a/src/main/java/demo/JacksonConfig.java")
                .contains("Result: NEW_ERRORS\nnew errors:");
    }

    @Test
    void keepsPartialProgressAndBlocksWhatItCannotFix() throws IOException {
        builds("jackson3-after-recipe.txt:1", "jackson3-tests-fail.txt:1");
        model.reply(CLASSIFY_JACKSON).reply(FIX).reply(CLASSIFY_JACKSON).reply(UNUSABLE, FixLoop.MAX_ATTEMPTS);

        FixLoopResult result = run("3");

        assertThat(result.outcome()).isEqualTo(FixLoopResult.Outcome.PARTIAL);
        assertThat(result.kept()).hasSize(1);
        assertThat(result.blocked()).containsExactly("TEST OrderJsonServiceTest.java:26: no kept fix after 4 attempts");
        assertThat(result.remaining()).singleElement().satisfies(error ->
                assertThat(error.symbol()).isEqualTo("demo.OrderJsonServiceTest#usesTheAppsJacksonSettings"));
        assertThat(result.stopReason()).isEqualTo("every remaining error is blocked or reported");
        assertThat(result.modelCalls()).isEqualTo(7);
        assertThat(model.unused()).isZero();
    }

    @Test
    void stopsWhenTheNextCallCouldPassTheBudget() throws IOException {
        builds("jackson3-after-recipe.txt:1");

        FixLoopResult result = run("0.01");

        assertThat(result.outcome()).isEqualTo(FixLoopResult.Outcome.BLOCKED);
        assertThat(result.stopReason()).startsWith("cost budget reached (US$0 of US$0.01 spent)");
        assertThat(result.modelCalls()).isZero();
        assertThat(model.requests).isEmpty();
        assertThat(progress).anySatisfy(line -> assertThat(line).startsWith("Stopping: the next call could cost up to"));
    }

    @Test
    void reportsEnvironmentProblemsWithoutPatching() throws IOException {
        builds("jackson3-after-recipe.txt:1");
        model.reply(CLASSIFY_ENVIRONMENT, 2);

        FixLoopResult result = run("3");

        assertThat(result.outcome()).isEqualTo(FixLoopResult.Outcome.BLOCKED);
        assertThat(result.reported()).hasSize(2).allSatisfy(line -> assertThat(line).endsWith(": port in use"));
        assertThat(result.modelCalls()).isEqualTo(2);
    }

    @Test
    void aBlockedReplyGoesToAPerson() throws IOException {
        builds("jackson3-after-recipe.txt:1");
        model.reply(CLASSIFY_JACKSON).reply("BLOCKED\nChoose Jackson 3 or keep the shim.")
                .reply(CLASSIFY_JACKSON).reply("BLOCKED\nSame decision.");

        FixLoopResult result = run("3");

        assertThat(result.blocked()).first().asString()
                .isEqualTo("COMPILE JacksonConfig.java:5: model says a person must decide: Choose Jackson 3 or keep the shim.");
        assertThat(result.kept()).isEmpty();
    }

    @Test
    void aGreenBuildNeedsNoModel() throws IOException {
        builds("jackson3-fixed.txt:0");

        FixLoopResult result = run("3");

        assertThat(result.outcome()).isEqualTo(FixLoopResult.Outcome.GREEN);
        assertThat(result.modelCalls()).isZero();
    }

    @Test
    void findsTheAppsPackages() throws IOException {
        assertThat(FixLoop.appPackages(project)).containsExactly("demo");

        Path multi = tempDir.resolve("multi");
        Files.createDirectories(multi.resolve("core/src/main/java/com/shop/core"));
        Files.writeString(multi.resolve("core/src/main/java/com/shop/core/A.java"), "");
        Files.createDirectories(multi.resolve("web/src/main/java/com/shop/web/api"));
        Files.writeString(multi.resolve("web/src/main/java/com/shop/web/api/B.java"), "");
        assertThat(FixLoop.appPackages(multi)).containsExactly("com.shop");

        Path split = tempDir.resolve("split");
        Files.createDirectories(split.resolve("src/main/java/org/a"));
        Files.writeString(split.resolve("src/main/java/org/a/A.java"), "");
        Files.createDirectories(split.resolve("src/main/java/net/b"));
        Files.writeString(split.resolve("src/main/java/net/b/B.java"), "");
        assertThat(FixLoop.appPackages(split)).containsExactly("net", "org");
    }

    @Test
    void flagsMainCodePatchesForTestFailures() {
        dev.ferryman.errors.BuildError testFailure = new dev.ferryman.errors.BuildError(
                dev.ferryman.errors.BuildError.Kind.TEST, null, null, null, "demo.ATest#a", "x", "x");
        dev.ferryman.errors.BuildError compile = new dev.ferryman.errors.BuildError(
                dev.ferryman.errors.BuildError.Kind.COMPILE, "A.java", 1, 1, null, "x", "x");
        String mainPatch = "--- a/src/main/java/demo/A.java\n+++ b/src/main/java/demo/A.java\n@@ -1 +1 @@\n-a\n+b\n";
        String testPatch = "--- a/src/test/java/demo/ATest.java\n+++ b/src/test/java/demo/ATest.java\n@@ -1 +1 @@\n-a\n+b\n";

        assertThat(FixLoop.fixesTestWithMainCode(testFailure, mainPatch)).isTrue();
        assertThat(FixLoop.fixesTestWithMainCode(testFailure, testPatch)).isFalse();
        assertThat(FixLoop.fixesTestWithMainCode(compile, mainPatch)).isFalse();
    }

    @Test
    void onlyTestsCanHaveFailedOnTheBaseline() {
        assertThat(FixLoop.failedOnBaseline(new dev.ferryman.errors.BuildError(
                dev.ferryman.errors.BuildError.Kind.TEST, null, null, null, "a#b", "x", "x"))).isEqualTo("no");
        assertThat(FixLoop.failedOnBaseline(new dev.ferryman.errors.BuildError(
                dev.ferryman.errors.BuildError.Kind.COMPILE, "A.java", 1, 1, null, "x", "x"))).isEqualTo("not a test");
    }
}
