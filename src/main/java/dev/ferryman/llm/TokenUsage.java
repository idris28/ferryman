package dev.ferryman.llm;

/** Tokens billed for one model call (or one iteration of it). */
public record TokenUsage(long input, long cacheWrite, long cacheRead, long output) {

    public static final TokenUsage NONE = new TokenUsage(0, 0, 0, 0);

    public TokenUsage {
        if (input < 0 || cacheWrite < 0 || cacheRead < 0 || output < 0) {
            throw new IllegalArgumentException("token counts must not be negative");
        }
    }

    public TokenUsage plus(TokenUsage other) {
        return new TokenUsage(
                input + other.input, cacheWrite + other.cacheWrite, cacheRead + other.cacheRead, output + other.output);
    }
}
