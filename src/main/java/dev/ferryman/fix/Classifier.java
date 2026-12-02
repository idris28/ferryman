package dev.ferryman.fix;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.ferryman.errors.BuildError;
import dev.ferryman.llm.ModelReply;
import dev.ferryman.llm.ModelRequest;
import java.io.IOException;
import java.util.Map;
import java.util.Objects;

/**
 * Puts one build error into a failure class with {@code prompts/classify.md}. The caller sends the request,
 * so the cost budget can be checked first.
 */
public final class Classifier {

    static final long MAX_TOKENS = 4_000;

    private static final ObjectMapper JSON = new ObjectMapper();

    private final FailureClasses classes;
    private final PromptTemplate template = PromptTemplate.load("classify");

    public Classifier(FailureClasses classes) {
        this.classes = Objects.requireNonNull(classes, "classes");
    }

    /**
     * @param sourceExcerpt    numbered source lines around the error, or a note that there are none
     * @param failedOnBaseline {@code yes}, {@code no} or {@code not a test}
     */
    public ModelRequest request(BuildError error, String sourceExcerpt, String failedOnBaseline) {
        String prompt = template.render(Map.of(
                "failure_classes", classes.forClassifier(),
                "error_json", PromptValues.errorJson(error),
                "source_excerpt", sourceExcerpt,
                "failed_on_baseline", failedOnBaseline));
        return new ModelRequest(prompt, ModelRequest.Effort.LOW, MAX_TOKENS);
    }

    /** Reads the reply; anything unusable or naming a class that doesn't exist becomes {@code UNKNOWN}. */
    public Classification parse(ModelReply reply) {
        if (!reply.complete()) {
            return Classification.unknown("reply ended with " + reply.stopReason());
        }
        String text = reply.text();
        int start = text.indexOf('{');
        int end = text.lastIndexOf('}');
        if (start < 0 || end < start) {
            return Classification.unknown("no JSON in reply");
        }
        try {
            JsonNode node = JSON.readTree(text.substring(start, end + 1));
            String name = node.path("class").asText("");
            double confidence = node.path("confidence").asDouble(0.0);
            String reason = node.path("reason").asText("");
            if (classes.get(name).isEmpty()) {
                return Classification.unknown("model answered unknown class '" + name + "'");
            }
            return new Classification(name, confidence, reason);
        } catch (IOException e) {
            return Classification.unknown("unreadable JSON in reply");
        }
    }

    /** The classifier's answer. */
    public record Classification(String className, double confidence, String reason) {

        public Classification {
            Objects.requireNonNull(className, "className");
            Objects.requireNonNull(reason, "reason");
        }

        static Classification unknown(String reason) {
            return new Classification(FailureClasses.UNKNOWN, 0.0, reason);
        }
    }
}
