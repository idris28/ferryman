package dev.ferryman.process;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import org.junit.jupiter.api.Test;

class ProcessExceptionTest {

    @Test
    void keepsMessageAndCause() {
        IOException cause = new IOException("No such file");

        assertThat(new ProcessException("Could not start 'git'", cause))
                .hasMessage("Could not start 'git'")
                .hasCause(cause);
    }
}
