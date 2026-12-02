package dev.ferryman.fix;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.json.JsonMapper;
import dev.ferryman.errors.BuildError;
import java.io.UncheckedIOException;
import java.util.List;
import java.util.Map;

/** Formatting shared by the classify and fix prompts. */
final class PromptValues {

    private static final ObjectMapper JSON = JsonMapper.builder().enable(SerializationFeature.INDENT_OUTPUT).build();

    private PromptValues() {}

    static String errorJson(BuildError error) {
        try {
            return JSON.writeValueAsString(error);
        } catch (JsonProcessingException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** {@code "  12 | code"}: line numbers the model can refer to, kept out of the code itself. */
    static String numbered(String content) {
        List<String> lines = content.lines().toList();
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < lines.size(); i++) {
            text.append(String.format("%4d | %s%n", i + 1, lines.get(i)));
        }
        return text.toString();
    }

    /** Each file as a heading with its numbered content, or "(none)". */
    static String files(Map<String, String> files) {
        if (files.isEmpty()) {
            return "(none)";
        }
        StringBuilder text = new StringBuilder();
        files.forEach((path, content) ->
                text.append("### ").append(path).append("\n```\n").append(numbered(content)).append("```\n\n"));
        return text.toString().strip();
    }
}
