package dev.ferryman.errors;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

class ErrorIdentityTest {

    @Test
    void ignoresLineAndColumnSoShiftedErrorsStayTheSame() {
        BuildError before = new BuildError(BuildError.Kind.COMPILE, "A.java", 17, 5, "class X", "cannot find symbol", "a");
        BuildError after = new BuildError(BuildError.Kind.COMPILE, "A.java", 19, 9, "class X", "cannot find symbol", "b");

        assertThat(ErrorIdentity.of(before)).isEqualTo(ErrorIdentity.of(after))
                .isEqualTo("COMPILE|A.java|class X|cannot find symbol");
    }

    @Test
    void differentSymbolsAreDifferentErrors() {
        List<BuildError> errors = new MavenErrorParser().parse(Samples.load("jackson3-new-error.txt"));
        List<BuildError> before = new MavenErrorParser().parse(Samples.load("jackson3-after-recipe.txt"));

        assertThat(ErrorIdentity.of(errors.get(1))).isNotEqualTo(ErrorIdentity.of(before.get(1)));
    }

    @Test
    void missingFieldsAreEmpty() {
        assertThat(ErrorIdentity.of(new BuildError(BuildError.Kind.OTHER, null, null, null, null, "boom", "x")))
                .isEqualTo("OTHER|||boom");
    }
}
