package dev.ferryman.report;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * The three reports of each recorded run, compared with the golden files in {@code src/test/resources/reports/}.
 * After an intended change, regenerate them with {@code -Dferryman.updateGolden=true} and read the diff.
 */
class ReportGoldenTest {

    static final Path GOLDEN = Path.of("src/test/resources/reports");
    private static final boolean UPDATE = Boolean.getBoolean("ferryman.updateGolden");

    /** The recorded summary reply for a run, if there is one. */
    static Summary summary(String run) throws IOException {
        try (InputStream in = ReportGoldenTest.class.getResourceAsStream("/model-replies/" + run + "/report-reply.txt")) {
            if (in == null) {
                return Summary.unavailable("no summary was recorded for this run");
            }
            String recorded = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            return Summary.written(recorded.substring(recorded.indexOf("\n---\n") + "\n---\n".length()));
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"jackson3", "security7", "test-weakening"})
    void reportsMatchTheGoldenFiles(String run) throws IOException {
        ReportFacts facts = RecordedRuns.facts(run);
        Summary summary = summary(run);
        String markdown = MarkdownReport.render(facts, summary);

        check(GOLDEN.resolve(run).resolve("report.md"), markdown);
        check(GOLDEN.resolve(run).resolve("report.html"), HtmlReport.render(markdown));
        check(GOLDEN.resolve(run).resolve("pr-body.md"), PrBody.render(facts, summary));
    }

    static void check(Path golden, String actual) throws IOException {
        if (UPDATE) {
            Files.createDirectories(golden.getParent());
            Files.writeString(golden, actual, StandardCharsets.UTF_8);
        }
        assertThat(golden).as("golden file missing; run with -Dferryman.updateGolden=true").exists();
        assertThat(actual).as(golden.toString()).isEqualTo(Files.readString(golden, StandardCharsets.UTF_8));
    }
}
