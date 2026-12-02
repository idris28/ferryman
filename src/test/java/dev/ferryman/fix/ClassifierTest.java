package dev.ferryman.fix;

import static org.assertj.core.api.Assertions.assertThat;

import dev.ferryman.errors.BuildError;
import dev.ferryman.fix.Classifier.Classification;
import dev.ferryman.llm.ModelReply;
import dev.ferryman.llm.ModelRequest;
import dev.ferryman.llm.TokenUsage;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class ClassifierTest {

    private static final BuildError ERROR = new BuildError(BuildError.Kind.COMPILE,
            "src/main/java/demo/JacksonConfig.java", 17, 5, "class Jackson2ObjectMapperBuilderCustomizer",
            "cannot find symbol", "[ERROR] /work/src/main/java/demo/JacksonConfig.java:[17,5] cannot find symbol");

    private final Classifier classifier = new Classifier(FailureClasses.bundled());

    private static ModelReply reply(String text, String stopReason) {
        return new ModelReply(text, "claude-opus-5-5", stopReason, TokenUsage.NONE, BigDecimal.ZERO);
    }

    @Test
    void buildsALowEffortRequestWithClassesErrorAndSource() {
        ModelRequest request = classifier.request(ERROR, ">  17 | Jackson2ObjectMapperBuilderCustomizer x", "not a test");

        assertThat(request.effort()).isEqualTo(ModelRequest.Effort.LOW);
        assertThat(request.maxTokens()).isEqualTo(Classifier.MAX_TOKENS);
        assertThat(request.prompt())
                .contains("### JACKSON_3\n- `package org.springframework.boot.autoconfigure.jackson does not exist`")
                .contains("\"symbol\" : \"class Jackson2ObjectMapperBuilderCustomizer\"")
                .contains(">  17 | Jackson2ObjectMapperBuilderCustomizer x")
                .contains("(before the upgrade)?\nnot a test")
                .doesNotContain("{{")
                .doesNotContain("<!--");
    }

    @Test
    void readsTheJsonAnswer() {
        Classification answer = classifier.parse(reply(
                "{\"class\": \"JACKSON_3\", \"confidence\": 0.92, \"reason\": \"Jackson 2 Boot customizer removed\"}",
                "end_turn"));

        assertThat(answer).isEqualTo(new Classification("JACKSON_3", 0.92, "Jackson 2 Boot customizer removed"));
    }

    @Test
    void readsTheRecordedJackson3Answer() {
        Classification answer = classifier.parse(RecordedReplies.reply(RecordedReplies.JACKSON3_CLASSIFY));

        assertThat(answer).isEqualTo(new Classification("JACKSON_3", 0.97,
                "Missing org.springframework.boot.autoconfigure.jackson package for "
                        + "Jackson2ObjectMapperBuilderCustomizer; explicitly listed JACKSON_3 signal."));
    }

    @Test
    void toleratesTextAroundTheJson() {
        Classification answer = classifier.parse(reply(
                "```json\n{\"class\": \"ENVIRONMENT\", \"confidence\": 0.7, \"reason\": \"failed on baseline\"}\n```",
                "end_turn"));

        assertThat(answer.className()).isEqualTo("ENVIRONMENT");
    }

    @Test
    void anInventedClassBecomesUnknown() {
        Classification answer = classifier.parse(reply(
                "{\"class\": \"JACKSON_4\", \"confidence\": 0.9, \"reason\": \"x\"}", "end_turn"));

        assertThat(answer.className()).isEqualTo("UNKNOWN");
        assertThat(answer.reason()).contains("JACKSON_4");
    }

    @Test
    void anUnusableReplyBecomesUnknown() {
        assertThat(classifier.parse(reply("I think it is Jackson.", "end_turn")).className()).isEqualTo("UNKNOWN");
        assertThat(classifier.parse(reply("{\"class\": ", "end_turn")).className()).isEqualTo("UNKNOWN");
        assertThat(classifier.parse(reply("{\"class\": \"JACKSON_3\"}", "max_tokens")).reason())
                .isEqualTo("reply ended with max_tokens");
    }
}
