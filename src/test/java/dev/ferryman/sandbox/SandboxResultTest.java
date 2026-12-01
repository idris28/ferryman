package dev.ferryman.sandbox;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import org.junit.jupiter.api.Test;

class SandboxResultTest {

    @Test
    void succeedsOnlyWithExitCodeZeroAndNoTimeout() {
        assertThat(result(0, false).succeeded()).isTrue();
        assertThat(result(1, false).succeeded()).isFalse();
        assertThat(result(0, true).succeeded()).isFalse();
        assertThat(result(137, true).succeeded()).isFalse();
    }

    @Test
    void requiresOutputs() {
        assertThatThrownBy(() -> new SandboxResult(0, null, "", false, Duration.ZERO))
                .isInstanceOf(NullPointerException.class);
    }

    private static SandboxResult result(int exitCode, boolean timedOut) {
        return new SandboxResult(exitCode, "", "", timedOut, Duration.ofSeconds(1));
    }
}
