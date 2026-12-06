package dev.ferryman.fix;

import static org.assertj.core.api.Assertions.assertThat;

import dev.ferryman.git.GitRepository;
import dev.ferryman.git.TestRepos;
import dev.ferryman.runstore.Attempt;
import dev.ferryman.runstore.RunStore;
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
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * The jackson2-library fixture's error after the recipe (recorded build): the loop recognises the zjsonpatch call
 * itself, spends no model call, and blocks it with the options from failure-classes.md.
 */
class Jackson2OnlyLibraryFixLoopTest {

    @TempDir
    Path tempDir;

    @Test
    void blocksTheCallWithItsOptionsWithoutAskingTheModel() throws IOException, URISyntaxException {
        Path project = TestRepos.fromFixture(Path.of("src/test/projects/jackson2-library"), tempDir.resolve("app"))
                .toRealPath();
        Path recorded = Path.of(getClass().getResource("/maven-output/jackson2-library-after-recipe.txt").toURI());
        Path dockerDir = Files.createDirectories(tempDir.resolve("docker"));
        Files.writeString(dockerDir.resolve("build.txt"), Files.readString(recorded), StandardCharsets.UTF_8);
        FakeDocker docker = FakeDocker.withRun(dockerDir, "cat \"$DIR/build.txt\"; exit 1");
        FakeModelClient model = new FakeModelClient();
        FixLoop loop = new FixLoop(new SandboxRunner(SandboxConfig.defaults().withDocker(docker.executable())), model,
                FailureClasses.bundled(), tempDir.resolve("runs"));
        List<String> progress = new ArrayList<>();

        FixLoopResult result = loop.run(new FixTarget(GitRepository.open(project), "", List.of()),
                new FixOptions(Duration.ofMinutes(1), new BigDecimal("3"), false), progress::add);

        assertThat(model.requests).isEmpty();
        assertThat(result.modelCalls()).isZero();
        assertThat(result.outcome()).isEqualTo(FixLoopResult.Outcome.BLOCKED);
        assertThat(result.blocked()).singleElement().asString()
                .startsWith("COMPILE ChangeTracker.java:21: JACKSON2_ONLY_LIBRARY needs a person to decide: "
                        + "zjsonpatch only accepts Jackson 2 types, so this call can't move to Jackson 3. "
                        + "Options: keep Jackson 2 for this call site: ");
        assertThat(progress).contains(
                "[-] classify COMPILE ChangeTracker.java:21 -> JACKSON2_ONLY_LIBRARY (no AI: zjsonpatch)");
        List<Attempt> attempts = RunStore.open(result.runDir()).attempts();
        assertThat(attempts).singleElement().satisfies(attempt -> {
            assertThat(attempt.step()).isEqualTo(Attempt.CLASSIFY);
            assertThat(attempt.failureClass()).isEqualTo("JACKSON2_ONLY_LIBRARY");
            assertThat(attempt.model()).isEqualTo("none");
            assertThat(attempt.costUsd()).isZero();
        });
    }
}
