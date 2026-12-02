package dev.ferryman.llm;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class PricingTest {

    @Test
    void pricesOpus55() {
        // 1M input at $4 + 1M output at $20
        assertThat(Pricing.cost("claude-opus-5-5", new TokenUsage(1_000_000, 0, 0, 1_000_000)))
                .isEqualByComparingTo("24");
    }

    @Test
    void cacheWritesCostMoreAndReadsLess() {
        // 1M cache writes at 1.25 x $4, 1M cache reads at 0.05 x $4
        assertThat(Pricing.cost("claude-opus-5-5", new TokenUsage(0, 1_000_000, 1_000_000, 0)))
                .isEqualByComparingTo("5.20");
    }

    @Test
    void matchesModelIdsExactly() {
        assertThat(Pricing.priceOf("claude-opus-5-5").input()).isEqualByComparingTo("4");
        assertThat(Pricing.priceOf("claude-opus-5").input()).isEqualByComparingTo("5");
        assertThat(Pricing.priceOf("claude-opus-4-8").output()).isEqualByComparingTo("25");
        assertThat(Pricing.priceOf("claude-opus-5-50").input()).isEqualByComparingTo(Pricing.MOST_EXPENSIVE.input());
    }

    @Test
    void unknownModelsArePricedHighSoTheBudgetNeverUnderCounts() {
        assertThat(Pricing.priceOf("claude-new-model")).isEqualTo(Pricing.MOST_EXPENSIVE);
    }

    @Test
    void worstCaseCostCountsTheFullOutputCap() {
        // 10k input at $4/M + 16k output at $20/M
        assertThat(Pricing.maxCost("claude-opus-5-5", 10_000, 16_000)).isEqualByComparingTo("0.36");
    }

    @Test
    void roundsUpToAMillionthOfADollar() {
        assertThat(Pricing.cost("claude-haiku-5-5", new TokenUsage(1, 0, 0, 0))).isEqualByComparingTo("0.000001");
    }

    @Test
    void estimatesTokensCautiously() {
        assertThat(Pricing.estimateTokens("x".repeat(300))).isEqualTo(101);
    }
}
