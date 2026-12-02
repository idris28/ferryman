package dev.ferryman.report;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

/**
 * Finds the Java files that use Spring Security, so the report can point at every change to them, whether the
 * recipe, the formatter or a patch made it. A file counts when it mentions {@value #MARKER} anywhere (imports,
 * fully qualified names).
 */
public final class SecurityFiles {

    static final String MARKER = "org.springframework.security";

    private SecurityFiles() {}

    /** Java files under {@code root} (skipping {@code target/} and {@code .git}), relative to it, sorted. */
    public static List<String> in(Path root) {
        try (Stream<Path> files = Files.walk(root)) {
            return files.filter(path -> path.toString().endsWith(".java"))
                    .filter(Files::isRegularFile)
                    .map(root::relativize)
                    .filter(path -> !startsWithAny(path, "target", ".git") && !path.toString().contains("/target/"))
                    .filter(path -> mentionsSecurity(root.resolve(path)))
                    .map(path -> path.toString().replace('\\', '/'))
                    .sorted()
                    .toList();
        } catch (IOException e) {
            throw new UncheckedIOException("Could not look for Spring Security files in " + root, e);
        }
    }

    private static boolean startsWithAny(Path path, String... names) {
        for (String name : names) {
            if (path.startsWith(name)) {
                return true;
            }
        }
        return false;
    }

    private static boolean mentionsSecurity(Path file) {
        try {
            // Lenient decoding: a Latin-1 source file must not stop the report.
            return new String(Files.readAllBytes(file), StandardCharsets.UTF_8).contains(MARKER);
        } catch (IOException e) {
            throw new UncheckedIOException("Could not read " + file, e);
        }
    }
}
