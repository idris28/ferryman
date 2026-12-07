package dev.ferryman.git;

import java.nio.file.Path;
import java.util.Objects;
import java.util.Optional;

/**
 * Brings the upgrade branch from Ferryman's clone back into the user's repository, after stage 1 and after every
 * kept patch, so the branch is there even when a run stops early. Nothing is pushed anywhere.
 */
public final class BranchReturn {

    private static final BranchReturn NONE = new BranchReturn(null, null, null);

    private final GitRepository home;
    private final Path clone;
    private final String branch;

    private BranchReturn(GitRepository home, Path clone, String branch) {
        this.home = home;
        this.clone = clone;
        this.branch = branch;
    }

    /** @param home the user's repository; {@code clone} the folder the branch is committed in */
    public static BranchReturn of(GitRepository home, Path clone, String branch) {
        return new BranchReturn(Objects.requireNonNull(home, "home"), Objects.requireNonNull(clone, "clone"),
                Objects.requireNonNull(branch, "branch"));
    }

    /** For work that already happens in the user's repository (or a test): does nothing. */
    public static BranchReturn none() {
        return NONE;
    }

    /** @return empty when the branch is up to date in the user's repository, otherwise why it isn't */
    public Optional<String> bringBack() {
        if (home == null) {
            return Optional.empty();
        }
        return home.fetchBranch(clone, branch).map(error -> "Could not bring branch " + branch + " back into "
                + home.root() + " (it is still in " + clone + "): " + error);
    }
}
