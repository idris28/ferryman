package dev.ferryman.report;

import java.util.Objects;
import java.util.Optional;

/**
 * The model-written summary at the top of the report, or why there is none. The report is complete without it.
 *
 * @param text        the summary (Markdown), or null
 * @param unavailable why there is no summary, or null when there is one
 */
public record Summary(String text, String unavailable) {

    public Summary {
        if ((text == null) == (unavailable == null)) {
            throw new IllegalArgumentException("A summary has either text or a reason it is unavailable");
        }
    }

    public static Summary written(String text) {
        return new Summary(Objects.requireNonNull(text, "text").strip(), null);
    }

    public static Summary unavailable(String reason) {
        return new Summary(null, Objects.requireNonNull(reason, "reason"));
    }

    public Optional<String> textIfWritten() {
        return Optional.ofNullable(text);
    }
}
