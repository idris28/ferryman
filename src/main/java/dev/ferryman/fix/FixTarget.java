package dev.ferryman.fix;

import dev.ferryman.git.GitRepository;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;

/**
 * Where the fix loop works: the worktree on the upgrade branch.
 *
 * @param repository     the worktree's repository; patches are applied and committed here
 * @param projectDir     the Maven project relative to the worktree root ({@code ""} for the root)
 * @param readOnlyMounts folders the sandbox mounts read-only, e.g. the main repository's .git
 */
public record FixTarget(GitRepository repository, String projectDir, List<Path> readOnlyMounts) {

    public FixTarget {
        Objects.requireNonNull(repository, "repository");
        Objects.requireNonNull(projectDir, "projectDir");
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
