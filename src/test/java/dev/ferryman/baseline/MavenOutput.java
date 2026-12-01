package dev.ferryman.baseline;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;

/**
 * Real {@code mvn -B -ntp verify} output, recorded by running the projects in {@code src/test/projects}
 * through the sandbox. Stored in {@code src/test/resources/maven-output}.
 */
final class MavenOutput {

    static final String SPRING_BOOT_GREEN = "spring-boot-green";
    static final String RED_TESTS = "red-tests";
    static final String MULTI_MODULE = "multi-module";
    static final String COMPILE_ERROR = "compile-error";

    private MavenOutput() {}

    static String load(String name) {
        try (InputStream in = MavenOutput.class.getResourceAsStream(resource(name))) {
            if (in == null) {
                throw new IllegalArgumentException("No saved Maven output named " + name);
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    static Path path(String name) {
        try {
            return Path.of(MavenOutput.class.getResource(resource(name)).toURI());
        } catch (URISyntaxException e) {
            throw new IllegalStateException(e);
        }
    }

    private static String resource(String name) {
        return "/maven-output/" + name + ".txt";
    }
}
