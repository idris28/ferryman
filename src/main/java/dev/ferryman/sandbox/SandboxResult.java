package dev.ferryman.sandbox;

import java.time.Duration;
import java.util.Objects;

/**
 * Outcome of one command run inside the sandbox.
 *
 * @param exitCode exit code of the command (after a timeout this is whatever the killed container reported)
 * @param stdout   everything the command wrote to standard output
 * @param stderr   everything the command wrote to standard error
 * @param timedOut whether the timeout was hit and the container was killed
 * @param duration wall-clock time of the run
 */
public record SandboxResult(int exitCode, String stdout, String stderr, boolean timedOut, Duration duration) {

    public SandboxResult {
        Objects.requireNonNull(stdout, "stdout");
        Objects.requireNonNull(stderr, "stderr");
        Objects.requireNonNull(duration, "duration");
    }

    /** True when the command finished in time with exit code 0. */
    public boolean succeeded() {
        return exitCode == 0 && !timedOut;
    }
}
