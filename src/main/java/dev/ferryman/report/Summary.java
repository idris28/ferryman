package dev.ferryman.report;

import java.util.Objects;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * The model-written summary at the top of the report, or why there is none. The report is complete without it.
 *
 * @param text        the summary (Markdown), or null
 * @param unavailable why there is no summary, or null when there is one
 */
public record Summary(String text, String unavailable) {

    private static final Pattern LEADING_HEADING = Pattern.compile("^#{1,6}\\s*Summary\\s*\\R", Pattern.CASE_INSENSITIVE);

    public Summary {
        if ((text == null) == (unavailable == null)) {
            throw new IllegalArgumentException("A summary has either text or a reason it is unavailable");
        }
    }

    /** A leading {@code ## Summary} heading is dropped: the report has its own. */
    public static Summary written(String text) {
        String stripped = Objects.requireNonNull(text, "text").strip();
        return new Summary(LEADING_HEADING.matcher(stripped).replaceFirst("").strip(), null);
    }

    public static Summary unavailable(String reason) {
        return new Summary(null, Objects.requireNonNull(reason, "reason"));
    }

    public Optional<String> textIfWritten() {
        return Optional.ofNullable(text);
    }
}
