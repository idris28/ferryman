package dev.ferryman.report;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.json.JsonMapper;
import dev.ferryman.fix.PromptTemplate;
import dev.ferryman.fix.SecretMasker;
import dev.ferryman.llm.AnthropicModelClient;
import dev.ferryman.llm.ModelClient;
import dev.ferryman.llm.ModelReply;
import dev.ferryman.llm.ModelRequest;
import dev.ferryman.llm.Pricing;
import dev.ferryman.runstore.Attempt;
import dev.ferryman.runstore.RunStore;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Asks the model for the short summary on top of the report, with {@code prompts/report.md} and the report facts
 * as JSON (secrets masked). The call is made only if its worst case fits what is left of {@code --max-cost}, and is
 * written to the run store as step {@code report}. Any problem gives {@link Summary#unavailable}: the report never
 * depends on the model.
 */
public final class SummaryWriter {

    static final long MAX_TOKENS = 2_000;

    static final String NOT_ALLOWED = "the reply listed decisions or headings, which only the report itself may do";

    /** Checklist items ({@code - [ ]}) or headings: the report's own sections cover these. */
    private static final Pattern FORBIDDEN = Pattern.compile("(?m)^\\s*(?:[-*+]\\s+\\[[ xX]\\]|#{1,6}\\s)");

    private static final ObjectMapper JSON = JsonMapper.builder().enable(SerializationFeature.INDENT_OUTPUT).build();

    private final ModelClient model;
    private final PromptTemplate template = PromptTemplate.load("report");
    private final SecretMasker masker = new SecretMasker();

    public SummaryWriter(ModelClient model) {
        this.model = Objects.requireNonNull(model, "model");
    }

    /** The prompt for these facts, secrets masked. */
    public ModelRequest request(ReportFacts facts) {
        String json;
        try {
            json = JSON.writeValueAsString(facts);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Report facts are not serialisable", e);
        }
        String prompt = template.render(Map.of("run_summary", json));
        return new ModelRequest(masker.maskText(prompt).text(), ModelRequest.Effort.LOW, MAX_TOKENS);
    }

    /**
     * @param budgetLeft what {@code --max-cost} still allows after the fix loop
     * @param store      the run's store: the call is recorded there
     */
    public Summary write(ReportFacts facts, BigDecimal budgetLeft, RunStore store) {
        ModelRequest request;
        try {
            request = request(facts);
        } catch (RuntimeException e) {
            return Summary.unavailable("the prompt could not be built: " + e.getMessage());
        }
        BigDecimal worstCase = Pricing.maxCost(
                AnthropicModelClient.MODEL, Pricing.estimateTokens(request.prompt()), request.maxTokens());
        if (worstCase.compareTo(budgetLeft) > 0) {
            return Summary.unavailable("the call could cost up to " + MarkdownReport.money(worstCase) + " and only "
                    + MarkdownReport.money(budgetLeft.max(BigDecimal.ZERO)) + " of --max-cost is left");
        }

        ModelReply reply;
        try {
            reply = model.send(request);
        } catch (RuntimeException e) {
            return Summary.unavailable("the model call failed: " + e.getMessage());
        }
        boolean complete = reply.complete() && !reply.text().isBlank();
        boolean breaksRules = complete && breaksRules(Summary.written(reply.text()).text());
        boolean usable = complete && !breaksRules;
        try {
            store.record(new Attempt(store.runId(), nextCall(store), Attempt.REPORT, "", "", List.of(), "", "",
                    usable ? Attempt.Outcome.WRITTEN : Attempt.Outcome.NO_PATCH,
                    usable ? "" : breaksRules ? NOT_ALLOWED : "reply ended with " + reply.stopReason(), reply.model(),
                    reply.usage().input() + reply.usage().cacheWrite() + reply.usage().cacheRead(),
                    reply.usage().output(), reply.costUsd(), store.now()));
        } catch (RuntimeException e) {
            // The run store is only bookkeeping here; the summary is still good.
        }
        if (breaksRules) {
            return Summary.unavailable(NOT_ALLOWED);
        }
        if (!usable) {
            return Summary.unavailable(reply.text().isBlank() && reply.complete()
                    ? "the model replied with nothing"
                    : "the reply ended with " + reply.stopReason());
        }
        return Summary.written(reply.text());
    }

    /** The summary may not list decisions or add headings: "Decisions for you" is the only decisions list. */
    static boolean breaksRules(String summary) {
        return FORBIDDEN.matcher(summary).find();
    }

    /** Model calls are numbered in run order; the formatter step reuses the last call's number. */
    private static int nextCall(RunStore store) {
        return (int) store.attempts().stream().filter(attempt -> !attempt.step().equals(Attempt.FORMAT)).count() + 1;
    }
}
