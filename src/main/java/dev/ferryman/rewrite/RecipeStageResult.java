package dev.ferryman.rewrite;

import dev.ferryman.git.DiffStats;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Outcome of the recipe stage.
 *
 * @param succeeded  every sandbox step succeeded
 * @param worktree   folder with the new branch checked out; kept on failure so it can be inspected
 * @param branch     the new branch
 * @param baseCommit the commit the branch was created from
 * @param commit     the stage commit; empty on failure or when the stage changed nothing
 * @param diff       per-file changes of the stage commit
 * @param log        human-readable steps, in order
 * @param failedStep name of the step that failed, or empty
 * @param failedOutput Maven output of the failed step, or empty
 */
public record RecipeStageResult(
        boolean succeeded,
        Path worktree,
        String branch,
        String baseCommit,
        Optional<String> commit,
        DiffStats diff,
        List<String> log,
        String failedStep,
        String failedOutput) {

    public RecipeStageResult {
        Objects.requireNonNull(worktree, "worktree");
        Objects.requireNonNull(branch, "branch");
        Objects.requireNonNull(baseCommit, "baseCommit");
        Objects.requireNonNull(commit, "commit");
        Objects.requireNonNull(diff, "diff");
        log = List.copyOf(log);
        Objects.requireNonNull(failedStep, "failedStep");
        Objects.requireNonNull(failedOutput, "failedOutput");
    }

    public static RecipeStageResult success(
            Path worktree, String branch, String baseCommit, Optional<String> commit, DiffStats diff, List<String> log) {
        return new RecipeStageResult(true, worktree, branch, baseCommit, commit, diff, log, "", "");
    }

    public static RecipeStageResult failure(
            Path worktree, String branch, String baseCommit, List<String> log, String failedStep, String output) {
        return new RecipeStageResult(
                false, worktree, branch, baseCommit, Optional.empty(), new DiffStats(List.of()), log, failedStep, output);
    }
}
