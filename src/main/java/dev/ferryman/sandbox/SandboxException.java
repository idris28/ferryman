package dev.ferryman.sandbox;

/**
 * The sandbox itself failed (Docker missing, daemon down, image build failed), as opposed to the
 * project's build failing inside a working sandbox.
 */
public final class SandboxException extends RuntimeException {

    public SandboxException(String message) {
        super(message);
    }

    public SandboxException(String message, Throwable cause) {
        super(message, cause);
    }
}
