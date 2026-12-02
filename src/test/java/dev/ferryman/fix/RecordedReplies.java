package dev.ferryman.fix;

import dev.ferryman.llm.ModelReply;
import dev.ferryman.llm.TokenUsage;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;

/**
 * Real Claude Opus 5.5 replies from the live runs (2026-12-02), in {@code src/test/resources/model-replies}: the
 * text exactly as the model returned it.
 */
final class RecordedReplies {

    /** classify.md for the post-recipe JacksonConfig error: 2069 input, 94 output tokens, US$0.010156. */
    static final String JACKSON3_CLASSIFY = "jackson3-classify.txt";

    /** fix.md for the same error: 4010 input, 1543 output tokens, US$0.0469. The patch was kept; build green. */
    static final String JACKSON3_FIX = "jackson3-fix.txt";

    /**
     * fix.md for PlatformTest in the test-weakening live run (2026-12-02): 1931 input, 283 output tokens,
     * US$0.013384. The model declined to weaken the test and replied BLOCKED with options for a person.
     */
    static final String TEST_WEAKENING_BLOCKED = "test-weakening-blocked.txt";

    private RecordedReplies() {}

    static String text(String name) {
        try (InputStream in = RecordedReplies.class.getResourceAsStream("/model-replies/" + name)) {
            if (in == null) {
                throw new IllegalArgumentException("No recorded reply " + name);
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    static ModelReply reply(String name) {
        return new ModelReply(text(name), "claude-opus-5-5", "end_turn", TokenUsage.NONE, BigDecimal.ZERO);
    }
}
