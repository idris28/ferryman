package dev.ferryman.report;

import static org.assertj.core.api.Assertions.assertThat;

import dev.ferryman.llm.AnthropicModelClient;
import dev.ferryman.llm.ModelReply;
import dev.ferryman.runstore.RunStore;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * The report summary of each recorded run, from the real model with {@code prompts/report.md}: one call per run,
 * about US$0.02 each. Prompt and reply are saved to {@code target/live-recordings/report/<run>-*} to use as
 * {@code model-replies/<run>/report-reply.txt}.
 *
 * <p>Needs Anthropic credentials; costs money. Run with
 * {@code mvn test -Dgroups=live -DexcludedTestGroups=none -Dtest=ReportSummaryLiveTest}.
 */
@Tag("live")
class ReportSummaryLiveTest {

    private static final BigDecimal MAX_COST = new BigDecimal("3.00");
    private static final Path RECORDINGS = Path.of("target/live-recordings/report");

    @TempDir
    Path tempDir;

    @ParameterizedTest
    @ValueSource(strings = {"jackson3", "security7", "test-weakening"})
    void summarisesTheRecordedRun(String run) throws IOException {
        Path dir = Files.createDirectories(tempDir.resolve(run));
        Files.copy(RecordedRuns.dir(run).resolve("attempts.jsonl"), dir.resolve("attempts.jsonl"));
        ReportFacts facts = RecordedRuns.facts(run);
        Files.createDirectories(RECORDINGS);

        AnthropicModelClient model = new AnthropicModelClient();
        SummaryWriter writer = new SummaryWriter(request -> {
            ModelReply reply = model.send(request);
            try {
                Files.writeString(RECORDINGS.resolve(run + "-prompt.md"), request.prompt());
                Files.writeString(RECORDINGS.resolve(run + "-reply.txt"),
                        "model: " + reply.model() + "\nstop: " + reply.stopReason() + "\nusage: " + reply.usage()
                                + "\ncost: " + reply.costUsd() + "\n---\n" + reply.text());
            } catch (IOException e) {
                throw new java.io.UncheckedIOException(e);
            }
            return reply;
        });

        Summary summary = writer.write(facts, MAX_COST.subtract(facts.model().costUsd()), RunStore.open(dir));
        System.out.println("=== " + run + "\n" + summary);

        assertThat(summary.unavailable()).isNull();
        assertThat(summary.text()).contains(facts.outcome());
        assertThat(summary.text().split("\\s+").length).as("at most about 250 words").isLessThan(300);
    }
}
