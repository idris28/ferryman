package dev.ferryman.report;

import dev.ferryman.runstore.RunStore;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;
import java.util.function.Function;

/**
 * Writes the migration report of a finished run into its run folder ({@code ~/.ferryman/runs/<run-id>/}), never
 * into the upgraded project: {@code report.md}, {@code report.html} and {@code pr-body.md}. Reads {@code run.json}
 * and {@code attempts.jsonl}; only the summary comes from the model, and the report is written without it if that
 * call fails or doesn't fit the budget.
 */
public final class ReportGenerator {

    public static final String MARKDOWN = "report.md";
    public static final String HTML = "report.html";
    public static final String PR_BODY = "pr-body.md";

    /** The three files written. */
    public record Report(Path markdown, Path html, Path prBody, Summary summary) {}

    private final SummaryWriter summaries;

    public ReportGenerator(SummaryWriter summaries) {
        this.summaries = Objects.requireNonNull(summaries, "summaries");
    }

    /**
     * @param budgetLeft what {@code --max-cost} still allows for the summary call
     * @throws UncheckedIOException when the run folder can't be read or the report can't be written
     */
    public Report generate(Path runDir, BigDecimal budgetLeft) {
        RunStore store = RunStore.open(runDir);
        return generate(runDir, store, facts -> summaries.write(facts, budgetLeft, store));
    }

    /** The report of a run that may not call the model (recipe-only): no summary, for the given reason. */
    public Report generateWithoutModel(Path runDir, String reason) {
        return generate(runDir, RunStore.open(runDir), facts -> Summary.unavailable(reason));
    }

    private Report generate(Path runDir, RunStore store, Function<ReportFacts, Summary> summarise) {
        RunFacts run = RunFacts.read(runDir);
        Summary summary = summarise.apply(ReportFacts.from(run, store.attempts()));
        // Read the attempts again so the summary call itself is in the model calls and cost.
        ReportFacts facts = ReportFacts.from(run, store.attempts());

        String markdown = MarkdownReport.render(facts, summary);
        return new Report(
                write(runDir.resolve(MARKDOWN), markdown),
                write(runDir.resolve(HTML), HtmlReport.render(markdown)),
                write(runDir.resolve(PR_BODY), PrBody.render(facts, summary)),
                summary);
    }

    private static Path write(Path file, String content) {
        try {
            return Files.writeString(file, content, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException("Could not write " + file, e);
        }
    }
}
