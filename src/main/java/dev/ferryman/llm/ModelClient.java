package dev.ferryman.llm;

/** Sends one prompt to the model. Implementations must report the real cost of every call. */
@FunctionalInterface
public interface ModelClient {

    /** @throws ModelException when the call fails (no credentials, API error, network) */
    ModelReply send(ModelRequest request);
}
