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
        String notes) {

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
    }

    public Optional<String> upstream() {
        return Optional.ofNullable(upstreamBoot4Commit);
    }
}
