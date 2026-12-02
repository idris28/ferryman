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
 * @param useModel        false for recipe-only runs: build, run the project formatter on formatting errors, and
 *                        stop at the first error that would need a model call
 */
public record FixOptions(Duration timeout, BigDecimal maxCost, boolean allowBuildEdits, boolean useModel) {

    public FixOptions {
        Objects.requireNonNull(timeout, "timeout");
        Objects.requireNonNull(maxCost, "maxCost");
        if (useModel && maxCost.signum() <= 0) {
            throw new IllegalArgumentException("maxCost must be positive");
        }
    }

    /** A run that may call the model. */
    public FixOptions(Duration timeout, BigDecimal maxCost, boolean allowBuildEdits) {
        this(timeout, maxCost, allowBuildEdits, true);
    }

    /** No model calls: the recipe-only mode of the benchmark. */
    public static FixOptions recipeOnly(Duration timeout) {
        return new FixOptions(timeout, BigDecimal.ZERO, false, false);
    }
}
