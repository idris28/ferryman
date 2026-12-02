package dev.ferryman.fix;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** Uses the real prompts from src/main/resources/prompts. */
class PromptTemplateTest {

    private static Map<String, String> valuesFor(PromptTemplate template) {
        Map<String, String> values = new HashMap<>();
        template.placeholders().forEach(name -> values.put(name, "<" + name + ">"));
        return values;
    }

    @Test
    void findsThePlaceholdersOfEachPrompt() {
        assertThat(PromptTemplate.load("fix").placeholders()).containsExactlyInAnyOrder(
                "failure_class", "error_json", "class_guidance", "editable_files", "pom_edit_rule",
                "related_files", "previous_attempts");
        assertThat(PromptTemplate.load("classify").placeholders()).containsExactlyInAnyOrder(
                "failure_classes", "error_json", "source_excerpt", "failed_on_baseline");
        assertThat(PromptTemplate.load("report").placeholders()).containsExactly("run_summary");
    }

    @Test
    void removesNotesForTheImplementer() {
        PromptTemplate fix = PromptTemplate.load("fix");

        String prompt = fix.render(valuesFor(fix));

        assertThat(prompt)
                .doesNotContain("<!--")
                .doesNotContain("full content with line numbers")
                .contains("## Files you may edit\n<editable_files>\n\n## pom.xml edits allowed for this class")
                .contains("Class: <failure_class>\n<error_json>");
    }

    @Test
    void insertsValuesLiterally() {
        PromptTemplate classify = PromptTemplate.load("classify");
        Map<String, String> values = valuesFor(classify);
        values.put("source_excerpt", "String s = \"{{failure_classes}}\"; // $1 \\");

        assertThat(classify.render(values)).contains("String s = \"{{failure_classes}}\"; // $1 \\");
    }

    @Test
    void refusesMissingOrUnknownValues() {
        PromptTemplate report = PromptTemplate.load("report");

        assertThatThrownBy(() -> report.render(Map.of()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("missing values [run_summary]");
        assertThatThrownBy(() -> report.render(Map.of("run_summary", "{}", "extra", "x")))
                .hasMessageContaining("unknown values [extra]");
    }

    @Test
    void stripsInlineAndMultiLineComments() {
        PromptTemplate template = new PromptTemplate("t", "A {{x}} <!-- inline -->B\n<!-- a\nb -->\nC");

        assertThat(template.render(Map.of("x", "1"))).isEqualTo("A 1 B\nC");
    }

    @Test
    void refusesAnUnknownPrompt() {
        assertThatThrownBy(() -> PromptTemplate.load("nope")).isInstanceOf(IllegalArgumentException.class);
    }
}
