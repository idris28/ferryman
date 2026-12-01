package dev.ferryman.maven;

import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Reads the output of {@code versions:display-parent-updates}:
 *
 * <pre>
 * [INFO] The parent project has a newer version:
 * [INFO]   org.springframework.boot:spring-boot-starter-parent  4.0.10 -&gt; 4.2.0
 * </pre>
 */
public final class ParentUpdateParser {

    /** A newer parent version offered by the versions plugin. */
    public record ParentUpdate(String groupId, String artifactId, String currentVersion, String newVersion) {}

    private static final String HEADER = "The parent project has a newer version:";

    private static final Pattern UPDATE = Pattern.compile(
            "^(?:\\[INFO\\])?\\s*([^\\s:]+):([^\\s:]+)\\s+[.\\s]*(\\S+)\\s+->\\s+(\\S+)\\s*$");

    /** Empty when the output says the parent is already the latest version. */
    public Optional<ParentUpdate> parse(String output) {
        List<String> lines = output.lines().toList();
        for (int i = 0; i < lines.size() - 1; i++) {
            if (lines.get(i).contains(HEADER)) {
                Matcher matcher = UPDATE.matcher(lines.get(i + 1));
                if (matcher.matches()) {
                    return Optional.of(new ParentUpdate(
                            matcher.group(1), matcher.group(2), matcher.group(3), matcher.group(4)));
                }
                throw new IllegalArgumentException("Unexpected line after '" + HEADER + "': " + lines.get(i + 1));
            }
        }
        return Optional.empty();
    }
}
