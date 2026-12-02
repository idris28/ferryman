package dev.ferryman.llm;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.anthropic.core.ObjectMappers;
import com.anthropic.errors.NoCredentialsException;
import com.anthropic.models.beta.messages.BetaMessage;
import com.anthropic.models.beta.messages.MessageCreateParams;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Request building and response handling, without calling the API. */
class AnthropicModelClientTest {

    private static BetaMessage message(String json) throws Exception {
        return ObjectMappers.jsonMapper().readValue(json, BetaMessage.class);
    }

    @Test
    void requestsOpus55WithEffortAndTheRefusalFallback() throws Exception {
        MessageCreateParams params =
                AnthropicModelClient.params(new ModelRequest("Fix this", ModelRequest.Effort.HIGH, 16000));

        String body = ObjectMappers.jsonMapper().writeValueAsString(params._body());
        assertThat(body)
                .contains("\"model\":\"claude-opus-5-5\"")
                .contains("\"max_tokens\":16000")
                .contains("\"effort\":\"high\"")
                .contains("\"fallbacks\":\"default\"")
                .contains("Fix this")
                .doesNotContain("\"thinking\"");
        assertThat(params._headers().values("anthropic-beta")).contains("server-side-fallback-2026-07-01");
    }

    @Test
    void lowEffortForSmallTasks() throws Exception {
        MessageCreateParams params =
                AnthropicModelClient.params(new ModelRequest("Classify", ModelRequest.Effort.LOW, 2000));

        assertThat(ObjectMappers.jsonMapper().writeValueAsString(params._body())).contains("\"effort\":\"low\"");
    }

    @Test
    void readsTextStopReasonUsageAndCost() throws Exception {
        // Shape of a Messages API response; replaced by a recorded one after the first real run.
        BetaMessage message = message("""
                {"id":"msg_01","type":"message","role":"assistant","model":"claude-opus-5-5",
                 "content":[{"type":"thinking","thinking":"","signature":"sig"},
                            {"type":"text","text":"```diff\\n--- a/x\\n```"},
                            {"type":"text","text":"WHY: moved import"}],
                 "stop_reason":"end_turn","stop_sequence":null,
                 "usage":{"input_tokens":6000,"output_tokens":2000,
                          "cache_creation_input_tokens":0,"cache_read_input_tokens":0}}
                """);

        ModelReply reply = AnthropicModelClient.reply(message);

        assertThat(reply.text()).isEqualTo("```diff\n--- a/x\n```\nWHY: moved import");
        assertThat(reply.model()).isEqualTo("claude-opus-5-5");
        assertThat(reply.stopReason()).isEqualTo("end_turn");
        assertThat(reply.complete()).isTrue();
        assertThat(reply.usage()).isEqualTo(new TokenUsage(6000, 0, 0, 2000));
        // 6000 * $4/M + 2000 * $20/M
        assertThat(reply.costUsd()).isEqualByComparingTo("0.064");
    }

    @Test
    void countsEveryIterationAfterARefusalFallback() throws Exception {
        BetaMessage message = message("""
                {"id":"msg_02","type":"message","role":"assistant","model":"claude-opus-4-8",
                 "content":[{"type":"text","text":"BLOCKED"}],
                 "stop_reason":"end_turn","stop_sequence":null,
                 "usage":{"input_tokens":1000,"output_tokens":100,
                          "iterations":[
                            {"type":"message","model":"claude-opus-5-5","input_tokens":1000,"output_tokens":50,
                             "cache_creation_input_tokens":0,"cache_read_input_tokens":0},
                            {"type":"message","model":"claude-opus-4-8","input_tokens":1000,"output_tokens":100,
                             "cache_creation_input_tokens":0,"cache_read_input_tokens":0}]}}
                """);

        ModelReply reply = AnthropicModelClient.reply(message);

        assertThat(reply.model()).isEqualTo("claude-opus-4-8");
        assertThat(reply.usage()).isEqualTo(new TokenUsage(2000, 0, 0, 150));
        // (1000*4 + 50*20) / 1M on Opus 5.5 + (1000*5 + 100*25) / 1M on Opus 4.8
        assertThat(reply.costUsd()).isEqualByComparingTo(new BigDecimal("0.0125"));
    }

    @Test
    void explainsMissingCredentials() {
        AnthropicModelClient client = new AnthropicModelClient(() -> {
            throw new NoCredentialsException(List.of());
        });

        assertThatThrownBy(() -> client.send(new ModelRequest("x", ModelRequest.Effort.LOW, 100)))
                .isInstanceOf(ModelException.class)
                .hasMessageContaining("ANTHROPIC_API_KEY");
    }
}
