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
 * @param workFolder Ferryman's clone, with the new branch checked out; kept on failure so it can be inspected
 * @param branch     the new branch
 * @param baseCommit the commit the branch was created from
 * @param commit     the stage commit; empty on failure or when the stage changed nothing
 * @param diff       per-file changes of the stage commit
 * @param log        human-readable steps, in order
 * @param failedStep name of the step that failed, or empty
 * @param failedOutput Maven output of the failed step, or empty
 * @param fromVersion  the Spring Boot parent version before the stage, if the parent is Spring Boot's
 * @param toVersion    the Spring Boot parent version after the stage, if the parent is Spring Boot's
 * @param formatterDiff per-file changes of the Stage 1b formatter commit; empty when it changed nothing
 */
public record RecipeStageResult(
        boolean succeeded,
        Path workFolder,
        String branch,
        String baseCommit,
        Optional<String> commit,
        DiffStats diff,
        List<String> log,
        String failedStep,
        String failedOutput,
        Optional<String> fromVersion,
        Optional<String> toVersion,
        DiffStats formatterDiff) {

    public RecipeStageResult {
        Objects.requireNonNull(workFolder, "workFolder");
        Objects.requireNonNull(branch, "branch");
        Objects.requireNonNull(baseCommit, "baseCommit");
        Objects.requireNonNull(commit, "commit");
        Objects.requireNonNull(diff, "diff");
        log = List.copyOf(log);
        Objects.requireNonNull(failedStep, "failedStep");
        Objects.requireNonNull(failedOutput, "failedOutput");
        Objects.requireNonNull(fromVersion, "fromVersion");
        Objects.requireNonNull(toVersion, "toVersion");
        Objects.requireNonNull(formatterDiff, "formatterDiff");
    }

    public static RecipeStageResult success(
            Path workFolder, String branch, String baseCommit, Optional<String> commit, DiffStats diff, List<String> log) {
        return new RecipeStageResult(true, workFolder, branch, baseCommit, commit, diff, log, "", "",
                Optional.empty(), Optional.empty(), new DiffStats(List.of()));
    }

    public static RecipeStageResult failure(
            Path workFolder, String branch, String baseCommit, List<String> log, String failedStep, String output) {
        return new RecipeStageResult(
                false, workFolder, branch, baseCommit, Optional.empty(), new DiffStats(List.of()), log, failedStep, output,
                Optional.empty(), Optional.empty(), new DiffStats(List.of()));
    }

    /** The same result with the Spring Boot versions before and after. */
    public RecipeStageResult withVersions(Optional<String> from, Optional<String> to) {
        return new RecipeStageResult(succeeded, workFolder, branch, baseCommit, commit, diff, log, failedStep,
                failedOutput, from, to, formatterDiff);
    }

    /** The same result with the Stage 1b formatter changes. */
    public RecipeStageResult withFormatterDiff(DiffStats changes) {
        return new RecipeStageResult(succeeded, workFolder, branch, baseCommit, commit, diff, log, failedStep,
                failedOutput, fromVersion, toVersion, changes);
    }
}
