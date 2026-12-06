package dev.ferryman.bench;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.MapperFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;
import com.fasterxml.jackson.dataformat.yaml.YAMLMapper;
import dev.ferryman.sandbox.SandboxConfig;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Reads and checks {@code bench/apps.yaml}:
 *
 * <pre>
 * apps:
 *   - id: petclinic
 *     repo: https://github.com/spring-projects/spring-petclinic
 *     commit: 0123456789abcdef0123456789abcdef01234567
 *     module: ""                      # optional
 *     size: medium                    # small | medium | large
 *     features: [web, jpa]
 *     upstream_boot4_commit: ...      # optional
 *     heldout: false
 *     notes: "..."
 *     exclude_tests: [DatabaseScriptsTest]   # optional: tests needing Docker or a service
 *     set: v0.2                       # optional, default v0.1: the benchmark version the app was added for
 * locked_sets: [v0.2]                 # optional: heldout apps of these sets may only have their baseline run
 * </pre>
 *
 * Unknown keys are errors, so a typo can't silently drop a setting.
 *
 * <p>A locked set keeps a heldout set honest: until the version it was chosen for is finished, its apps are never
 * upgraded, so nothing learned from them can leak into prompts or guidance. {@link #checkUnlocked} refuses an
 * upgrade of such an app unless its set is unlocked for that one run.
 */
public final class AppList {

    private static final Pattern ID = Pattern.compile("[a-z0-9][a-z0-9-]{0,62}");
    private static final Pattern SHA = Pattern.compile("[0-9a-f]{40}");
    private static final Pattern GITHUB = Pattern.compile("https://github\\.com/[\\w.-]+/[\\w.-]+?(\\.git)?/?");
    private static final Pattern FEATURE = Pattern.compile("[a-z0-9][a-z0-9-]*");
    private static final Pattern SET = Pattern.compile("v\\d+\\.\\d+");

    private static final ObjectMapper YAML = YAMLMapper.builder(new YAMLFactory())
            .propertyNamingStrategy(PropertyNamingStrategies.SNAKE_CASE)
            .enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
            .enable(MapperFeature.ACCEPT_CASE_INSENSITIVE_ENUMS)
            .build();

    private final List<BenchApp> apps;
    private final Set<String> lockedSets;

    private AppList(List<BenchApp> apps, Set<String> lockedSets) {
        this.apps = List.copyOf(apps);
        this.lockedSets = Set.copyOf(lockedSets);
    }

    /** The file's top level. */
    record AppsFile(List<BenchApp> apps, List<String> lockedSets) {}

    /**
     * @param allowLocalRepos also accept {@code file://} repositories (for tests with fixture repos)
     * @throws IllegalArgumentException naming the app and the field that is wrong
     */
    public static AppList read(Path file, boolean allowLocalRepos) {
        AppsFile parsed;
        try {
            String text = Files.readString(file);
            parsed = text.isBlank() ? null : YAML.readValue(text, AppsFile.class);
        } catch (IOException e) {
            throw new IllegalArgumentException("Can't read " + file + ": " + e.getMessage(), e);
        }
        List<BenchApp> apps = parsed == null || parsed.apps() == null ? List.of() : parsed.apps();
        List<String> locked = parsed == null || parsed.lockedSets() == null ? List.of() : parsed.lockedSets();
        for (String set : locked) {
            require(set != null && SET.matcher(set).matches(), file.getFileName().toString(),
                    "locked_sets: '" + set + "' must look like v0.2");
        }
        Set<String> ids = new HashSet<>();
        for (int i = 0; i < apps.size(); i++) {
            BenchApp app = apps.get(i);
            String where = file.getFileName() + ", app " + (i + 1) + (app.id() == null ? "" : " (" + app.id() + ")");
            check(app, where, allowLocalRepos);
            if (!ids.add(app.id())) {
                throw new IllegalArgumentException(where + ": id is used twice");
            }
        }
        return new AppList(apps, new HashSet<>(locked));
    }

    public static AppList read(Path file) {
        return read(file, false);
    }

    private static void check(BenchApp app, String where, boolean allowLocalRepos) {
        require(app.id() != null && ID.matcher(app.id()).matches(), where, "id must be a lowercase slug");
        require(app.repo() != null && (GITHUB.matcher(app.repo()).matches()
                        || (allowLocalRepos && app.repo().startsWith("file://"))),
                where, "repo must be https://github.com/<owner>/<repo>");
        require(app.commit() != null && SHA.matcher(app.commit()).matches(), where, "commit must be a full 40-hex SHA");
        require(app.upstreamBoot4Commit() == null || SHA.matcher(app.upstreamBoot4Commit()).matches(), where,
                "upstream_boot4_commit must be a full 40-hex SHA");
        require(!app.commit().equals(app.upstreamBoot4Commit()), where,
                "upstream_boot4_commit must differ from commit");
        require(app.size() != null, where, "size must be small, medium or large");
        require(!app.module().startsWith("/") && !Path.of(app.module()).normalize().startsWith(".."), where,
                "module must be a path inside the repository");
        try {
            SandboxConfig.defaults().withExcludedTests(app.excludeTests());
        } catch (IllegalArgumentException e) {
            require(false, where, "exclude_tests: " + e.getMessage());
        }
        require(SET.matcher(app.set()).matches(), where, "set must look like v0.2");
        for (String feature : app.features()) {
            require(feature != null && FEATURE.matcher(feature).matches(), where,
                    "feature '" + feature + "' must be a lowercase slug");
        }
    }

    private static void require(boolean ok, String where, String message) {
        if (!ok) {
            throw new IllegalArgumentException(where + ": " + message);
        }
    }

    public List<BenchApp> apps() {
        return apps;
    }

    public Set<String> lockedSets() {
        return lockedSets;
    }

    /** A heldout app whose set is still locked: only its baseline may run. */
    public boolean locked(BenchApp app) {
        return app.heldout() && lockedSets.contains(app.set());
    }

    /**
     * Refuses to upgrade a locked heldout app (any mode beyond the baseline) unless its set is in {@code unlocked}.
     *
     * @throws IllegalArgumentException naming the apps and how to unlock them
     */
    public void checkUnlocked(List<BenchApp> selected, boolean upgrades, Set<String> unlocked) {
        if (!upgrades) {
            return;
        }
        List<BenchApp> refused = selected.stream().filter(this::locked).filter(app -> !unlocked.contains(app.set()))
                .toList();
        if (!refused.isEmpty()) {
            Set<String> sets = new java.util.TreeSet<>(refused.stream().map(BenchApp::set).toList());
            throw new IllegalArgumentException("Heldout set " + String.join(", ", sets) + " is locked: only the "
                    + "baseline of " + String.join(", ", refused.stream().map(BenchApp::id).toList()) + " may run "
                    + "(--mode baseline), or leave them out with --skip-heldout. To run the heldout set once, when "
                    + "its version is finished: --unlock-heldout " + String.join(",", sets));
        }
    }

    /** The apps a run covers: {@code only} (empty for all), without heldout apps if asked. */
    public List<BenchApp> select(List<String> only, boolean skipHeldout) {
        Objects.requireNonNull(only, "only");
        Set<String> known = new HashSet<>(apps.stream().map(BenchApp::id).toList());
        for (String id : only) {
            if (!known.contains(id)) {
                throw new IllegalArgumentException("No app '" + id + "' in the app list");
            }
        }
        return apps.stream()
                .filter(app -> only.isEmpty() || only.contains(app.id()))
                .filter(app -> !(skipHeldout && app.heldout()))
                .toList();
    }
}
