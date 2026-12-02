package dev.ferryman.fix;

import dev.ferryman.baseline.MavenBaselineRunner;
import dev.ferryman.errors.BuildError;
import dev.ferryman.errors.ErrorIdentity;
import dev.ferryman.errors.MavenErrorParser;
import dev.ferryman.rewrite.OpenRewriteStage;
import dev.ferryman.runstore.Attempt.Outcome;
import dev.ferryman.sandbox.SandboxRunner;
import java.time.Duration;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Decides whether a model's patch stays.
 *
 * <ol>
 *   <li>Only the allowed files, no new, deleted, renamed or binary files, no paths outside the project.</li>
 *   <li>In test files no assertion, expectation or {@code @Test} line removed or changed, no test disabled.</li>
 *   <li>{@code git apply --check}, then apply.</li>
 *   <li>Rebuild in the sandbox. Keep (commit) only if at least one error went away and no new error appeared.
 *       An error only counts as new if the earlier build already reached its phase: once compile errors are
 *       fixed, test failures can show up for the first time without the patch having caused them.</li>
 * </ol>
 *
 * A patch that is not kept is undone with {@code git reset --hard}.
 */
public final class PatchVerifier {

    private final SandboxRunner sandbox;
    private final MavenErrorParser parser;

    public PatchVerifier(SandboxRunner sandbox, MavenErrorParser parser) {
        this.sandbox = Objects.requireNonNull(sandbox, "sandbox");
        this.parser = Objects.requireNonNull(parser, "parser");
    }

    /** Builds the project in the sandbox: {@code mvn -B -ntp verify}. */
    public BuildOutcome build(FixTarget target, Duration timeout) {
        return BuildOutcome.of(
                sandbox.run(target.project(), target.readOnlyMounts(), MavenBaselineRunner.COMMAND, timeout), parser);
    }

    /**
     * What a patch may touch.
     *
     * @param allowedFiles paths relative to the project that were offered as editable
     * @param edits        the edit policy of this run
     * @param failureClass the class of the error being fixed (decides e.g. whether versions may change)
     */
    public record Scope(Set<String> allowedFiles, EditPolicy edits, FailureClasses.FailureClass failureClass) {

        public Scope {
            allowedFiles = Set.copyOf(allowedFiles);
            Objects.requireNonNull(edits, "edits");
            Objects.requireNonNull(failureClass, "failureClass");
        }
    }

    /**
     * @param before        the build the patch should improve on
     * @param commitMessage used when the patch is kept
     */
    public Verification verify(
            FixTarget target,
            String diff,
            Scope scope,
            BuildOutcome before,
            String commitMessage,
            Duration timeout) {
        String patch = PatchRules.normalize(diff);

        PatchRules.Result files = PatchRules.files(patch);
        if (files.rejection().isPresent()) {
            return Verification.rejected(Outcome.REJECTED_SCOPE, files.rejection().get());
        }
        for (String file : files.files()) {
            Optional<String> refusal = scope.edits().refusal(file);
            if (refusal.isPresent()) {
                return Verification.rejected(Outcome.REJECTED_SCOPE, refusal.get());
            }
        }
        List<String> outside = files.files().stream().filter(file -> !scope.allowedFiles().contains(file)).toList();
        if (!outside.isEmpty()) {
            return Verification.rejected(Outcome.REJECTED_SCOPE,
                    "patch edits files it was not offered: " + String.join(", ", outside));
        }
        Optional<String> weakened = PatchRules.weakensATest(patch);
        if (weakened.isPresent()) {
            return Verification.rejected(Outcome.REJECTED_TEST_GUARD, weakened.get());
        }

        Optional<String> applyProblem = target.repository().apply(patch, target.projectDir(), true);
        if (applyProblem.isPresent()) {
            return Verification.rejected(Outcome.APPLY_FAILED, applyProblem.get());
        }
        target.repository().apply(patch, target.projectDir(), false).ifPresent(problem -> {
            throw new IllegalStateException("git apply failed after --check passed: " + problem);
        });

        BuildOutcome after = build(target, timeout);
        Verification verdict = judge(before, after);
        if (!verdict.kept()) {
            target.repository().resetHard();
            return verdict;
        }
        Optional<String> commit = target.repository().commitAll(
                commitMessage, OpenRewriteStage.AUTHOR_NAME, OpenRewriteStage.AUTHOR_EMAIL,
                OpenRewriteStage.COMMIT_EXCLUSIONS);
        return new Verification(Outcome.KEPT, verdict.detail(), Optional.of(after), commit);
    }

    /** Compares two builds by error identity. */
    static Verification judge(BuildOutcome before, BuildOutcome after) {
        if (after.timedOut()) {
            return new Verification(Outcome.NOT_IMPROVED, "the rebuild timed out", Optional.of(after), Optional.empty());
        }
        Set<String> beforeKeys = keys(before.errors());
        Set<String> afterKeys = keys(after.errors());

        List<BuildError> newErrors = after.errors().stream()
                .filter(error -> !beforeKeys.contains(ErrorIdentity.of(error)))
                .filter(error -> before.reachedPhase(BuildOutcome.phaseOf(error)))
                .toList();
        long fixed = beforeKeys.stream().filter(key -> !afterKeys.contains(key)).count();

        if (after.green()) {
            return new Verification(Outcome.KEPT, "build is green", Optional.of(after), Optional.empty());
        }
        if (!newErrors.isEmpty()) {
            return new Verification(Outcome.NEW_ERRORS, "new errors:\n" + describe(newErrors), Optional.of(after),
                    Optional.empty());
        }
        if (fixed == 0) {
            return new Verification(Outcome.NOT_IMPROVED, "no error went away; still:\n" + describe(after.errors()),
                    Optional.of(after), Optional.empty());
        }
        return new Verification(Outcome.KEPT, fixed + " error(s) fixed, " + after.errors().size() + " left",
                Optional.of(after), Optional.empty());
    }

    private static Set<String> keys(List<BuildError> errors) {
        return errors.stream().map(ErrorIdentity::of).collect(Collectors.toCollection(LinkedHashSet::new));
    }

    /** One line per error, for the run store and the next prompt's "earlier attempts". */
    static String describe(List<BuildError> errors) {
        return errors.stream()
                .map(error -> error.kind() + " "
                        + (error.file() == null ? "" : error.file() + (error.line() == null ? "" : ":" + error.line()) + " ")
                        + error.message()
                        + (error.symbol() == null || error.message().contains(error.symbol()) ? "" : " (" + error.symbol() + ")"))
                .collect(Collectors.joining("\n"));
    }
}
