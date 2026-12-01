package dev.ferryman.process;

/** A host process could not be started, or waiting for it was interrupted. */
public final class ProcessException extends RuntimeException {

    public ProcessException(String message, Throwable cause) {
        super(message, cause);
    }
}
