package dev.ferryman.llm;

/** A model call failed: no credentials, an API error, or the network. */
public final class ModelException extends RuntimeException {

    public ModelException(String message, Throwable cause) {
        super(message, cause);
    }
}
