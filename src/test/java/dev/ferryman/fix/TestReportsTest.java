package dev.ferryman.fix;

import static org.assertj.core.api.Assertions.assertThat;

import dev.ferryman.errors.BuildError;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** On jag-scss's real reports from the 2026-12-07 bench (see src/test/resources/surefire-reports/README.md). */
class TestReportsTest {

    @TempDir
    Path project;

    private static BuildError failed(String test) {
        return new BuildError(BuildError.Kind.TEST, null, null, null, test, "Failed to load ApplicationContext", "x");
    }

    @BeforeEach
    void copyReports() throws IOException {
        Path reports = Files.createDirectories(project.resolve("target/surefire-reports"));
        for (String report : List.of("ca.bc.gov.open.scss.HealthControllerTests.txt",
                "ca.bc.gov.open.scss.CourtControllerTests.txt")) {
            Files.copy(Path.of("src/test/resources/surefire-reports/jag-scss").resolve(report), reports.resolve(report));
        }
    }

    @Test
    void findsTheDeepestCausesInTheClassesOwnReport() {
        TestReports.RootCause cause = TestReports.read(project)
                .rootCause(failed("ca.bc.gov.open.scss.HealthControllerTests#health")).orElseThrow();

        assertThat(cause.report()).isEqualTo("target/surefire-reports/ca.bc.gov.open.scss.HealthControllerTests.txt");
        assertThat(cause.lines().lines()).hasSize(2).last().asString()
                .startsWith("Caused by: org.springframework.beans.factory.NoUniqueBeanDefinitionException: No qualifying "
                        + "bean of type 'tools.jackson.databind.ObjectMapper' available: more than one 'primary' bean");
    }

    @Test
    void usesAnotherReportInTheSameFolderWhenTheClassesOwnHasNoCause() {
        // CourtControllerTests' report only says the context failed before; HealthControllerTests has the cause.
        TestReports.RootCause cause = TestReports.read(project)
                .rootCause(failed("ca.bc.gov.open.scss.CourtControllerTests#getCourtFile")).orElseThrow();

        assertThat(cause.report()).endsWith("ca.bc.gov.open.scss.HealthControllerTests.txt");
    }

    @Test
    void keepsTheLastThreeDistinctCausesAndClipsLongLines() throws IOException {
        Path failsafe = Files.createDirectories(project.resolve("api/target/failsafe-reports"));
        Files.writeString(failsafe.resolve("a.ApiIT.txt"), String.join("\n",
                "Caused by: a.One: 1", "\tat x", "Caused by: a.Two: 2", "Caused by: a.One: 1", "Caused by: a.Three: 3",
                "Caused by: a.Four: " + "x".repeat(500)) + "\n");

        String lines = TestReports.read(project).rootCause(failed("a.ApiIT#call")).orElseThrow().lines();

        assertThat(lines.lines()).hasSize(3).first().isEqualTo("Caused by: a.One: 1");
        assertThat(lines.lines().toList().get(2)).hasSize(400).endsWith("...");
    }

    @Test
    void onlyFailedTestsWithAReportGetACause() {
        TestReports reports = TestReports.read(project);

        assertThat(reports.rootCause(failed("demo.NoReportTest#a"))).isEmpty();
        assertThat(reports.rootCause(new BuildError(BuildError.Kind.COMPILE, "A.java", 1, 1, null, "m", "x"))).isEmpty();
        assertThat(TestReports.none().rootCause(failed("ca.bc.gov.open.scss.HealthControllerTests#health"))).isEmpty();
        assertThat(new BuildOutcome(List.of(), false, false, java.util.Set.of()).reports()
                .rootCause(failed("ca.bc.gov.open.scss.HealthControllerTests#health"))).isEmpty();
    }
}
