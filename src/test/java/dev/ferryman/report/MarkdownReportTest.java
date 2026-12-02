package dev.ferryman.report;

import static org.assertj.core.api.Assertions.assertThat;

import dev.ferryman.baseline.TestSummary;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Cases the recorded runs don't cover; those are in {@link ReportGoldenTest}. */
class MarkdownReportTest {

    private static ReportFacts facts(String from, String to, TestSummary before, TestSummary after,
            List<String> environment, int errorsLeft) {
        RunFacts run = new RunFacts("20261202-120000-abcd", "", "ferryman/boot4", from, to, before, after, List.of(),
                List.of(), List.of(), "BLOCKED", "every remaining error is blocked or reported", List.of(), environment,
                errorsLeft);
        return ReportFacts.from(run, List.of());
    }

    @Test
    void putsTheSummaryOnTopWhenThereIsOne() {
        String md = MarkdownReport.render(facts("3.5.6", "4.2.0", null, null, List.of(), 0),
                Summary.written("GREEN: all good.\n"));

        assertThat(md).startsWith("# Ferryman migration report\n\n**Outcome: BLOCKED**: Spring Boot 3.5.6 to 4.2.0 "
                + "on branch `ferryman/boot4` (every remaining error is blocked or reported).\n\n## Summary\n\nGREEN: all good.\n\n");
    }

    @Test
    void saysWhyThereIsNoSummary() {
        String md = MarkdownReport.render(facts("3.5.6", "4.2.0", null, null, List.of(), 0),
                Summary.unavailable("the model call failed: timeout"));

        assertThat(md).contains("## Summary\n\n_Summary not available: the model call failed: timeout_\n");
    }

    @Test
    void handlesUnknownVersionsNoTestsAndNoModelCalls() {
        String md = MarkdownReport.render(facts(null, null, null, null, List.of(), 0), Summary.unavailable("x"));

        assertThat(md)
                .contains("Spring Boot upgrade (versions unknown: the parent isn't spring-boot-starter-parent)")
                .contains("| Executed (run minus skipped) | none | none |")
                .contains("The last build stopped before the tests ran.")
                .contains("Nothing: no security-related, pom.xml or test-file change")
                .contains("## Decisions for you\n\nNone.")
                .contains("## Model calls\n\nNone: the recipe and the project formatter did everything.")
                .doesNotContain("## Environment issues")
                .doesNotContain("## Errors left");
    }

    @Test
    void listsEnvironmentIssuesErrorsLeftAndFewerTests() {
        String md = MarkdownReport.render(facts("3.5.6", null, new TestSummary(10, 0, 0, 1),
                new TestSummary(8, 0, 1, 0), List.of("TEST DbTest.java: Connection to localhost:5432 refused"), 2),
                Summary.unavailable("x"));

        assertThat(md)
                .contains("Spring Boot 3.5.6 to (unknown)")
                .contains("| 9 | 8 |")
                .contains("**1 test fails after the upgrade.**")
                .contains("**Fewer tests ran after the upgrade than before.**")
                .contains("## Environment issues\n\n")
                .contains("- TEST DbTest.java: Connection to localhost:5432 refused\n")
                .contains("## Errors left\n\n2 errors are still in the last build.");
    }

    @Test
    void roundsMoneyToCents() {
        assertThat(MarkdownReport.money(new BigDecimal("0.127864"))).isEqualTo("US$0.13");
        assertThat(MarkdownReport.money(BigDecimal.ZERO)).isEqualTo("US$0.00");
    }
}
