package dev.ferryman.baseline;

import static dev.ferryman.baseline.MavenOutput.COMPILE_ERROR;
import static dev.ferryman.baseline.MavenOutput.MULTI_MODULE;
import static dev.ferryman.baseline.MavenOutput.RED_TESTS;
import static dev.ferryman.baseline.MavenOutput.SPRING_BOOT_GREEN;
import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class SurefireSummaryParserTest {

    private final SurefireSummaryParser parser = new SurefireSummaryParser();

    @Test
    void readsTheSummaryOfAGreenSpringBootBuild() {
        // Per-class lines (1 + 2 tests) must not be added to the summary (3 tests).
        assertThat(parser.parse(MavenOutput.load(SPRING_BOOT_GREEN)))
                .contains(new TestSummary(3, 0, 0, 0));
    }

    @Test
    void readsFailuresErrorsAndSkippedFromARedBuild() {
        assertThat(parser.parse(MavenOutput.load(RED_TESTS)))
                .contains(new TestSummary(4, 1, 1, 1));
    }

    @Test
    void addsUpTheSummariesOfAllModules() {
        // core: 3 run; app: 2 run, 1 skipped (that summary line is logged as [WARNING]).
        assertThat(parser.parse(MavenOutput.load(MULTI_MODULE)))
                .contains(new TestSummary(5, 0, 0, 1));
    }

    @Test
    void returnsEmptyWhenTheBuildStoppedBeforeTests() {
        assertThat(parser.parse(MavenOutput.load(COMPILE_ERROR))).isEmpty();
    }

    @Test
    void returnsEmptyForNoOutput() {
        assertThat(parser.parse("")).isEmpty();
    }

    @Test
    void ignoresPerClassLines() {
        String perClassOnly =
                "[ERROR] Tests run: 4, Failures: 1, Errors: 1, Skipped: 1, Time elapsed: 0.028 s <<< FAILURE! -- in demo.CalculatorTest";

        assertThat(parser.parse(perClassOnly)).isEmpty();
    }

    @Test
    void acceptsFlakesAndColourCodes() {
        // Lines as printed with rerunFailingTestsCount, and without -B (coloured).
        String output = """
                [WARNING] Tests run: 7, Failures: 0, Errors: 0, Skipped: 0, Flakes: 1
                \u001B[1;34mINFO\u001B[m] Ignored
                \u001B[1;31m[ERROR] \u001B[m\u001B[1;31mTests run: 2, Failures: 1, Errors: 0, Skipped: 0\u001B[m
                """;

        assertThat(parser.parse(output)).contains(new TestSummary(9, 1, 0, 0));
    }
}
