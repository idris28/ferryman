package dev.ferryman.sandbox;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import org.junit.jupiter.api.Test;

class SandboxExceptionTest {

    @Test
    void keepsMessageAndCause() {
        IOException cause = new IOException("no such file");

        SandboxException exception = new SandboxException("docker missing", cause);

        assertThat(exception).hasMessage("docker missing").hasCause(cause);
        assertThat(new SandboxException("x")).hasNoCause();
    }
}
