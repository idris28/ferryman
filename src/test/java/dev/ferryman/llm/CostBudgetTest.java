package dev.ferryman.llm;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class CostBudgetTest {

    @Test
    void allowsCallsUntilTheWorstCaseWouldPassTheLimit() {
        CostBudget budget = new CostBudget(new BigDecimal("3.00"));

        assertThat(budget.canAfford(new BigDecimal("3.00"))).isTrue();
        budget.record(new BigDecimal("2.80"));

        assertThat(budget.spent()).isEqualByComparingTo("2.80");
        assertThat(budget.remaining()).isEqualByComparingTo("0.20");
        assertThat(budget.canAfford(new BigDecimal("0.20"))).isTrue();
        assertThat(budget.canAfford(new BigDecimal("0.21"))).isFalse();
    }

    @Test
    void remainingNeverGoesNegative() {
        CostBudget budget = new CostBudget(BigDecimal.ONE);
        budget.record(new BigDecimal("1.50"));

        assertThat(budget.remaining()).isEqualByComparingTo("0");
        assertThat(budget.limit()).isEqualByComparingTo("1");
    }

    @Test
    void rejectsAZeroLimit() {
        assertThatThrownBy(() -> new CostBudget(BigDecimal.ZERO)).isInstanceOf(IllegalArgumentException.class);
    }
}
