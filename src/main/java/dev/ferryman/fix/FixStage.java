package dev.ferryman.fix;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.function.Consumer;

/** Stage 2: fix what is still broken after the recipe, one error at a time. */
public interface FixStage {

    /**
     * @param timeout  for each sandbox build
     * @param maxCost  US$ limit on model calls for this run
     * @param progress receives one line per step, for the console
     * @throws dev.ferryman.llm.ModelException when the model can't be called (e.g. no credentials)
     */
    FixLoopResult run(FixTarget target, Duration timeout, BigDecimal maxCost, Consumer<String> progress);
}
