package dev.ferryman.fix;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.ferryman.errors.BuildError;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class FixContextTest {

    private static final BuildError ERROR =
            new BuildError(BuildError.Kind.COMPILE, "A.java", 1, 1, null, "cannot find symbol", "x");

    @Test
    void editableFilesAreTheAllowedOnesAndEverythingIsSent() {
        Map<String, String> editable = new LinkedHashMap<>();
        editable.put("A.java", "class A {}");
        editable.put("pom.xml", "<project/>");

        FixContext context = new FixContext(ERROR, "key", FailureClasses.bundled().unknown(), editable,
                Map.of("B.java", "class B {}"), List.of(), "None");

        assertThat(context.allowedFiles()).containsExactly("A.java", "pom.xml");
        assertThat(context.filesSent()).containsExactly("A.java", "pom.xml", "B.java");
    }

    @Test
    void mapsAreReadOnlyCopies() {
        Map<String, String> editable = new LinkedHashMap<>(Map.of("A.java", "x"));
        FixContext context = new FixContext(ERROR, "key", FailureClasses.bundled().unknown(), editable, Map.of(), List.of(), "None");

        editable.put("B.java", "y");

        assertThat(context.editableFiles()).containsOnlyKeys("A.java");
        assertThatThrownBy(() -> context.editableFiles().put("C", "z")).isInstanceOf(UnsupportedOperationException.class);
    }
}
