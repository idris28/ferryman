package dev.ferryman.fix;

import java.util.function.Consumer;

/** Stage 2: fix what is still broken after the recipe, one error at a time. */
public interface FixStage {

    /**
     * @param progress receives one line per step, for the console
     * @throws dev.ferryman.llm.ModelException when the model can't be called (e.g. no credentials)
     */
    FixLoopResult run(FixTarget target, FixOptions options, Consumer<String> progress);
}
