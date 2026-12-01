package dev.ferryman.errors;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/** Real Maven output from {@code src/test/resources/maven-output}. */
final class Samples {

    private Samples() {}

    static String load(String name) {
        try (InputStream in = Samples.class.getResourceAsStream("/maven-output/" + name)) {
            if (in == null) {
                throw new IllegalArgumentException("No sample named " + name);
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /**
     * The sample's lines in the given 1-based inclusive ranges, joined like a {@code rawExcerpt}.
     * {@code lines("x.txt", 3, 5, 9, 9)} is lines 3, 4, 5 and 9.
     *
     * <p>Lines are numbered like grep and editors do (by {@code \n} only); output from runs without {@code -B}
     * also contains {@code \r} in download progress lines.
     */
    static String lines(String name, int... ranges) {
        List<String> all = List.of(load(name).split("\n", -1));
        List<String> picked = new ArrayList<>();
        for (int r = 0; r < ranges.length; r += 2) {
            for (int line = ranges[r]; line <= ranges[r + 1]; line++) {
                picked.add(all.get(line - 1));
            }
        }
        return String.join("\n", picked);
    }

    /** Every {@code [ERROR]} line of the output is in exactly one error's excerpt, and nothing else is. */
    static void assertEveryErrorLineKeptOnce(String output, List<BuildError> errors) {
        List<String> expected = output.lines().filter(line -> line.startsWith("[ERROR]")).sorted().toList();
        List<String> actual = errors.stream()
                .flatMap(error -> error.rawExcerpt().lines())
                .filter(line -> line.startsWith("[ERROR]"))
                .sorted()
                .toList();
        assertThat(actual).isEqualTo(expected);
    }
}
