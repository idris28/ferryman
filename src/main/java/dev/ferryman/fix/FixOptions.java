package dev.ferryman.fix;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.Objects;

/**
 * Settings for one fix-loop run.
 *
 * @param timeout         for each sandbox build
 * @param maxCost         US$ limit on model calls
 * @param allowBuildEdits {@code --allow-build-edits}: wider build changes (any pom.xml change that doesn't skip or
 *                        weaken tests, .github/, src/test/resources/). Test weakening is refused either way.
 */
public record FixOptions(Duration timeout, BigDecimal maxCost, boolean allowBuildEdits) {

    public FixOptions {
        Objects.requireNonNull(timeout, "timeout");
        Objects.requireNonNull(maxCost, "maxCost");
        if (maxCost.signum() <= 0) {
            throw new IllegalArgumentException("maxCost must be positive");
        }
    }
}
