package dev.ferryman.baseline;

import static org.assertj.core.api.Assertions.assertThat;

import dev.ferryman.baseline.BaselineResult.Status;
import dev.ferryman.sandbox.SandboxResult;
import java.time.Duration;
import org.junit.jupiter.api.Test;

class BaselineResultTest {

    private final SurefireSummaryParser parser = new SurefireSummaryParser();

    @Test
    void greenWhenMavenSucceeds() {
        BaselineResult result = BaselineResult.from(build(0, false, MavenOutput.SPRING_BOOT_GREEN), parser);

        assertThat(result.status()).isEqualTo(Status.GREEN);
        assertThat(result.green()).isTrue();
        assertThat(result.testsRun()).isEqualTo(3);
    }

    @Test
    void redWhenTestsFail() {
        BaselineResult result = BaselineResult.from(build(1, false, MavenOutput.RED_TESTS), parser);

        assertThat(result.status()).isEqualTo(Status.RED);
        assertThat(result.tests()).contains(new TestSummary(4, 1, 1, 1));
    }

    @Test
    void redWithNoTestsWhenCompilationFails() {
        BaselineResult result = BaselineResult.from(build(1, false, MavenOutput.COMPILE_ERROR), parser);

        assertThat(result.status()).isEqualTo(Status.RED);
        assertThat(result.tests()).isEmpty();
        assertThat(result.testsRun()).isZero();
    }

    @Test
    void redWhenTimedOutEvenIfTheExitCodeIsZero() {
        BaselineResult result = BaselineResult.from(build(0, true, MavenOutput.SPRING_BOOT_GREEN), parser);

        assertThat(result.status()).isEqualTo(Status.RED);
    }

    private static SandboxResult build(int exitCode, boolean timedOut, String output) {
        return new SandboxResult(exitCode, MavenOutput.load(output), "", timedOut, Duration.ofSeconds(12));
    }
}
