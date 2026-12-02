package dev.ferryman.errors;

/**
 * What makes two build errors "the same error" across builds: kind, file, symbol and message, but not the
 * line or column, since a patch elsewhere in the file shifts those.
 */
public final class ErrorIdentity {

    private ErrorIdentity() {}

    public static String of(BuildError error) {
        return error.kind() + "|" + orEmpty(error.file()) + "|" + orEmpty(error.symbol()) + "|" + error.message();
    }

    private static String orEmpty(String value) {
        return value == null ? "" : value;
    }
}
