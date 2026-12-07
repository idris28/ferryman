package dev.ferryman.rewrite;

import dev.ferryman.format.ProjectFormatter;
import dev.ferryman.git.BranchReturn;
import dev.ferryman.git.DiffStats;
import dev.ferryman.git.GitException;
import dev.ferryman.git.GitRepository;
import dev.ferryman.maven.ParentUpdateParser;
import dev.ferryman.maven.ParentUpdateParser.ParentUpdate;
import dev.ferryman.maven.PomParent;
import dev.ferryman.sandbox.SandboxResult;
import dev.ferryman.sandbox.SandboxRunner;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * Stage 1: in a local clone under {@code ~/.ferryman/work/<run-id>/<repo-name>}, on a new branch, runs the OpenRewrite
 * Spring Boot 4.0 recipe in the sandbox, bumps the Spring Boot parent to the newest 4.x release, commits the result
 * and brings the branch back into the user's repository. The clone's {@code origin} can't be pushed to.
 *
 * <p>The clone is not next to the repository because repositories often live in synced folders (Google Drive,
 * Dropbox), and not a git worktree because tools in some builds can't read a worktree's git data.
 *
 * <p>Plugin and recipe versions are pinned so the same project gives the same result on every run.
 */
public final class OpenRewriteStage implements RecipeStage {

    public static final String BRANCH = "ferryman/boot4";
    /** Suffix of the worktree folder that Ferryman before v0.2 put next to the repository. */
    public static final String WORKTREE_SUFFIX = "-ferryman";
    public static final String COMMIT_SUBJECT = "Stage 1: OpenRewrite recipe";
    public static final String FORMATTER_COMMIT_SUBJECT = "Stage 1b: project formatter";

    public static final String RECIPE = "org.openrewrite.java.spring.boot4.UpgradeSpringBoot_4_0";
    public static final String REWRITE_PLUGIN = "org.openrewrite.maven:rewrite-maven-plugin:6.46.1";
    public static final String REWRITE_SPRING = "org.openrewrite.recipe:rewrite-spring:6.37.1";
    public static final String VERSIONS_PLUGIN = "org.codehaus.mojo:versions-maven-plugin:2.25.3";

    /** The parent is only bumped within this major version. */
    static final String TARGET_MAJOR_PREFIX = "4.";

    /**
     * Gradle files are left alone: the recipe would otherwise try to update (and download) the Gradle wrapper
     * of Maven projects that also ship a Gradle build. Root and nested forms, as the globs are relative.
     */
    static final List<String> GRADLE_EXCLUSIONS = List.of(
            "*.gradle", "*.gradle.kts", "**/*.gradle", "**/*.gradle.kts",
            "gradle/**", "**/gradle/**",
            "gradlew", "gradlew.bat", "**/gradlew", "**/gradlew.bat");

    /** Build output is never committed, even when the project forgot to ignore it. */
    public static final List<String> COMMIT_EXCLUSIONS = List.of("**/target/**");

    public static final String AUTHOR_NAME = "Ferryman";
    public static final String AUTHOR_EMAIL = "ferryman@users.noreply.github.com";

    /** The step that checks out submodules and Git LFS files in the clone. */
    static final String SUBMODULES_AND_LFS = "git submodule and LFS setup";

    private static final DateTimeFormatter RUN_ID = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");
    private static final SecureRandom RANDOM = new SecureRandom();

    private final SandboxRunner sandbox;
    private final Path workRoot;
    private final ParentUpdateParser parentUpdates = new ParentUpdateParser();

    /** Clones go under {@code ~/.ferryman/work}. */
    public OpenRewriteStage(SandboxRunner sandbox) {
        this(sandbox, defaultWorkRoot());
    }

    /** @param workRoot where each run's clone goes, in a folder of its own */
    public OpenRewriteStage(SandboxRunner sandbox, Path workRoot) {
        this.sandbox = Objects.requireNonNull(sandbox, "sandbox");
        this.workRoot = Objects.requireNonNull(workRoot, "workRoot").toAbsolutePath().normalize();
    }

    /** {@code ~/.ferryman/work} */
    public static Path defaultWorkRoot() {
        return Path.of(System.getProperty("user.home"), ".ferryman", "work");
    }

    static List<String> recipeCommand() {
        return List.of(
                "mvn", "-B", "-ntp", "-U",
                REWRITE_PLUGIN + ":run",
                "-Drewrite.recipeArtifactCoordinates=" + REWRITE_SPRING,
                "-Drewrite.activeRecipes=" + RECIPE,
                "-Drewrite.exclusions=" + String.join(",", GRADLE_EXCLUSIONS));
    }

