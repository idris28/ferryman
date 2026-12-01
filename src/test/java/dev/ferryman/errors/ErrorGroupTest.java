package dev.ferryman.errors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import org.junit.jupiter.api.Test;

class ErrorGroupTest {

    private static final BuildError ERROR =
            new BuildError(BuildError.Kind.DEPENDENCY, null, null, null, "g:a", "Could not find artifact g:a:jar:1", "x");

    @Test
    void reportsKindAndSize() {
        ErrorGroup group = new ErrorGroup("Could not find artifact g:a:jar:1", List.of(ERROR, ERROR));

        assertThat(group.kind()).isEqualTo(BuildError.Kind.DEPENDENCY);
        assertThat(group.size()).isEqualTo(2);
    }

    @Test
    void isNeverEmpty() {
        assertThatThrownBy(() -> new ErrorGroup("x", List.of())).isInstanceOf(IllegalArgumentException.class);
    }
}
