package dev.ferryman.fix;

import dev.ferryman.llm.ModelClient;
import dev.ferryman.llm.ModelReply;
import dev.ferryman.llm.ModelRequest;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicInteger;

/** Passes calls on and saves each prompt and reply as NN-prompt.md / NN-reply.txt, for use as test data. */
final class RecordingModelClient implements ModelClient {

    private final ModelClient client;
    private final Path dir;
    private final AtomicInteger counter = new AtomicInteger();

    RecordingModelClient(ModelClient client, Path dir) {
        this.client = client;
        this.dir = dir;
    }

    @Override
    public ModelReply send(ModelRequest request) {
        ModelReply reply = client.send(request);
        int n = counter.incrementAndGet();
        try {
            Files.createDirectories(dir);
            Files.writeString(dir.resolve(String.format("%02d-prompt.md", n)), request.prompt());
            Files.writeString(dir.resolve(String.format("%02d-reply.txt", n)),
                    "model: " + reply.model() + "\nstop: " + reply.stopReason() + "\nusage: " + reply.usage()
                            + "\ncost: " + reply.costUsd() + "\n---\n" + reply.text());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return reply;
    }
}