    static List<String> displayParentUpdatesCommand() {
        return List.of("mvn", "-B", "-ntp", VERSIONS_PLUGIN + ":display-parent-updates", "-DallowMajorUpdates=false");
    }

    static List<String> updateParentCommand(String version) {
        return List.of(
                "mvn", "-B", "-ntp", VERSIONS_PLUGIN + ":update-parent",
                "-DparentVersion=[" + version + "]",
                "-DgenerateBackupPoms=false");
    }

    /**
     * What an earlier run left behind and the exact commands that remove it; empty when nothing is left. That is
     * the branch in the user's repository, Ferryman's clones of the repository under {@code workRoot}, and the
     * {@code <repo>-ferryman} worktree that Ferryman before v0.2 made next to it. Paths under the home folder are
     * written as {@code "$HOME/..."}, so the commands still work after the console prints the home folder as
     * {@code ~}.
     */
    static Optional<String> leftOver(GitRepository repository, Path oldWorktree, Path workRoot, String home) {
        boolean folder = Files.exists(oldWorktree);
        boolean branch = repository.branchExists(BRANCH);
        List<Path> clones = clonesOf(repository, workRoot);
        if (!folder && !branch && clones.isEmpty()) {
            return Optional.empty();
        }
        List<String> found = new ArrayList<>();
        List<String> commands = new ArrayList<>();
        String repo = shellPath(repository.root(), home);
        for (Path clone : clones) {
            found.add("a clone in " + clone);
            commands.add("rm -rf " + shellPath(clone.getParent(), home));
        }
        if (folder) {
            boolean registered = repository.worktrees().stream().anyMatch(w -> sameFile(w, oldWorktree));
            found.add(oldWorktree.getFileName() + (registered ? " (a worktree of this repository)" : ""));
            commands.add(registered
                    ? "git -C " + repo + " worktree remove --force " + shellPath(oldWorktree, home)
                    : "rm -rf " + shellPath(oldWorktree, home));
        }
        if (branch) {
            found.add("branch " + BRANCH);
            commands.add("git -C " + repo + " branch -D " + BRANCH);
        }
        return Optional.of("An earlier run left " + String.join(" and ", found) + " behind. To run again, remove "
                + (found.size() == 1 ? "it" : "them") + " (this deletes that run's changes):\n  "
                + String.join("\n  ", commands));
    }

    /** Ferryman's clones of {@code repository}: {@code workRoot/<run-id>/<name>} whose {@code origin} it is. */
    static List<Path> clonesOf(GitRepository repository, Path workRoot) {
        Path name = repository.root().getFileName();
        if (name == null || !Files.isDirectory(workRoot)) {
            return List.of();
        }
        List<Path> clones = new ArrayList<>();
        try (Stream<Path> runs = Files.list(workRoot)) {
            for (Path run : runs.sorted().toList()) {
                Path clone = run.resolve(name);
                if (!Files.isDirectory(clone.resolve(".git"))) {
                    continue;
                }
                try {
                    GitRepository copy = GitRepository.open(clone);
                    if (copy.root().equals(clone.toRealPath())
                            && copy.originUrl().map(url -> url.equals(repository.root().toString())).orElse(false)) {
                        clones.add(clone);
                    }
                } catch (GitException | IOException e) {
                    // Not a clone Ferryman can read: not ours to report.
                }
            }
        } catch (IOException e) {
            return List.of();
        }
        return clones;
    }

    /** A path for a shell command: {@code "$HOME/..."} under the home folder, else quoted when needed. */
    static String shellPath(Path path, String home) {
        String text = path.toString();
        if (home != null && !home.isBlank() && !home.equals("/") && (text.equals(home) || text.startsWith(home + "/"))) {
            return "\"$HOME" + text.substring(home.length()).replaceAll("([\"$`\\\\])", "\\\\$1") + "\"";
        }
        return text.matches("[A-Za-z0-9_./@%+=:,-]+") ? text : "'" + text.replace("'", "'\\''") + "'";
    }

    private static boolean sameFile(Path a, Path b) {
        try {
            return Files.isSameFile(a, b);
        } catch (IOException e) {
            return false;
        }
    }

