package dev.ferryman.fix;

import dev.ferryman.llm.ModelClient;
import dev.ferryman.llm.ModelReply;
import dev.ferryman.llm.ModelRequest;
import dev.ferryman.llm.TokenUsage;
import java.math.BigDecimal;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/** Answers model calls from a script, in order, and remembers the requests. */
final class FakeModelClient implements ModelClient {

    static final BigDecimal COST = new BigDecimal("0.05");

    private final Deque<String> replies = new ArrayDeque<>();
    final List<ModelRequest> requests = new ArrayList<>();

    FakeModelClient reply(String text) {
        replies.add(text);
        return this;
    }

    FakeModelClient reply(String text, int times) {
        for (int i = 0; i < times; i++) {
            replies.add(text);
        }
        return this;
    }

    @Override
    public ModelReply send(ModelRequest request) {
        requests.add(request);
        if (replies.isEmpty()) {
            throw new AssertionError("Unexpected model call:\n" + request.prompt().lines().limit(5).toList());
        }
        return new ModelReply(replies.poll(), "claude-opus-5-5", "end_turn", new TokenUsage(1000, 0, 0, 200), COST);
    }

    int unused() {
        return replies.size();
    }
}
