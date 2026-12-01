package dev.ferryman.rewrite;

/** The project is not in a state the stage may run on (not a git repo, dirty tree, branch exists, ...). */
public final class StageRefusedException extends RuntimeException {

    public StageRefusedException(String message) {
        super(message);
    }
}
