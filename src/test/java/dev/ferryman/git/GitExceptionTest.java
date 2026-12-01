package dev.ferryman.git;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import org.junit.jupiter.api.Test;

class GitExceptionTest {

    @Test
    void keepsMessageAndCause() {
        IOException cause = new IOException("No such file");

        assertThat(new GitException("Could not run git", cause)).hasMessage("Could not run git").hasCause(cause);
        assertThat(new GitException("dirty")).hasNoCause();
    }
}
