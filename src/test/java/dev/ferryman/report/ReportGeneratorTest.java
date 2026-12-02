package dev.ferryman.report;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.ferryman.llm.ModelException;
import dev.ferryman.llm.ModelReply;
import dev.ferryman.llm.TokenUsage;
import dev.ferryman.runstore.Attempt;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ReportGeneratorTest {

    @TempDir
    Path tempDir;

    /** A copy of a recorded run folder, so the summary call can be appended to its attempts. */
    private Path runDir(String name) throws IOException {
        Path dir = Files.createDirectories(tempDir.resolve(RecordedRuns.run(name).runId()));
        for (String file : new String[] {RunFacts.FILE, "attempts.jsonl"}) {
            Files.copy(RecordedRuns.dir(name).resolve(file), dir.resolve(file));
        }
        return dir;
    }

    private static SummaryWriter replying(String text) {
        return new SummaryWriter(request -> new ModelReply(text, "claude-opus-5-5", "end_turn",
                new TokenUsage(3000, 0, 0, 200), new BigDecimal("0.016")));
    }

    @Test
    void writesTheThreeFilesIntoTheRunFolderAndCountsTheSummaryCall() throws IOException {
        Path dir = runDir("security7");

        ReportGenerator.Report report = new ReportGenerator(replying("GREEN: done.")).generate(dir, new BigDecimal("2.87"));

        assertThat(report.markdown()).isEqualTo(dir.resolve("report.md"));
        assertThat(report.html()).isEqualTo(dir.resolve("report.html"));
        assertThat(report.prBody()).isEqualTo(dir.resolve("pr-body.md"));
        assertThat(Files.readString(report.markdown()))
                .contains("## Summary\n\nGREEN: done.\n")
                .contains("| report | 1 | US$0.02 |")
                .contains("| **Total** | **7** | **US$0.14** |");
        assertThat(Files.readString(report.html())).contains("<p>GREEN: done.</p>");
        assertThat(Files.readString(report.prBody())).contains("GREEN: done.").contains("7 model call(s), US$0.14");
        assertThat(Files.readAllLines(dir.resolve("attempts.jsonl"))).hasSize(7).last().asString()
                .contains("\"step\":\"" + Attempt.REPORT + "\"").contains("\"number\":7");
    }

    @Test
    void writesTheReportWithoutSummaryWhenTheModelFails() throws IOException {
        Path dir = runDir("test-weakening");
        SummaryWriter failing = new SummaryWriter(request -> {
            throw new ModelException("no ANTHROPIC_API_KEY", null);
        });

        ReportGenerator.Report report = new ReportGenerator(failing).generate(dir, new BigDecimal("2.91"));

        assertThat(report.summary().unavailable()).isEqualTo("the model call failed: no ANTHROPIC_API_KEY");
        assertThat(Files.readString(report.markdown()))
                .contains("_Summary not available: the model call failed: no ANTHROPIC_API_KEY_")
                .contains("**Outcome: PARTIAL**");
        assertThat(report.prBody()).exists();
    }

    @Test
    void aRecipeOnlyReportHasNoSummaryAndMakesNoCall() throws IOException {
        Path dir = runDir("jackson3");
        SummaryWriter never = new SummaryWriter(request -> {
            throw new AssertionError("no model call expected");
        });

        ReportGenerator.Report report = new ReportGenerator(never).generateWithoutModel(dir, "recipe-only run");

        assertThat(Files.readString(report.markdown())).contains("_Summary not available: recipe-only run_");
        assertThat(Files.readAllLines(dir.resolve("attempts.jsonl"))).hasSize(2);
    }

    @Test
    void failsClearlyWithoutRunFacts() {
        assertThatThrownBy(() -> new ReportGenerator(replying("x")).generate(tempDir, BigDecimal.ONE))
                .isInstanceOf(UncheckedIOException.class)
                .hasMessageContaining("run.json");
    }
}
