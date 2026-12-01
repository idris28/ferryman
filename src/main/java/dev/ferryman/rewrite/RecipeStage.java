package dev.ferryman.rewrite;

import java.nio.file.Path;
import java.time.Duration;

/** Stage 1: apply the OpenRewrite upgrade recipe on a new branch and commit the result. */
public interface RecipeStage {

    /**
     * Checks that the stage may run on {@code project}, without changing anything.
     *
     * @throws StageRefusedException when it may not
     */
    RecipeStagePlan prepare(Path project);

    /** Runs the stage. Builds run in the sandbox; {@code timeout} applies to each of them. */
    RecipeStageResult run(RecipeStagePlan plan, Duration timeout);
}
