package dev.ferryman.baseline;

import static org.assertj.core.api.Assertions.assertThat;

import dev.ferryman.sandbox.FakeDocker;
import dev.ferryman.sandbox.SandboxConfig;
import dev.ferryman.sandbox.SandboxRunner;
import java.nio.file.Path;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class MavenBaselineRunnerTest {

    @TempDir
    Path tempDir;

    private BaselineResult runWithSavedOutput(String output, int exitCode) throws Exception {
        String run = "cat '" + MavenOutput.path(output) + "'; exit " + exitCode;
        FakeDocker docker = FakeDocker.withRun(tempDir, run);
        SandboxRunner sandbox = new SandboxRunner(SandboxConfig.defaults().withDocker(docker.executable()));

        BaselineResult result = new MavenBaselineRunner(sandbox).run(tempDir, Duration.ofSeconds(20));

        assertThat(docker.calls()).anySatisfy(call -> assertThat(call).endsWith(" mvn -B -ntp verify"));
        return result;
    }

    @Test
    void runsMavenVerifyWithoutQuietModeSoTheSummaryIsPrinted() {
        assertThat(MavenBaselineRunner.COMMAND).containsExactly("mvn", "-B", "-ntp", "verify");
    }

    @Test
    void reportsAGreenBaselineWithTestCount() throws Exception {
        BaselineResult result = runWithSavedOutput(MavenOutput.SPRING_BOOT_GREEN, 0);

        assertThat(result.green()).isTrue();
        assertThat(result.testsRun()).isEqualTo(3);
    }

    @Test
    void reportsARedBaseline() throws Exception {
        BaselineResult result = runWithSavedOutput(MavenOutput.RED_TESTS, 1);

        assertThat(result.green()).isFalse();
        assertThat(result.tests()).contains(new TestSummary(4, 1, 1, 1));
    }
}
