package dev.ferryman.bench;

import static org.assertj.core.api.Assertions.assertThat;

import dev.ferryman.bench.BenchResult.Mode;
import dev.ferryman.bench.BenchResult.Outcome;
import dev.ferryman.bench.BenchSummary.Totals;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class BenchSummaryTest {

    @TempDir
    Path tempDir;

    static List<BenchResult> results() {
        BenchApp red = new BenchApp("red-app", "https://github.com/e/red", "0123456789abcdef0123456789abcdef01234567",
                "", BenchApp.Size.LARGE, List.of(), null, false, "");
        return List.of(
                BenchResult.of(BenchResultTest.SECURITY7, Mode.FULL, BenchResultTest.upgrade("security7"),
                        BenchResultTest.attempts("security7"), Duration.ofSeconds(100), null),
                BenchResult.of(BenchResultTest.TEST_WEAKENING, Mode.FULL, BenchResultTest.upgrade("test-weakening"),
                        BenchResultTest.attempts("test-weakening"), Duration.ofSeconds(50), null),
                BenchResult.of(BenchResultTest.SECURITY7, Mode.RECIPE_ONLY, BenchResultTest.upgrade("security7"),
                        List.of(), Duration.ofSeconds(30), null),
                BenchResult.failed(red, Mode.FULL, Outcome.BASELINE_RED, 4, "tests fail", Duration.ofSeconds(20)));
    }

    @Test
    void keepsTheOrderOfModesAndGroupsWhenWrittenAndReadBack(@TempDir Path dir) {
        BenchSummary summary = BenchSummary.of("2026-12-07", results());

        BenchSummary back = BenchSummary.read(summary.write(dir).getParent());

        assertThat(summary.totals().keySet()).containsExactly("full", "recipe-only");
        assertThat(summary.totals().get("full").keySet()).containsExactly("all", "heldout", "tuning");
        assertThat(back.totals().keySet()).containsExactly("full", "recipe-only");
        assertThat(back.totals().get("full").keySet()).containsExactly("all", "heldout", "tuning");
    }

    @Test
    void totalsPerModeKeepTuningAndHeldoutApart() {
        BenchSummary summary = BenchSummary.of("2026-12-02", results());

        assertThat(summary.totals()).containsOnlyKeys("recipe-only", "full");
        Totals tuning = summary.totals().get("full").get("tuning");
        assertThat(tuning.apps()).isEqualTo(2);
        assertThat(tuning.outcomes()).containsEntry(Outcome.GREEN, 1).containsEntry(Outcome.BASELINE_RED, 1)
                .containsEntry(Outcome.PARTIAL, 0);
        assertThat(tuning.upgraded()).isEqualTo(1);
        assertThat(tuning.greenRate()).isEqualTo(1.0);
        assertThat(tuning.compileRate()).isEqualTo(1.0);
        assertThat(tuning.keptByClass()).isEqualTo(Map.of("SPRING_SECURITY_7", 3));
        assertThat(summary.totals().get("full").get("all").classifiedByClass())
                .isEqualTo(Map.of("SPRING_SECURITY_7", 3, "JACKSON_3", 1, "UNKNOWN", 1));
        assertThat(tuning.costUsd()).isEqualByComparingTo("0.127864");
        assertThat(tuning.wallClockSeconds()).isEqualTo(120);

        Totals heldout = summary.totals().get("full").get("heldout");
        assertThat(heldout.apps()).isEqualTo(1);
        assertThat(heldout.greenRate()).isEqualTo(0.0);
        assertThat(heldout.outcomes()).containsEntry(Outcome.PARTIAL, 1);

        Totals all = summary.totals().get("full").get("all");
        assertThat(all.apps()).isEqualTo(3);
        assertThat(all.greenRate()).isEqualTo(0.5);
        assertThat(all.modelCalls()).isEqualTo(10);
    }

    @Test
    void ratesAreEmptyWhenNothingWasUpgraded() {
        BenchSummary summary = BenchSummary.of("d", results());

        assertThat(summary.totals().get("recipe-only").get("heldout").apps()).isZero();
        assertThat(summary.totals().get("recipe-only").get("heldout").greenRate()).isNull();
    }

    @Test
    void sortsResultsByAppThenModeAndRoundTrips() {
        BenchSummary summary = BenchSummary.of("2026-12-02", results());

        assertThat(summary.results()).extracting(BenchResult::app, BenchResult::mode).containsExactly(
                org.assertj.core.groups.Tuple.tuple("red-app", Mode.FULL),
                org.assertj.core.groups.Tuple.tuple("security7", Mode.RECIPE_ONLY),
                org.assertj.core.groups.Tuple.tuple("security7", Mode.FULL),
                org.assertj.core.groups.Tuple.tuple("test-weakening", Mode.FULL));
        summary.write(tempDir);
        assertThat(BenchSummary.read(tempDir)).isEqualTo(summary);
    }
}
