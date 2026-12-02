package dev.ferryman.llm;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

/** ModelRequest, ModelReply, TokenUsage and ModelException. */
class ModelRecordsTest {

    @Test
    void requestNeedsAPromptAndAPositiveCap() {
        assertThatThrownBy(() -> new ModelRequest(" ", ModelRequest.Effort.LOW, 10))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new ModelRequest("x", ModelRequest.Effort.LOW, 0))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void replyIsCompleteOnlyWhenTheModelFinished() {
        assertThat(reply("end_turn").complete()).isTrue();
        assertThat(reply("max_tokens").complete()).isFalse();
        assertThat(reply("refusal").complete()).isFalse();
    }

    @Test
    void usageAddsUp() {
        assertThat(new TokenUsage(1, 2, 3, 4).plus(new TokenUsage(10, 20, 30, 40)))
                .isEqualTo(new TokenUsage(11, 22, 33, 44));
        assertThatThrownBy(() -> new TokenUsage(-1, 0, 0, 0)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void exceptionKeepsItsCause() {
        IOException cause = new IOException("reset");

        assertThat(new ModelException("Model call failed", cause)).hasCause(cause);
    }

    private static ModelReply reply(String stopReason) {
        return new ModelReply("", "claude-opus-5-5", stopReason, TokenUsage.NONE, BigDecimal.ZERO);
    }
}
