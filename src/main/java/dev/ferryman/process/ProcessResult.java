package dev.ferryman.process;

import java.time.Duration;
import java.util.Objects;

/** Outcome of a host process run by {@link ProcessRunner}. */
public record ProcessResult(int exitCode, String stdout, String stderr, boolean timedOut, Duration duration) {

    public ProcessResult {
        Objects.requireNonNull(stdout, "stdout");
        Objects.requireNonNull(stderr, "stderr");
        Objects.requireNonNull(duration, "duration");
    }

    /** True when the process finished in time with exit code 0. */
    public boolean succeeded() {
        return exitCode == 0 && !timedOut;
    }
}
