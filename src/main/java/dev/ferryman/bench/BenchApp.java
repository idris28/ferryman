package dev.ferryman.bench;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * One app in {@code bench/apps.yaml}.
 *
 * @param id                  short slug, also the results folder name
 * @param repo                clone URL: {@code https://github.com/<owner>/<repo>} (or {@code file://} in tests)
 * @param commit              the pinned commit (40 hex), on Spring Boot 3.5.x
 * @param module              the Maven project inside the repository, {@code ""} for the root
 * @param size                by lines of Java code
 * @param features            e.g. {@code jackson}, {@code security}, {@code jpa}, {@code web}, {@code messaging}
 * @param upstreamBoot4Commit the maintainers' own Boot 4 upgrade, or null
 * @param heldout             never used while tuning prompts or guidance; reported separately
 * @param excludeTests        test classes the sandbox can't run (they need Docker or a service), left out of every
 *                            build of this app: class names or Surefire patterns; say why in {@code notes}
 * @param set                 the benchmark version the app was added for, e.g. {@code v0.1}; a heldout set listed
 *                            under {@code locked_sets} may only have its baseline run (see {@link AppList})
 */
public record BenchApp(
        String id,
        String repo,
        String commit,
        String module,
        Size size,
        List<String> features,
        String upstreamBoot4Commit,
        boolean heldout,
        String notes,
        List<String> excludeTests,
        String set) {

    public enum Size {
        SMALL,
        MEDIUM,
        LARGE
    }

    public BenchApp {
        Objects.requireNonNull(id, "id");
        module = module == null ? "" : module;
        features = features == null ? List.of() : List.copyOf(features);
        notes = notes == null ? "" : notes;
        excludeTests = excludeTests == null ? List.of() : List.copyOf(excludeTests);
        set = set == null ? FIRST_SET : set;
    }

    /** The set of the apps chosen before sets existed. */
    public static final String FIRST_SET = "v0.1";

    /** An app of the first set. */
    public BenchApp(String id, String repo, String commit, String module, Size size, List<String> features,
            String upstreamBoot4Commit, boolean heldout, String notes, List<String> excludeTests) {
        this(id, repo, commit, module, size, features, upstreamBoot4Commit, heldout, notes, excludeTests, null);
    }

    /** An app without excluded tests. */
    public BenchApp(String id, String repo, String commit, String module, Size size, List<String> features,
            String upstreamBoot4Commit, boolean heldout, String notes) {
        this(id, repo, commit, module, size, features, upstreamBoot4Commit, heldout, notes, List.of(), null);
    }

    public Optional<String> upstream() {
        return Optional.ofNullable(upstreamBoot4Commit);
    }
}
