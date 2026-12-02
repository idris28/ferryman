package dev.ferryman.llm;

import java.math.BigDecimal;
import java.util.Objects;

/** The --max-cost limit for one run: how much has been spent and whether the next call still fits. */
public final class CostBudget {

    private final BigDecimal limit;
    private BigDecimal spent = BigDecimal.ZERO;

    public CostBudget(BigDecimal limit) {
        Objects.requireNonNull(limit, "limit");
        if (limit.signum() <= 0) {
            throw new IllegalArgumentException("limit must be positive");
        }
        this.limit = limit;
    }

    /** True when a call costing at most {@code worstCase} keeps the total within the limit. */
    public boolean canAfford(BigDecimal worstCase) {
        return spent.add(worstCase).compareTo(limit) <= 0;
    }

    public void record(BigDecimal cost) {
        spent = spent.add(Objects.requireNonNull(cost, "cost"));
    }

    public BigDecimal spent() {
        return spent;
    }

    public BigDecimal limit() {
        return limit;
    }

    public BigDecimal remaining() {
        return limit.subtract(spent).max(BigDecimal.ZERO);
    }
}
