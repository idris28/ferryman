package dev.ferryman.fix;

import dev.ferryman.git.BranchReturn;
import dev.ferryman.git.GitRepository;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;

/**
 * Where the fix loop works: Ferryman's clone, on the upgrade branch.
 *
 * @param repository     the clone; patches are applied and committed here
 * @param projectDir     the Maven project relative to the clone's root ({@code ""} for the root)
 * @param readOnlyMounts folders the sandbox mounts read-only at their own host path
 * @param branchReturn   brings the branch back into the user's repository after every kept patch
 */
public record FixTarget(GitRepository repository, String projectDir, List<Path> readOnlyMounts,
        BranchReturn branchReturn) {

    /** A target whose commits stay where they are made. */
    public FixTarget(GitRepository repository, String projectDir, List<Path> readOnlyMounts) {
        this(repository, projectDir, readOnlyMounts, BranchReturn.none());
    }

    public FixTarget {
        Objects.requireNonNull(repository, "repository");
        Objects.requireNonNull(projectDir, "projectDir");
        Objects.requireNonNull(branchReturn, "branchReturn");
        readOnlyMounts = List.copyOf(readOnlyMounts);
        if (Path.of(projectDir).isAbsolute() || projectDir.contains("..")) {
            throw new IllegalArgumentException("projectDir must be relative and inside the repository");
        }
    }

    /** Absolute path of the Maven project. */
    public Path project() {
        return projectDir.isEmpty() ? repository.root() : repository.root().resolve(projectDir);
    }
}
