package dev.ferryman.fix;

import dev.ferryman.runstore.Attempt.Outcome;
import java.util.Objects;
import java.util.Optional;

/**
 * What {@link PatchVerifier} decided about one patch.
 *
 * @param outcome KEPT, or why the patch was not kept
 * @param detail  human-readable explanation, e.g. the new errors
 * @param after   the rebuild, when one ran
 * @param commit  the commit, when the patch was kept
 */
public record Verification(Outcome outcome, String detail, Optional<BuildOutcome> after, Optional<String> commit) {

    public Verification {
        Objects.requireNonNull(outcome, "outcome");
        Objects.requireNonNull(detail, "detail");
        Objects.requireNonNull(after, "after");
        Objects.requireNonNull(commit, "commit");
    }

    public boolean kept() {
        return outcome == Outcome.KEPT;
    }

    static Verification rejected(Outcome outcome, String detail) {
        return new Verification(outcome, detail, Optional.empty(), Optional.empty());
    }

    Verification withDetail(String newDetail) {
        return new Verification(outcome, newDetail, after, commit);
    }
}
