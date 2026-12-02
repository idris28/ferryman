package dev.ferryman.report;

import static org.assertj.core.api.Assertions.assertThat;

import dev.ferryman.fix.SecretMasker;
import dev.ferryman.llm.ModelException;
import dev.ferryman.llm.ModelReply;
import dev.ferryman.llm.ModelRequest;
import dev.ferryman.llm.TokenUsage;
import dev.ferryman.runstore.Attempt;
import dev.ferryman.runstore.RunStore;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class SummaryWriterTest {

    private static final BigDecimal BUDGET = new BigDecimal("3.00");

    @TempDir
    Path tempDir;

    private RunStore store;
    private final List<ModelRequest> sent = new ArrayList<>();

    @BeforeEach
    void createStore() {
        store = RunStore.create(tempDir);
    }

    private SummaryWriter replying(String text, String stopReason) {
        return new SummaryWriter(request -> {
            sent.add(request);
            return new ModelReply(text, "claude-opus-5-5", stopReason, new TokenUsage(3000, 0, 0, 200),
                    new BigDecimal("0.016"));
        });
    }

    @Test
    void sendsTheFactsAsJsonWithLowEffort() {
        ModelRequest request = replying("x", "end_turn").request(RecordedRuns.facts("security7"));

        assertThat(request.effort()).isEqualTo(ModelRequest.Effort.LOW);
        assertThat(request.maxTokens()).isEqualTo(SummaryWriter.MAX_TOKENS);
        assertThat(request.prompt())
                .startsWith("Write the summary at the top of a migration report")
                .contains("Never write a list of decisions or a checklist")
                .contains("\"outcome\" : \"GREEN\"")
                .contains("\"concern\" : \"SECURITY\"")
                .contains("Security 7 removed AntPathRequestMatcher.")
                .doesNotContain("{{")
                .doesNotContain("<!--");
    }

    @Test
    void writesTheSummaryAndRecordsTheCall() {
        Summary summary = replying("GREEN: Spring Boot 3.5.6 to 4.2.0.\n", "end_turn")
                .write(RecordedRuns.facts("security7"), BUDGET, store);

        assertThat(summary.textIfWritten()).contains("GREEN: Spring Boot 3.5.6 to 4.2.0.");
        assertThat(store.attempts()).singleElement().satisfies(attempt -> {
            assertThat(attempt.step()).isEqualTo(Attempt.REPORT);
            assertThat(attempt.number()).isEqualTo(1);
            assertThat(attempt.outcome()).isEqualTo(Attempt.Outcome.WRITTEN);
            assertThat(attempt.costUsd()).isEqualByComparingTo("0.016");
            assertThat(attempt.inputTokens()).isEqualTo(3000);
        });
    }

    @Test
    void masksSecretsInTheFacts() {
        RunFacts run = new RunFacts("r", "", "b", null, null, null, null, List.of(), List.of(), List.of(), "PARTIAL", "",
                List.of("TEST DbTest.java: Connection to jdbc:postgresql://app:hunter2secret@db/x refused"), List.of(), 1);

        String prompt = replying("x", "end_turn").request(ReportFacts.from(run, List.of())).prompt();

        assertThat(prompt).doesNotContain("hunter2secret").contains(SecretMasker.PLACEHOLDER);
    }

    @Test
    void aReplyWithADecisionsChecklistOrHeadingsIsNotUsed() {
        Summary checklist = replying("PARTIAL: one test fails.\n\n- [ ] Retire the guard test.", "end_turn")
                .write(RecordedRuns.facts("test-weakening"), BUDGET, store);
        Summary heading = replying("GREEN.\n\n### What changed\n- recipe", "end_turn")
                .write(RecordedRuns.facts("jackson3"), BUDGET, store);

        assertThat(checklist.unavailable()).isEqualTo(SummaryWriter.NOT_ALLOWED);
        assertThat(heading.unavailable()).isEqualTo(SummaryWriter.NOT_ALLOWED);
        assertThat(store.attempts()).extracting(Attempt::detail).containsOnly(SummaryWriter.NOT_ALLOWED);
    }

    @Test
    void allowsSecondLookBulletsAndALeadingSummaryHeading() {
        assertThat(SummaryWriter.breaksRules("GREEN.\n\nWorth a second look:\n- `SecurityConfig.java` matchers.")).isFalse();
        assertThat(SummaryWriter.breaksRules("Text\n  * [x] done")).isTrue();
        Summary summary = replying("## Summary\n\nGREEN: done.", "end_turn")
                .write(RecordedRuns.facts("jackson3"), BUDGET, store);
        assertThat(summary.text()).isEqualTo("GREEN: done.");
    }

    @Test
    void skipsTheCallWhenTheBudgetLeftIsTooSmall() {
        Summary summary = replying("x", "end_turn")
                .write(RecordedRuns.facts("security7"), new BigDecimal("0.01"), store);

        assertThat(summary.unavailable()).startsWith("the call could cost up to US$").endsWith("of --max-cost is left");
        assertThat(sent).isEmpty();
        assertThat(store.attempts()).isEmpty();
    }

    @Test
    void aFailedCallGivesNoSummary() {
        SummaryWriter writer = new SummaryWriter(request -> {
            throw new ModelException("API returned 529 overloaded", null);
        });

        Summary summary = writer.write(RecordedRuns.facts("jackson3"), BUDGET, store);

        assertThat(summary.unavailable()).isEqualTo("the model call failed: API returned 529 overloaded");
        assertThat(store.attempts()).isEmpty();
    }

    @Test
    void aCutOffOrEmptyReplyGivesNoSummaryButIsStillPaidFor() {
        Summary cutOff = replying("GREEN: half a", "max_tokens").write(RecordedRuns.facts("jackson3"), BUDGET, store);
        Summary empty = replying("  ", "end_turn").write(RecordedRuns.facts("jackson3"), BUDGET, store);

        assertThat(cutOff.unavailable()).isEqualTo("the reply ended with max_tokens");
        assertThat(empty.unavailable()).isEqualTo("the model replied with nothing");
        assertThat(store.attempts()).extracting(Attempt::outcome, Attempt::number).containsExactly(
                org.assertj.core.groups.Tuple.tuple(Attempt.Outcome.NO_PATCH, 1),
                org.assertj.core.groups.Tuple.tuple(Attempt.Outcome.NO_PATCH, 2));
    }
}
