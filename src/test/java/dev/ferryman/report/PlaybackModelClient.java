package dev.ferryman.report;

import dev.ferryman.llm.ModelClient;
import dev.ferryman.llm.ModelReply;
import dev.ferryman.llm.ModelRequest;
import dev.ferryman.llm.TokenUsage;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Plays back the replies a live run recorded ({@code model-replies/<run>/NN-reply.txt}, written by
 * RecordingModelClient), in order, with their real model, usage and cost. The prompts are ignored.
 */
public final class PlaybackModelClient implements ModelClient {

    private static final Pattern USAGE = Pattern.compile(
            "TokenUsage\\[input=(\\d+), cacheWrite=(\\d+), cacheRead=(\\d+), output=(\\d+)]");

    private final String run;
    private final List<ModelRequest> requests = new ArrayList<>();

    public PlaybackModelClient(String run) {
        this.run = run;
    }

    @Override
    public ModelReply send(ModelRequest request) {
        requests.add(request);
        return reply(run, requests.size());
    }

    public int calls() {
        return requests.size();
    }

    /** The recorded reply {@code number} (1-based) of a run. */
    static ModelReply reply(String run, int number) {
        return recorded(String.format("/model-replies/%s/%02d-reply.txt", run, number));
    }

    /** The recorded report summary of a run. */
    public static ModelReply summary(String run) {
        return recorded("/model-replies/" + run + "/report-reply.txt");
    }

    private static ModelReply recorded(String name) {
        String recorded;
        try (InputStream in = PlaybackModelClient.class.getResourceAsStream(name)) {
            if (in == null) {
                throw new IllegalStateException("The run asked for more replies than were recorded: " + name);
            }
            recorded = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        int separator = recorded.indexOf("\n---\n");
        String header = recorded.substring(0, separator);
        String text = recorded.substring(separator + "\n---\n".length());
        Matcher usage = USAGE.matcher(header);
        if (!usage.find()) {
            throw new IllegalStateException("No usage line in " + name);
        }
        return new ModelReply(text, field(header, "model"), field(header, "stop"),
                new TokenUsage(Long.parseLong(usage.group(1)), Long.parseLong(usage.group(2)),
                        Long.parseLong(usage.group(3)), Long.parseLong(usage.group(4))),
                new BigDecimal(field(header, "cost")));
    }

    private static String field(String header, String name) {
        return header.lines()
                .filter(line -> line.startsWith(name + ": "))
                .map(line -> line.substring(name.length() + 2).strip())
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("No " + name + " line"));
    }
}
