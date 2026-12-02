package dev.ferryman.llm;

import java.math.BigDecimal;
import java.util.Objects;

/**
 * The model's answer to one {@link ModelRequest}.
 *
 * @param text       the text blocks of the reply, joined
 * @param model      the model that answered (differs from the requested one after a refusal fallback)
 * @param stopReason why the model stopped, e.g. {@code end_turn}, {@code max_tokens}, {@code refusal}
 * @param usage      tokens billed, summed over all iterations
 * @param costUsd    what the call cost
 */
public record ModelReply(String text, String model, String stopReason, TokenUsage usage, BigDecimal costUsd) {

    public ModelReply {
        Objects.requireNonNull(text, "text");
        Objects.requireNonNull(model, "model");
        Objects.requireNonNull(stopReason, "stopReason");
        Objects.requireNonNull(usage, "usage");
        Objects.requireNonNull(costUsd, "costUsd");
    }

    /** The model finished normally (not cut off by max_tokens, not refused). */
    public boolean complete() {
        return stopReason.equals("end_turn") || stopReason.equals("stop_sequence");
    }
}
