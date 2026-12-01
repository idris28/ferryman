package dev.ferryman.process;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import org.junit.jupiter.api.Test;

class ProcessResultTest {

    @Test
    void succeedsOnlyWithExitCodeZeroAndNoTimeout() {
        assertThat(result(0, false).succeeded()).isTrue();
        assertThat(result(1, false).succeeded()).isFalse();
        assertThat(result(0, true).succeeded()).isFalse();
    }

    @Test
    void requiresOutputs() {
        assertThatThrownBy(() -> new ProcessResult(0, "", null, false, Duration.ZERO))
                .isInstanceOf(NullPointerException.class);
    }

    private static ProcessResult result(int exitCode, boolean timedOut) {
        return new ProcessResult(exitCode, "", "", timedOut, Duration.ofMillis(5));
    }
}
