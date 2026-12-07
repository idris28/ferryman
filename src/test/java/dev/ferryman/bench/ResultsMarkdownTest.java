package dev.ferryman.bench;

import static org.assertj.core.api.Assertions.assertThat;

import dev.ferryman.bench.BenchResult.Mode;
import dev.ferryman.bench.BenchResult.Outcome;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * RESULTS.md for a summary built from the recorded runs (security7, test-weakening and a red baseline), compared
 * with {@code src/test/resources/bench/RESULTS.md}. Regenerate with {@code -Dferryman.updateGolden=true}.
 */
class ResultsMarkdownTest {

    private static final Path GOLDEN = Path.of("src/test/resources/bench/RESULTS.md");

    static List<BenchApp> apps() {
        return List.of(
                BenchResultTest.SECURITY7,
                BenchResultTest.TEST_WEAKENING,
                new BenchApp("red-app", "https://github.com/e/red", BenchResultTest.SECURITY7.commit(), "",
                        BenchApp.Size.LARGE, List.of("jpa"), null, false, "", List.of("DatabaseScriptsTest")));
    }

    /** A notes file like bench/notes/v0.2.md: only its bullet items go into RESULTS.md. */
    static final String NOTES = """
            # Notes for this run

            Written before the run.

            - First note, written before the run.
            - Second note, which goes on
              over two lines.

            Not a bullet, left out.
            """;

    @Test
    void matchesTheGoldenFile() throws IOException {
        List<BenchResult> results = new ArrayList<>(BenchSummaryTest.results());
        results.add(BenchResult.of(BenchResultTest.TEST_WEAKENING, Mode.RECIPE_ONLY,
                BenchResultTest.upgrade("test-weakening"), List.of(), Duration.ofSeconds(40), null));

        String markdown = ResultsMarkdown.render(BenchSummary.of("2026-12-03", results), apps(), NOTES);

        if (Boolean.getBoolean("ferryman.updateGolden")) {
            Files.createDirectories(GOLDEN.getParent());
            Files.writeString(GOLDEN, markdown, StandardCharsets.UTF_8);
        }
        assertThat(markdown).isEqualTo(Files.readString(GOLDEN, StandardCharsets.UTF_8));
    }

    @Test
    void saysWhatWasNotRun() {
        String markdown = ResultsMarkdown.render(BenchSummary.of("d", List.of(BenchResult.of(BenchResultTest.SECURITY7,
                Mode.RECIPE_ONLY, BenchResultTest.upgrade("security7"), List.of(), Duration.ofSeconds(30), null))),
                apps());

        assertThat(markdown).contains("Tuning: 1 of 1 app(s) haven't run in both modes yet.")
                .doesNotContain("| Tuning (")
                .contains("None yet: the full mode hasn't classified any error.")
                .contains("| security7 | small | security | GREEN, 3/3 tests | not run |  |  |");
    }

    @Test
    void addsAnAllRowOnlyWhenEveryAppRanInBothModes() {
        List<BenchResult> results = new ArrayList<>();
        for (Mode mode : Mode.values()) {
            results.add(BenchResult.of(BenchResultTest.SECURITY7, mode, BenchResultTest.upgrade("security7"), List.of(),
                    Duration.ofSeconds(30), null));
            results.add(BenchResult.of(BenchResultTest.TEST_WEAKENING, mode, BenchResultTest.upgrade("test-weakening"),
                    List.of(), Duration.ofSeconds(30), null));
        }

        String markdown = ResultsMarkdown.render(BenchSummary.of("d", results), apps());

        assertThat(markdown).contains("| Tuning (1) |").contains("| Heldout (1) |")
                .contains("| All (2) | 100% (2/2) | 50% (1/2) | 100% (2/2) | 50% (1/2) |")
                .doesNotContain("haven't run in both modes");
    }

    @Test
    void theAllRowCountsTheAppsItCoversAndIsLeftOutWithoutHeldoutApps() {
        List<BenchResult> tuningOnly = new ArrayList<>();
        for (Mode mode : Mode.values()) {
            tuningOnly.add(BenchResult.of(BenchResultTest.SECURITY7, mode, BenchResultTest.upgrade("security7"),
                    List.of(), Duration.ofSeconds(30), null));
        }
        tuningOnly.add(BenchResult.failed(apps().get(2), Mode.RECIPE_ONLY, Outcome.BASELINE_RED, 4, "red",
                Duration.ZERO));
        tuningOnly.add(BenchResult.failed(apps().get(2), Mode.FULL, Outcome.BASELINE_RED, 4, "red", Duration.ZERO));

        String markdown = ResultsMarkdown.render(BenchSummary.of("d", tuningOnly), apps());

        assertThat(markdown).contains("| Tuning (1) |").doesNotContain("| All").contains("No app in this run is heldout.")
                .doesNotContain("0 apps are heldout");
    }

    @Test
    void clipsLongNotesAndFormatsTimeAndMoney() {
        assertThat(ResultsMarkdown.time(59)).isEqualTo("59s");
        assertThat(ResultsMarkdown.time(125)).isEqualTo("2m 5s");
        assertThat(ResultsMarkdown.money(new java.math.BigDecimal("0.127864"))).isEqualTo("US$0.13");
    }

    @Test
    void takesOnlyTheBulletsOfANotesFile() {
        assertThat(ResultsMarkdown.bullets(NOTES)).containsExactly(
                "- First note, written before the run.", "- Second note, which goes on", "  over two lines.");
        assertThat(ResultsMarkdown.bullets("")).isEmpty();
        assertThat(ResultsMarkdown.render(BenchSummary.of("d", BenchSummaryTest.results()), apps()))
                .doesNotContain("First note");
    }

    @Test
    void namesTheFerrymanVersionsOfTheResults() {
        String markdown = ResultsMarkdown.render(BenchSummary.of("d", BenchSummaryTest.results()), apps());

        assertThat(markdown).contains("Generated from `summary.json`. Ferryman dev.\n");
    }
}
