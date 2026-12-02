package dev.ferryman.report;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class SummaryTest {

    @Test
    void aWrittenSummaryIsStripped() {
        Summary summary = Summary.written("\n  GREEN: done.\n\n");

        assertThat(summary.textIfWritten()).contains("GREEN: done.");
        assertThat(summary.unavailable()).isNull();
    }

    @Test
    void dropsALeadingSummaryHeadingBecauseTheReportHasOne() {
        assertThat(Summary.written("## Summary\n\n**Outcome: GREEN.**\n\n### What changed\n- x").text())
                .isEqualTo("**Outcome: GREEN.**\n\n### What changed\n- x");
        assertThat(Summary.written("# summary\nText").text()).isEqualTo("Text");
        assertThat(Summary.written("Text\n## Summary\nmore").text()).isEqualTo("Text\n## Summary\nmore");
    }

    @Test
    void anUnavailableSummaryKeepsTheReason() {
        Summary summary = Summary.unavailable("the model call failed");

        assertThat(summary.textIfWritten()).isEmpty();
        assertThat(summary.unavailable()).isEqualTo("the model call failed");
    }

    @Test
    void needsExactlyOneOfTextOrReason() {
        assertThatThrownBy(() -> new Summary(null, null)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new Summary("a", "b")).isInstanceOf(IllegalArgumentException.class);
    }
}
