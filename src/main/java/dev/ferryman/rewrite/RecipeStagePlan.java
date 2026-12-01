package dev.ferryman.rewrite;

import dev.ferryman.git.GitRepository;
import java.nio.file.Path;
import java.util.Objects;

/**
 * What the recipe stage will do, worked out before anything is changed.
 *
 * @param repository     the user's repository; its working tree and branch are never modified
 * @param projectPath    the Maven project folder, relative to the repository root ({@code ""} for the root)
 * @param worktreeFolder where the new branch will be checked out
 * @param branch         the branch to create at the repository's HEAD
 */
public record RecipeStagePlan(GitRepository repository, Path projectPath, Path worktreeFolder, String branch) {

    public RecipeStagePlan {
        Objects.requireNonNull(repository, "repository");
        Objects.requireNonNull(projectPath, "projectPath");
        Objects.requireNonNull(worktreeFolder, "worktreeFolder");
        Objects.requireNonNull(branch, "branch");
        if (projectPath.isAbsolute()) {
            throw new IllegalArgumentException("projectPath must be relative to the repository root");
        }
    }
}
