package dev.ferryman.fix;

import dev.ferryman.errors.BuildError;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * The {@code Caused by} lines of one build's Surefire and Failsafe reports ({@code target/surefire-reports/*.txt},
 * {@code target/failsafe-reports/*.txt}), read right after that build. Maven's console output cuts stack traces
 * short, so the real reason a test failed (e.g. two primary beans) is often only in these files. Read per build
 * because {@code target/} isn't reset when a patch is rejected: later reports may belong to a rejected attempt.
 */
public final class TestReports {

    /** At most this many of the deepest distinct {@code Caused by} lines are kept per report. */
    static final int ROOT_CAUSE_LINES = 3;
    private static final int LINE_LENGTH = 400;
    private static final int SEARCH_DEPTH = 6;

    /** The deepest {@code Caused by} lines of a failed test, and the report they come from (relative path). */
    public record RootCause(String report, String lines) {}

    /** Report path (relative to the project) to its deepest causes, in path order; reports without any too. */
    private final Map<String, List<String>> causes;

    private TestReports(Map<String, List<String>> causes) {
        this.causes = causes;
    }

    public static TestReports none() {
        return new TestReports(Map.of());
    }

    public static TestReports read(Path project) {
        Map<String, List<String>> causes = new LinkedHashMap<>();
        try (Stream<Path> paths = Files.walk(project, SEARCH_DEPTH)) {
            paths.filter(Files::isRegularFile)
                    .filter(path -> !path.toString().contains("/.git/"))
                    .filter(path -> path.getParent() != null
                            && (path.getParent().endsWith(Path.of("target", "surefire-reports"))
                                    || path.getParent().endsWith(Path.of("target", "failsafe-reports"))))
                    .filter(path -> path.getFileName().toString().endsWith(".txt"))
                    .sorted()
                    .forEach(path -> causes.put(project.relativize(path).toString(), causedBy(path)));
        } catch (IOException | UncheckedIOException e) {
            return none();
        }
        return new TestReports(causes);
    }

    /**
     * For a failed test: the causes from its class's report or, when that has none (a Spring context that failed in
     * an earlier class isn't loaded again), from the first report in the same folder that has some.
     */
    public Optional<RootCause> rootCause(BuildError error) {
        if (error.kind() != BuildError.Kind.TEST || error.symbol() == null) {
            return Optional.empty();
        }
        String ownName = error.symbol().split("#", 2)[0] + ".txt";
        List<String> own = causes.keySet().stream().filter(report -> Path.of(report).getFileName().toString()
                .equals(ownName)).toList();
        List<String> ordered = new ArrayList<>(own);
        causes.keySet().stream()
                .filter(report -> !own.contains(report)
                        && own.stream().anyMatch(o -> Path.of(o).getParent().equals(Path.of(report).getParent())))
                .forEach(ordered::add);
        return ordered.stream().filter(report -> !causes.get(report).isEmpty()).findFirst()
                .map(report -> new RootCause(report, String.join("\n", causes.get(report))));
    }

    private static List<String> causedBy(Path report) {
        List<String> found = new ArrayList<>();
        try {
            for (String line : Files.readAllLines(report, StandardCharsets.UTF_8)) {
                String text = line.strip();
                if (text.startsWith("Caused by:")) {
                    String clipped = text.length() <= LINE_LENGTH ? text : text.substring(0, LINE_LENGTH - 3) + "...";
                    found.remove(clipped);
                    found.add(clipped);
                }
            }
        } catch (IOException | UncheckedIOException e) {
            return List.of();
        }
        return List.copyOf(found.subList(Math.max(0, found.size() - ROOT_CAUSE_LINES), found.size()));
    }
}
