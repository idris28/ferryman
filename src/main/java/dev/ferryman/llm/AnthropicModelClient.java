package dev.ferryman.llm;

import com.anthropic.client.AnthropicClient;
import com.anthropic.client.okhttp.AnthropicOkHttpClient;
import com.anthropic.errors.AnthropicException;
import com.anthropic.errors.NoCredentialsException;
import com.anthropic.errors.UnauthorizedException;
import com.anthropic.models.beta.AnthropicBeta;
import com.anthropic.models.beta.messages.BetaContentBlock;
import com.anthropic.models.beta.messages.BetaMessage;
import com.anthropic.models.beta.messages.BetaOutputConfig;
import com.anthropic.models.beta.messages.BetaUsage;
import com.anthropic.models.beta.messages.MessageCreateParams;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/**
 * Calls Claude through the official Anthropic Java SDK.
 *
 * <p>Claude Opus 5.5 with adaptive thinking (always on for this model; depth set by effort). Requests opt into
 * the server-side refusal fallback, so a refused request is answered by a fallback model instead of failing;
 * the cost of every iteration is counted. Credentials come from the environment ({@code ANTHROPIC_API_KEY},
 * or an {@code ant auth login} profile).
 */
public final class AnthropicModelClient implements ModelClient {

    public static final String MODEL = "claude-opus-5-5";

    private final Supplier<AnthropicClient> clientFactory;
    private AnthropicClient client;

    /** Uses credentials from the environment; the SDK client is created on the first call. */
    public AnthropicModelClient() {
        this(AnthropicOkHttpClient::fromEnv);
    }

    AnthropicModelClient(Supplier<AnthropicClient> clientFactory) {
        this.clientFactory = clientFactory;
    }

    @Override
    public ModelReply send(ModelRequest request) {
        try {
            BetaMessage message = client().beta().messages().create(params(request));
            return reply(message);
        } catch (NoCredentialsException | UnauthorizedException e) {
            throw new ModelException(
                    "No usable Anthropic credentials. Set ANTHROPIC_API_KEY or run 'ant auth login'.", e);
        } catch (AnthropicException e) {
            throw new ModelException("Model call failed: " + e.getMessage(), e);
        }
    }

    static MessageCreateParams params(ModelRequest request) {
        return MessageCreateParams.builder()
                .model(MODEL)
                .maxTokens(request.maxTokens())
                .outputConfig(BetaOutputConfig.builder()
                        .effort(request.effort() == ModelRequest.Effort.HIGH
                                ? BetaOutputConfig.Effort.HIGH
                                : BetaOutputConfig.Effort.LOW)
                        .build())
                .addBeta(AnthropicBeta.SERVER_SIDE_FALLBACK_2026_07_01)
                .fallbacksDefault()
                .addUserMessage(request.prompt())
                .build();
    }

    static ModelReply reply(BetaMessage message) {
        String text = message.content().stream()
                .map(BetaContentBlock::text)
                .flatMap(Optional::stream)
                .map(block -> block.text())
                .collect(Collectors.joining("\n"));
        String model = message.model().asString();
        String stopReason = message.stopReason().map(reason -> reason.asString()).orElse("unknown");
        BetaUsage usage = message.usage();

        TokenUsage total;
        BigDecimal cost;
        List<BetaUsage.Iteration> iterations = usage.iterations().orElse(List.of());
        if (iterations.isEmpty()) {
            total = new TokenUsage(
                    usage.inputTokens(),
                    usage.cacheCreationInputTokens().orElse(0L),
                    usage.cacheReadInputTokens().orElse(0L),
                    usage.outputTokens());
            cost = Pricing.cost(model, total);
        } else {
            // After a refusal fallback each attempt is billed on its own model.
            total = TokenUsage.NONE;
            cost = BigDecimal.ZERO;
            for (BetaUsage.Iteration iteration : iterations) {
                TokenUsage part = new TokenUsage(
                        iteration.inputTokens(),
                        iteration.cacheCreationInputTokens(),
                        iteration.cacheReadInputTokens(),
                        iteration.outputTokens());
                String iterationModel = iteration.model().map(m -> m.asString()).orElse(model);
                total = total.plus(part);
                cost = cost.add(Pricing.cost(iterationModel, part));
            }
        }
        return new ModelReply(text, model, stopReason, total, cost);
    }

    private synchronized AnthropicClient client() {
        if (client == null) {
            client = clientFactory.get();
        }
        return client;
    }
}
