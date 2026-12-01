package dev.ferryman.baseline;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class TestSummaryTest {

    @Test
    void addsCounts() {
        TestSummary sum = new TestSummary(3, 1, 0, 0).plus(new TestSummary(2, 0, 1, 1));

        assertThat(sum).isEqualTo(new TestSummary(5, 1, 1, 1));
    }

    @Test
    void emptyIsTheIdentity() {
        TestSummary summary = new TestSummary(4, 1, 1, 1);

        assertThat(TestSummary.EMPTY.plus(summary)).isEqualTo(summary);
    }

    @Test
    void countsPassedTests() {
        assertThat(new TestSummary(4, 1, 1, 1).passed()).isEqualTo(1);
    }

    @Test
    void rejectsNegativeCounts() {
        assertThatThrownBy(() -> new TestSummary(-1, 0, 0, 0)).isInstanceOf(IllegalArgumentException.class);
    }
}
