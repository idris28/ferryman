package dev.ferryman.fix;

import static org.assertj.core.api.Assertions.assertThat;

import dev.ferryman.errors.BuildError;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

class PromptValuesTest {

    @Test
    void numbersLines() {
        assertThat(PromptValues.numbered("a\n\nb\n")).isEqualTo("   1 | a\n   2 | \n   3 | b\n");
    }

    @Test
    void listsFilesOrNone() {
        Map<String, String> files = new LinkedHashMap<>();
        files.put("A.java", "class A {}");
        files.put("pom.xml", "<project/>");

        assertThat(PromptValues.files(files))
                .isEqualTo("### A.java\n```\n   1 | class A {}\n```\n\n### pom.xml\n```\n   1 | <project/>\n```");
        assertThat(PromptValues.files(Map.of())).isEqualTo("(none)");
    }

    @Test
    void writesTheErrorAsJsonWithEveryField() {
        String json = PromptValues.errorJson(
                new BuildError(BuildError.Kind.TEST, null, null, null, "demo.FooTest#bar", "boom", "[ERROR] x"));

        assertThat(json)
                .contains("\"kind\" : \"TEST\"")
                .contains("\"file\" : null")
                .contains("\"symbol\" : \"demo.FooTest#bar\"")
                .contains("\"rawExcerpt\" : \"[ERROR] x\"");
    }
}