    @Override
    public RecipeStagePlan prepare(Path project) {
        GitRepository repository;
        Path projectReal;
        try {
            projectReal = project.toRealPath();
            repository = GitRepository.open(projectReal);
            repository.head();
        } catch (GitException e) {
            throw new StageRefusedException(e.getMessage());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }

        List<String> changes = repository.uncommittedChanges();
        if (!changes.isEmpty()) {
            List<String> shown = changes.subList(0, Math.min(10, changes.size()));
            throw new StageRefusedException("The working tree has uncommitted changes. Commit or stash them first:\n  "
                    + String.join("\n  ", shown)
                    + (changes.size() > shown.size() ? "\n  ... and " + (changes.size() - shown.size()) + " more" : ""));
        }
        Path oldWorktree = repository.root().resolveSibling(repository.root().getFileName() + WORKTREE_SUFFIX);
        Optional<String> leftOver = leftOver(repository, oldWorktree, workRoot, System.getProperty("user.home"));
        if (leftOver.isPresent()) {
            throw new StageRefusedException(leftOver.get());
        }
        Path relative = repository.root().relativize(projectReal);
        return new RecipeStagePlan(repository, relative, newRunFolder().resolve(repository.root().getFileName()),
                BRANCH);
    }

    /** A new, empty folder for one run: {@code workRoot/<yyyyMMdd-HHmmss>-<4 hex>}. */
    private Path newRunFolder() {
        String stamp = LocalDateTime.now().format(RUN_ID);
        for (int i = 0; i < 100; i++) {
            Path folder = workRoot.resolve(stamp + "-" + HexFormat.of().toHexDigits((short) RANDOM.nextInt()));
            if (!Files.exists(folder)) {
                return folder;
            }
        }
        throw new IllegalStateException("No free run folder under " + workRoot);
    }

    @Override
    public RecipeStageResult run(RecipeStagePlan plan, Duration timeout) {
        GitRepository worktree = plan.repository().cloneForUpgrade(plan.workFolder(), plan.branch());
        BranchReturn branchReturn = BranchReturn.of(plan.repository(), worktree.root(), plan.branch());
        String base = worktree.head();
        Path project = worktree.root().resolve(plan.projectPath());
        Path pom = project.resolve("pom.xml");
        List<Path> mounts = List.of();
        List<String> log = new ArrayList<>();
        List<String> changes = new ArrayList<>();
        log.add("Local clone " + worktree.root() + " on new branch " + plan.branch() + " at " + base.substring(0, 7)
                + " (origin can't be pushed to)");
        branchReturn.bringBack().ifPresent(log::add);
        try {
            worktree.checkOutSubmodulesAndLfs(plan.repository());
        } catch (GitException e) {
            log.add(SUBMODULES_AND_LFS + " failed; the clone is left as it is for inspection");
            return RecipeStageResult.failure(worktree.root(), plan.branch(), base, log, SUBMODULES_AND_LFS,
                    e.getMessage());
        }

        Optional<PomParent> before = PomParent.read(pom);
        SandboxResult recipe = sandbox.run(project, mounts, recipeCommand(), timeout);
        if (!recipe.succeeded()) {
            return failure(worktree, plan, base, log, "OpenRewrite recipe", recipe);
        }
        log.add("Recipe " + RECIPE + " applied (" + REWRITE_SPRING + ", " + REWRITE_PLUGIN + ")");

        Optional<PomParent> afterRecipe = PomParent.read(pom);
        if (before.isPresent() && afterRecipe.isPresent()
                && !before.get().version().equals(afterRecipe.get().version())) {
            String change = "Parent " + afterRecipe.get().artifactId() + " " + before.get().version() + " -> "
                    + afterRecipe.get().version() + " (recipe)";
            changes.add(change);
            log.add(change);
        }

        if (afterRecipe.isEmpty() || !afterRecipe.get().isSpringBootStarterParent()) {
            log.add("Parent bump skipped: the parent is not " + PomParent.SPRING_BOOT_GROUP + ":"
                    + PomParent.SPRING_BOOT_STARTER_PARENT);
        } else if (!afterRecipe.get().version().startsWith(TARGET_MAJOR_PREFIX)) {
            log.add("Parent bump skipped: the recipe left the parent at " + afterRecipe.get().version()
                    + ", not a " + TARGET_MAJOR_PREFIX + "x version");
        } else {
            SandboxResult display = sandbox.run(project, mounts, displayParentUpdatesCommand(), timeout);
            if (!display.succeeded()) {
                return failure(worktree, plan, base, log, "versions:display-parent-updates", display);
            }
            Optional<ParentUpdate> update = parentUpdates.parse(display.stdout());
            if (update.isEmpty()) {
                log.add("Parent " + afterRecipe.get().version() + " is already the newest "
                        + TARGET_MAJOR_PREFIX + "x release");
            } else {
                String target = update.get().newVersion();
                SandboxResult bump = sandbox.run(project, mounts, updateParentCommand(target), timeout);
                if (!bump.succeeded()) {
                    return failure(worktree, plan, base, log, "versions:update-parent", bump);
                }
                String actual = PomParent.read(pom).map(PomParent::version).orElse("(none)");
                if (!actual.equals(target)) {
                    log.add("versions:update-parent left the parent at " + actual + " instead of " + target);
                    return failure(worktree, plan, base, log, "versions:update-parent", bump);
                }
                String change = "Parent " + afterRecipe.get().artifactId() + " " + afterRecipe.get().version()
                        + " -> " + target + " (" + VERSIONS_PLUGIN + ")";
                changes.add(change);
                log.add(change);
            }
        }

        Optional<String> commit = worktree.commitAll(
                commitMessage(changes), AUTHOR_NAME, AUTHOR_EMAIL, COMMIT_EXCLUSIONS);
        DiffStats diff = commit.map(c -> worktree.diffStats(base, c)).orElse(new DiffStats(List.of()));
        log.add(commit.map(c -> "Committed " + c.substring(0, 7) + " \"" + COMMIT_SUBJECT + "\"")
                .orElse("Nothing to commit: the stage changed no files"));
        DiffStats formatted = formatProject(worktree, project, mounts, timeout, log);
        log.add(branchReturn.bringBack().orElse("Branch " + plan.branch() + " brought back into "
                + plan.repository().root()));
        return RecipeStageResult.success(worktree.root(), plan.branch(), base, commit, diff, log)
                .withVersions(springBootVersion(before), springBootVersion(PomParent.read(pom)))
                .withFormatterDiff(formatted);
    }

