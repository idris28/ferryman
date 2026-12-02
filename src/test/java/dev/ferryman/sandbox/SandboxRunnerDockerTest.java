package dev.ferryman.sandbox;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Runs against the real Docker daemon. Excluded by default; run with {@code mvn test -Dgroups=docker}. */
@Tag("docker")
class SandboxRunnerDockerTest {

    @TempDir
    Path tempDir;

    private final SandboxRunner runner = new SandboxRunner(SandboxConfig.defaults());

    @Test
    void runsAsNonRootWithTheProjectMountedReadWrite() throws Exception {
        Path project = Files.createDirectories(tempDir.resolve("My Drive/app"));

        SandboxResult result = runner.run(
                project,
                List.of("sh", "-c", "id -un; pwd; touch /work/written; echo oops >&2; exit 4"),
                Duration.ofMinutes(2));

        assertThat(result.exitCode()).isEqualTo(4);
        assertThat(result.stdout()).isEqualTo("ferryman\n/work\n");
        assertThat(result.stderr()).isEqualTo("oops\n");
        assertThat(project.resolve("written")).exists();
    }

    @Test
    void killsAndRemovesTheContainerOnTimeout() throws Exception {
        SandboxResult result = runner.run(tempDir, List.of("sleep", "120"), Duration.ofSeconds(3));

        assertThat(result.timedOut()).isTrue();
        assertThat(result.duration()).isLessThan(Duration.ofSeconds(60));

        Process ps = new ProcessBuilder(
                        "docker", "ps", "--all", "--quiet", "--filter", "label=dev.ferryman.sandbox=true")
                .start();
        String running = new String(ps.getInputStream().readAllBytes());
        ps.waitFor();
        assertThat(running).isBlank();
    }

    @Test
    void leavesOutExcludedTestsOnTopOfTheProjectsOwnSettings() throws Exception {
        Path project = tempDir.resolve("red-tests");
        try (var files = Files.walk(Path.of("src/test/projects/red-tests"))) {
            for (Path source : files.filter(Files::isRegularFile).toList()) {
                Path target = project.resolve(Path.of("src/test/projects/red-tests").relativize(source).toString());
                Files.createDirectories(target.getParent());
                Files.copy(source, target);
            }
        }
        Files.writeString(project.resolve("src/test/java/demo/PassingTest.java"), """
                package demo;

                import org.junit.jupiter.api.Test;

                class PassingTest {
                    @Test
                    void passes() {}
                }
                """);
        SandboxConfig config = SandboxConfig.defaults().withExcludedTests(List.of("demo.CalculatorTest"));

        SandboxResult red = runner.run(project, List.of("mvn", "-B", "-ntp", "verify"), Duration.ofMinutes(10));
        SandboxResult green = new SandboxRunner(config).run(project, List.of("mvn", "-B", "-ntp", "verify"),
                Duration.ofMinutes(10));

        assertThat(red.succeeded()).as(red.stdout()).isFalse();
        assertThat(green.succeeded()).as(green.stdout()).isTrue();
        assertThat(green.stdout()).contains("Tests run: 1, Failures: 0, Errors: 0, Skipped: 0")
                .doesNotContain("CalculatorTest");
    }
}
