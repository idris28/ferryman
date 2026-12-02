package dev.ferryman.runstore;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;

/**
 * One model call in the fix loop, as written to the run store.
 *
 * @param runId        the run this belongs to
 * @param number       1-based position in the run
 * @param step         {@code classify}, {@code fix}, {@code format} or {@code report}
 * @param errorKey     identity of the error worked on (see {@code ErrorIdentity})
 * @param failureClass class the error was put in, or empty while classifying
 * @param filesSent    files whose content was in the prompt, relative to the project
 * @param diff         the patch proposed, or empty
 * @param why          the patch's WHY line, or the BLOCKED reason
 * @param outcome      what happened
 * @param detail       e.g. the errors a rejected patch produced
 * @param model        the model that answered
 * @param costUsd      what the call cost
 * @param timestamp    ISO-8601 instant
 * @param flags        things the report should highlight, e.g. {@value #FIXES_TEST_FAILURE}
 */
public record Attempt(
        String runId,
        int number,
        String step,
        String errorKey,
        String failureClass,
        List<String> filesSent,
        String diff,
        String why,
        Outcome outcome,
        String detail,
        String model,
        long inputTokens,
        long outputTokens,
        BigDecimal costUsd,
        String timestamp,
        List<String> flags) {

    public static final String CLASSIFY = "classify";
    public static final String FIX = "fix";
    /** The project formatter run for a formatting error; no model involved. */
    public static final String FORMAT = "format";
    /** The summary at the top of the migration report. */
    public static final String REPORT = "report";

    /** A main-code patch made to fix a test failure: the reviewer should check the test was right to fail. */
    public static final String FIXES_TEST_FAILURE = "made to fix a test failure";

    /** An attempt without flags. */
    public Attempt(String runId, int number, String step, String errorKey, String failureClass,
            List<String> filesSent, String diff, String why, Outcome outcome, String detail, String model,
            long inputTokens, long outputTokens, BigDecimal costUsd, String timestamp) {
        this(runId, number, step, errorKey, failureClass, filesSent, diff, why, outcome, detail, model, inputTokens,
                outputTokens, costUsd, timestamp, List.of());
    }

    public enum Outcome {
        /** The classifier answered. */
        CLASSIFIED,
        /** The report summary was written. */
        WRITTEN,
        /** The patch made things better and was committed. */
        KEPT,
        /** The model replied BLOCKED: a person must decide. */
        BLOCKED,
        /** The reply had neither a diff nor BLOCKED, or was cut off. */
        NO_PATCH,
        /** The patch touched files it may not edit. */
        REJECTED_SCOPE,
        /** The patch made a pom.xml change the edit policy doesn't allow. */
        REJECTED_BUILD_EDIT,
        /** The patch removed or weakened a test. */
        REJECTED_TEST_GUARD,
        /** git apply --check refused the patch. */
        APPLY_FAILED,
        /** Applied and rebuilt, but no error went away. */
        NOT_IMPROVED,
        /** Applied and rebuilt, but it caused errors that weren't there before. */
        NEW_ERRORS,
        /** The model call itself failed. */
        MODEL_ERROR
    }

    public Attempt {
        Objects.requireNonNull(runId, "runId");
        Objects.requireNonNull(step, "step");
        Objects.requireNonNull(errorKey, "errorKey");
        Objects.requireNonNull(failureClass, "failureClass");
        filesSent = List.copyOf(filesSent);
        Objects.requireNonNull(diff, "diff");
        Objects.requireNonNull(why, "why");
        Objects.requireNonNull(outcome, "outcome");
        Objects.requireNonNull(detail, "detail");
        Objects.requireNonNull(model, "model");
        Objects.requireNonNull(costUsd, "costUsd");
        Objects.requireNonNull(timestamp, "timestamp");
        flags = flags == null ? List.of() : List.copyOf(flags);
    }

    /** A fix attempt that was not kept: shown to the model as an earlier failed attempt. */
    public boolean failedFix() {
        return step.equals(FIX) && outcome != Outcome.KEPT;
    }
}
