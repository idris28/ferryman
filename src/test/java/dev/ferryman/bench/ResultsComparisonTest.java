package dev.ferryman.bench;

import static org.assertj.core.api.Assertions.assertThat;

import dev.ferryman.bench.BenchResult.Mode;
import dev.ferryman.bench.BenchResult.Outcome;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/**
 * The "earlier → now" section of RESULTS.md: the real 2026-12-03 results compared with a small hand-made later run,
 * against {@code src/test/resources/bench/RESULTS-compare.md}. Regenerate with {@code -Dferryman.updateGolden=true}.
 */
class ResultsComparisonTest {

    private static final Path GOLDEN = Path.of("src/test/resources/bench/RESULTS-compare.md");
    private static final Path EARLIER = Path.of("bench/results/2026-12-03");

    private static BenchResult full(String app, boolean heldout, Outcome outcome, Boolean compiles,
            Map<String, Integer> kept, String cost, long seconds) {
        return new BenchResult(app, Mode.FULL, heldout, outcome, compiles, 10, 10, 0, 0, kept, 3, 1000, 100,
                new BigDecimal(cost), seconds, null, "", List.of(), kept, List.of(), List.of(), "0.2.0");
    }

    private static BenchResult recipe(String app, boolean heldout) {
        return new BenchResult(app, Mode.RECIPE_ONLY, heldout, Outcome.RED, false, 10, null, null, 0, Map.of(), 0, 0,
                0, BigDecimal.ZERO, 60, null, "", List.of(), Map.of(), List.of(), List.of(), "0.2.0");
    }

    static BenchSummary later() {
        return BenchSummary.of("2026-12-08", List.of(
                full("ebsconet", false, Outcome.GREEN, true, Map.of("BUILD_CONFIG", 2), "0.40", 200),
                recipe("ebsconet", false),
                full("messaging-lib", false, Outcome.BLOCKED, false, Map.of(), "0.10", 90),
                recipe("messaging-lib", false),
                full("spring-jwt", false, Outcome.GREEN, true, Map.of("MODULE_RELOCATION", 1), "0.05", 120),
                recipe("spring-jwt", false),
                full("eventr", true, Outcome.PARTIAL, true, Map.of("JACKSON_3", 1), "0.90", 300),
                recipe("eventr", true)));
    }

    @Test
    void comparesTheTuningAppsThatRanInBoth() throws IOException {
        String markdown = ResultsMarkdown.render(later(), List.of(), "", Optional.of(BenchSummary.read(EARLIER)));
        String section = markdown.substring(markdown.indexOf("## 2026-12-03"), markdown.indexOf("## Per app"));

        if (Boolean.getBoolean("ferryman.updateGolden")) {
            Files.writeString(GOLDEN, section, StandardCharsets.UTF_8);
        }
        assertThat(section).isEqualTo(Files.readString(GOLDEN, StandardCharsets.UTF_8));
        assertThat(section).startsWith("## 2026-12-03 → Ferryman 0.2.0 on the same apps")
                .contains("ebsconet was heldout in 2026-12-03 and is a tuning app now, so it counts as tuning")
                .doesNotContain("eventr");
    }

    @Test
    void saysSoWhenNoAppRanInBoth() {
        BenchSummary unrelated = BenchSummary.of("2026-12-08", List.of(
                full("new-app", false, Outcome.GREEN, true, Map.of(), "0.10", 60)));

        assertThat(ResultsMarkdown.render(unrelated, List.of(), "", Optional.of(later())))
                .contains("No tuning app ran in recipe + Ferryman mode in both runs.");
    }
}
