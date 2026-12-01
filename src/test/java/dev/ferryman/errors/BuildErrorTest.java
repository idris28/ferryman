package dev.ferryman.errors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class BuildErrorTest {

    @Test
    void allowsMissingLocationFields() {
        BuildError error = new BuildError(BuildError.Kind.OTHER, null, null, null, null, "boom", "[ERROR] boom");

        assertThat(error.file()).isNull();
        assertThat(error.line()).isNull();
    }

    @Test
    void requiresKindMessageAndExcerpt() {
        assertThatThrownBy(() -> new BuildError(null, null, null, null, null, "m", "r"))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new BuildError(BuildError.Kind.OTHER, null, null, null, null, null, "r"))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new BuildError(BuildError.Kind.OTHER, null, null, null, null, "m", null))
                .isInstanceOf(NullPointerException.class);
    }
}
