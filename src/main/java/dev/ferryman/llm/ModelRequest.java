package dev.ferryman.llm;

import java.util.Objects;

/**
 * One prompt to the model.
 *
 * @param prompt    the filled-in prompt, sent as the user message
 * @param effort    how hard the model should think
 * @param maxTokens hard cap on output tokens, thinking included
 */
public record ModelRequest(String prompt, Effort effort, long maxTokens) {

    public enum Effort {
        LOW,
        HIGH
    }

    public ModelRequest {
        Objects.requireNonNull(prompt, "prompt");
        Objects.requireNonNull(effort, "effort");
        if (prompt.isBlank()) {
            throw new IllegalArgumentException("prompt must not be blank");
        }
        if (maxTokens <= 0) {
            throw new IllegalArgumentException("maxTokens must be positive");
        }
    }
}
