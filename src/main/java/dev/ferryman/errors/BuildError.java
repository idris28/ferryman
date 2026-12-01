package dev.ferryman.errors;

import java.util.Objects;

/**
 * One problem found in Maven output.
 *
 * <p>Fields that do not apply to a kind are {@code null}.
 *
 * @param kind       what failed
 * @param file       path relative to the project root for compile and pom errors; for test errors the
 *                   package-relative source file of the first app stack frame, e.g. {@code demo/FooTest.java}
 * @param line       1-based line in {@code file}
 * @param column     1-based column in {@code file} (compile and pom errors only)
 * @param symbol     compile: the missing symbol or package; test: {@code com.example.FooTest#method};
 *                   dependency: {@code groupId:artifactId}; other: the failing goal, if any
 * @param message    the error message, without Maven's {@code [ERROR]} prefix
 * @param rawExcerpt every output line that belongs to this error, joined with newlines
 */
public record BuildError(
        Kind kind, String file, Integer line, Integer column, String symbol, String message, String rawExcerpt) {

    public enum Kind {
        COMPILE,
        TEST,
        DEPENDENCY,
        OTHER
    }

    public BuildError {
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(message, "message");
        Objects.requireNonNull(rawExcerpt, "rawExcerpt");
    }
}
