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
}