    /** The parent version, when the parent is spring-boot-starter-parent. */
    private static Optional<String> springBootVersion(Optional<PomParent> parent) {
        return parent.filter(PomParent::isSpringBootStarterParent).map(PomParent::version);
    }

    /**
     * Stage 1b: the recipe rewrites imports without the project's formatting, and a formatter check would then
     * fail the build before anything compiles. Runs the project's own formatter (no AI) and commits the result.
     * A formatter that fails is logged, not fatal: the build will report it.
     */
    private DiffStats formatProject(GitRepository worktree, Path project, List<Path> mounts, Duration timeout,
            List<String> log) {
        Optional<ProjectFormatter> formatter = ProjectFormatter.detect(project);
        if (formatter.isEmpty()) {
            log.add("No project formatter (spring-javaformat or Spotless) in pom.xml; Stage 1b skipped");
            return new DiffStats(List.of());
        }
        String head = worktree.head();
        SandboxResult run = sandbox.run(project, mounts, formatter.get().applyCommand(), timeout);
        if (!run.succeeded()) {
            log.add("Stage 1b: " + String.join(" ", formatter.get().applyCommand())
                    + (run.timedOut() ? " timed out" : " failed with exit code " + run.exitCode())
                    + "; continuing without it");
            worktree.resetHard();
            return new DiffStats(List.of());
        }
        Optional<String> formatted = worktree.commitAll(
                FORMATTER_COMMIT_SUBJECT + "\n\nRan " + String.join(" ", formatter.get().applyCommand())
                        + " in the sandbox.\n\nGenerated by Ferryman.\n",
                AUTHOR_NAME, AUTHOR_EMAIL, COMMIT_EXCLUSIONS);
        DiffStats changes = formatted.map(c -> worktree.diffStats(head, c)).orElse(new DiffStats(List.of()));
        log.add(formatted.map(c -> "Committed " + c.substring(0, 7) + " \"" + FORMATTER_COMMIT_SUBJECT + "\" ("
                        + changes.summary() + ")")
                .orElse("Stage 1b: the project formatter changed nothing"));
        return changes;
    }

    static String commitMessage(List<String> changes) {
        StringBuilder message = new StringBuilder(COMMIT_SUBJECT).append("\n\n")
                .append("Recipe: ").append(RECIPE).append('\n')
                .append("  from ").append(REWRITE_SPRING).append('\n')
                .append("  run with ").append(REWRITE_PLUGIN).append('\n');
        changes.forEach(change -> message.append(change).append('\n'));
        return message.append("\nGenerated by Ferryman.\n").toString();
    }

    private static RecipeStageResult failure(
            GitRepository worktree, RecipeStagePlan plan, String base, List<String> log, String step, SandboxResult run) {
        log.add(step + (run.timedOut() ? " timed out" : " failed with exit code " + run.exitCode())
                + "; the clone is left as it is for inspection");
        return RecipeStageResult.failure(worktree.root(), plan.branch(), base, log, step, run.stdout());
    }
}
