package dev.ferryman.fix;

import dev.ferryman.baseline.TestSummary;
import dev.ferryman.errors.BuildError;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * How stage 2 ended.
 *
 * @param outcome    GREEN (build passes), PARTIAL (some patches kept, errors left) or BLOCKED (nothing kept)
 * @param stopReason why the loop stopped
 * @param kept       one line per committed patch
 * @param blocked    errors a person has to look at, with the reason
 * @param reported   environment problems: not code, never patched
 * @param remaining  errors still in the last build
 * @param modelCalls number of model calls made
 * @param costUsd    what the model calls cost
 * @param runDir     the run store folder with every attempt
 * @param tests      test counts of the last build, or empty when it never got to the tests
 */
public record FixLoopResult(
        Outcome outcome,
        String stopReason,
        List<String> kept,
        List<String> blocked,
        List<String> reported,
        List<BuildError> remaining,
        int modelCalls,
        BigDecimal costUsd,
        Path runDir,
        Optional<TestSummary> tests) {

    public enum Outcome {
        GREEN,
        PARTIAL,
        BLOCKED
    }

    public FixLoopResult {
        Objects.requireNonNull(outcome, "outcome");
        Objects.requireNonNull(stopReason, "stopReason");
        kept = List.copyOf(kept);
        blocked = List.copyOf(blocked);
        reported = List.copyOf(reported);
        remaining = List.copyOf(remaining);
        Objects.requireNonNull(costUsd, "costUsd");
        Objects.requireNonNull(runDir, "runDir");
        Objects.requireNonNull(tests, "tests");
    }

    /** A result without test counts. */
    public FixLoopResult(Outcome outcome, String stopReason, List<String> kept, List<String> blocked,
            List<String> reported, List<BuildError> remaining, int modelCalls, BigDecimal costUsd, Path runDir) {
        this(outcome, stopReason, kept, blocked, reported, remaining, modelCalls, costUsd, runDir, Optional.empty());
    }
}
