package dev.ferryman.report;

import dev.ferryman.fix.TestGuard;
import dev.ferryman.git.DiffStats.FileChange;
import dev.ferryman.git.GitRepository;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Runs {@link TestGuard} on the test sources the recipe changed, comparing the recipe commit with the commit it
 * started from, so the report can say whether the recipe left every assertion as it was.
 */
public final class RecipeTestChecks {

    /** TestGuard's message for a file it couldn't parse (see {@link TestGuard#check}). */
    private static final String UNPARSEABLE = "can't be checked because it doesn't parse";

    /**
     * What TestGuard found in one file.
     *
     * @param file    relative to the repository
     * @param finding what changed, or why it wasn't checked; empty when unchanged
     */
    public record Check(String file, Status status, String finding) {

        public enum Status {
            /** Same tests, assertions, assumptions and test configuration. */
            UNCHANGED,
            /** TestGuard found a removed, disabled or changed test or check. */
            CHANGED,
            /** The file couldn't be compared (it doesn't parse). */
            NOT_CHECKED
        }

        public Check {
            Objects.requireNonNull(file, "file");
            Objects.requireNonNull(status, "status");
            Objects.requireNonNull(finding, "finding");
        }

        /** For the report: {@code assertions unchanged (checked by TestGuard)} or what changed. */
        public String describe() {
            return switch (status) {
                case UNCHANGED -> "assertions unchanged (checked by TestGuard)";
                case CHANGED -> "TestGuard: " + finding;
                case NOT_CHECKED -> "not checked by TestGuard: " + finding;
            };
        }
    }

    private RecipeTestChecks() {}

    /**
     * @param base    the commit stage 1 started from
     * @param commit  the recipe commit, empty when the recipe changed nothing
     * @param changes the files of the recipe commit
     */
    public static List<Check> of(GitRepository repository, String base, Optional<String> commit,
            List<FileChange> changes) {
        if (commit.isEmpty()) {
            return List.of();
        }
        TestGuard guard = new TestGuard();
        List<Check> checks = new ArrayList<>();
        for (FileChange change : changes) {
            String file = change.path();
            if (!TestGuard.isTestSource(file)) {
                continue;
            }
            Optional<String> before = repository.show(base, file);
            Optional<String> after = repository.show(commit.get(), file);
            if (before.isEmpty()) {
                checks.add(new Check(file, Check.Status.CHANGED, "added by the recipe"));
            } else if (after.isEmpty()) {
                checks.add(new Check(file, Check.Status.CHANGED, "deleted by the recipe"));
            } else {
                checks.add(check(guard, file, before.get(), after.get()));
            }
        }
        return checks;
    }

    static Check check(TestGuard guard, String file, String before, String after) {
        Optional<String> finding = guard.check(file, before, after)
                .map(message -> message.startsWith(file + ": ") ? message.substring(file.length() + 2) : message);
        if (finding.isEmpty()) {
            return new Check(file, Check.Status.UNCHANGED, "");
        }
        // TestGuard was written for patches; here the change is the recipe's.
        String text = finding.get().replace("the patch", "the recipe");
        return new Check(file, text.startsWith(UNPARSEABLE) ? Check.Status.NOT_CHECKED : Check.Status.CHANGED, text);
    }
}
