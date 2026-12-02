package dev.ferryman.fix;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A prompt from {@code src/main/resources/prompts/*.md} with {@code {{placeholders}}}.
 *
 * <p>{@code <!-- -->} comments are notes for whoever fills the template and are removed before sending.
 * Rendering fails when a placeholder has no value or a value has no placeholder, so a renamed placeholder
 * can't silently send an empty section.
 */
public final class PromptTemplate {

    private static final Pattern PLACEHOLDER = Pattern.compile("\\{\\{([a-z_]+)}}");
    private static final Pattern COMMENT_LINE = Pattern.compile("(?ms)^[ \\t]*<!--.*?-->[ \\t]*\\R");
    private static final Pattern COMMENT = Pattern.compile("(?s)<!--.*?-->");

    private final String name;
    private final String text;
    private final Set<String> placeholders;

    PromptTemplate(String name, String rawText) {
        this.name = name;
        this.text = COMMENT.matcher(COMMENT_LINE.matcher(rawText).replaceAll("")).replaceAll("");
        Set<String> found = new LinkedHashSet<>();
        Matcher matcher = PLACEHOLDER.matcher(text);
        while (matcher.find()) {
            found.add(matcher.group(1));
        }
        this.placeholders = Set.copyOf(found);
    }

    /** Loads {@code prompts/<name>.md} from the classpath. */
    public static PromptTemplate load(String name) {
        String resource = "/prompts/" + name + ".md";
        try (InputStream in = PromptTemplate.class.getResourceAsStream(resource)) {
            if (in == null) {
                throw new IllegalArgumentException("No prompt " + resource);
            }
            return new PromptTemplate(name, new String(in.readAllBytes(), StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public Set<String> placeholders() {
        return placeholders;
    }

    /** Fills every placeholder. Values are inserted as-is: a value containing {@code {{x}}} is not expanded. */
    public String render(Map<String, String> values) {
        if (!values.keySet().equals(placeholders)) {
            Set<String> missing = new LinkedHashSet<>(placeholders);
            missing.removeAll(values.keySet());
            Set<String> unknown = new LinkedHashSet<>(values.keySet());
            unknown.removeAll(placeholders);
            throw new IllegalArgumentException(
                    "Prompt " + name + ": missing values " + missing + ", unknown values " + unknown);
        }
        return PLACEHOLDER.matcher(text).replaceAll(match -> Matcher.quoteReplacement(values.get(match.group(1))));
    }
}
