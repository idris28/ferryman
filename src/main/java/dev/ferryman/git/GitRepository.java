package dev.ferryman.git;

import dev.ferryman.process.ProcessException;
import dev.ferryman.process.ProcessResult;
import dev.ferryman.process.ProcessRunner;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * A git repository on the host. Git is not a build, so it runs on the host rather than in the sandbox.
 *
 * <p>Every command disables hooks and signing: hooks are code from the target project and must not run
 * on the host, and a signing prompt would hang the run.
 */
public final class GitRepository {

    private static final Duration TIMEOUT = Duration.ofMinutes(2);

    private final String git;
    private final Path root;

    private GitRepository(String git, Path root) {
        this.git = git;
        this.root = root;
    }

    /** Opens the repository containing {@code folder}. */
    public static GitRepository open(Path folder) {
        return open("git", folder);
    }

    static GitRepository open(String git, Path folder) {
        Path absolute = folder.toAbsolutePath().normalize();
        if (!Files.isDirectory(absolute)) {
            throw new GitException("Not a folder: " + absolute);
        }
        ProcessResult result = run(git, absolute, List.of("rev-parse", "--show-toplevel"));
        if (!result.succeeded()) {
            throw new GitException(absolute + " is not inside a git repository");
        }
        return new GitRepository(git, Path.of(result.stdout().strip()));
    }

    /** Top-level folder of the working tree. */
    public Path root() {
        return root;
    }

    /** The {@code .git} folder shared by all worktrees of this repository. */
    public Path commonGitDir() {
        return Path.of(check(List.of("rev-parse", "--path-format=absolute", "--git-common-dir")).strip());
    }

    /** {@code git status --porcelain} lines, including untracked (but not ignored) files. Empty when clean. */
    public List<String> uncommittedChanges() {
        return check(List.of("status", "--porcelain=v1", "--untracked-files=all")).lines()
                .filter(line -> !line.isBlank())
                .toList();
    }

    /** The folders of this repository's worktrees ({@code git worktree list}), the main one included. */
    public List<Path> worktrees() {
        return check(List.of("worktree", "list", "--porcelain")).lines()
                .filter(line -> line.startsWith("worktree "))
                .map(line -> Path.of(line.substring("worktree ".length())))
                .toList();
    }

    public boolean branchExists(String branch) {
        ProcessResult result = git(List.of("rev-parse", "--verify", "--quiet", "refs/heads/" + branch));
        return result.succeeded();
    }

    /** Full hash of HEAD. Fails in a repository without commits. */
    public String head() {
        ProcessResult result = git(List.of("rev-parse", "--verify", "HEAD"));
        if (!result.succeeded()) {
            throw new GitException(root + " has no commits yet");
        }
        return result.stdout().strip();
    }

    /** Name of the checked-out branch, or {@code null} when HEAD is detached. */
    public String currentBranch() {
        ProcessResult result = git(List.of("symbolic-ref", "--quiet", "--short", "HEAD"));
        return result.succeeded() ? result.stdout().strip() : null;
    }

    /**
     * Clones this repository into {@code folder} (which must not exist) and checks out this repository's HEAD
     * commit, detached. Only committed files are in the clone; this repository is not changed.
     */
    public GitRepository cloneHeadTo(Path folder) {
        Path target = folder.toAbsolutePath().normalize();
        String commit = head();
        ProcessResult clone = run(git, target.getParent(), List.of(
                "clone", "--quiet", "--no-checkout", "--no-hardlinks", root.toString(), target.toString()));
        if (!clone.succeeded()) {
            throw new GitException("git clone of " + root + " failed:\n" + clone.stderr().strip());
        }
        GitRepository copy = new GitRepository(git, target);
        copy.check(withoutLfsDownload(List.of("checkout", "--quiet", "--detach", commit)));
        return copy;
    }

    /** Push URL given to {@code origin} in an upgrade clone, so nothing can ever be pushed from it. */
    public static final String NO_PUSH = "no-push";

    /**
     * Clones this repository into {@code folder} (which must not exist; its parent is created) for an upgrade:
     * {@code origin} is this repository, with push URL {@value #NO_PUSH}, and {@code branch} is created at this
     * repository's HEAD commit and checked out. Only committed files are in the clone; this repository is not
     * changed. The clone has a real {@code .git} folder, so tools in the build that read git (e.g. an old JGit in
     * git-commit-id-maven-plugin, which can't read a worktree's packed objects) work as in a normal checkout.
     */
    public GitRepository cloneForUpgrade(Path folder, String branch) {
        Path target = folder.toAbsolutePath().normalize();
        String commit = head();
        try {
            Files.createDirectories(target.getParent());
        } catch (IOException e) {
            throw new GitException("Could not create " + target.getParent() + ": " + e.getMessage());
        }
        ProcessResult clone = run(git, target.getParent(), List.of(
                "clone", "--quiet", "--local", "--no-checkout", root.toString(), target.toString()));
        if (!clone.succeeded()) {
            throw new GitException("git clone of " + root + " failed:\n" + clone.stderr().strip());
        }
        GitRepository copy = new GitRepository(git, target);
        copy.check(List.of("remote", "set-url", "--push", "origin", NO_PUSH));
        copy.check(withoutLfsDownload(List.of("checkout", "--quiet", "-b", branch, commit)));
        return copy;
    }

    /**
     * Git LFS's own "skip smudge" settings ({@code git lfs install --skip-smudge}): a clone's checkout leaves LFS
     * pointer files instead of downloading, and {@link #checkOutSubmodulesAndLfs} fills them in from the user's
     * repository. Harmless without LFS: the filter only runs for paths marked {@code filter=lfs}.
     */
    private static List<String> withoutLfsDownload(List<String> args) {
        List<String> all = new ArrayList<>(List.of(
                "-c", "filter.lfs.smudge=git-lfs smudge --skip -- %f",
                "-c", "filter.lfs.process=git-lfs filter-process --skip",
                "-c", "filter.lfs.required=false"));
        all.addAll(args);
        return all;
    }

    /**
     * Completes a clone of {@code source} (see {@link #cloneForUpgrade}, {@link #cloneHeadTo}): checks out its git
     * submodules, using the ones checked out in {@code source} where there are some, and fills in its Git LFS files
     * from {@code source}'s LFS store, without network access. Does nothing for a repository with neither.
     *
     * @throws GitException with what to do, when that fails: e.g. git-lfs isn't installed, or LFS files are missing
     *                      from {@code source}'s store
     */
    public void checkOutSubmodulesAndLfs(GitRepository source) {
        if (Files.isRegularFile(root.resolve(".gitmodules"))) {
            checkOutSubmodules(source);
        }
        if (usesLfs()) {
            checkOutLfsFiles(source);
        }
    }

    private void checkOutSubmodules(GitRepository source) {
        String hint = "\nCheck that `git submodule update --init --recursive` works in " + source.root()
                + ", then run Ferryman again.";
        ProcessResult init = git(List.of("submodule", "init"));
        if (!init.succeeded()) {
            throw new GitException("The repository has git submodules, and Ferryman couldn't set them up in its "
                    + "clone:\n" + init.stderr().strip() + hint);
        }
        ProcessResult paths = git(List.of("config", "--file", ".gitmodules", "--get-regexp", "^submodule\\..*\\.path$"));
        for (String line : paths.stdout().lines().toList()) {
            int space = line.indexOf(' ');
            if (space < 0) {
                continue;
            }
            String key = line.substring(0, space);
            String name = key.substring("submodule.".length(), key.length() - ".path".length());
            Path checkedOut = source.root().resolve(line.substring(space + 1).strip());
            if (Files.exists(checkedOut.resolve(".git"))) {
                // Clone from the user's own checkout: no network, and the same commits they have.
                check(List.of("config", "submodule." + name + ".url", checkedOut.toString()));
            }
        }
        ProcessResult update = git(withoutLfsDownload(List.of(
                "-c", "protocol.file.allow=always", "submodule", "update", "--init", "--recursive", "--quiet")));
        if (!update.succeeded()) {
            throw new GitException("The repository has git submodules, and Ferryman couldn't check them out in its "
                    + "clone:\n" + update.stderr().strip() + hint);
        }
    }

    /** Whether a {@code .gitattributes} file at HEAD sends files through Git LFS. */
    boolean usesLfs() {
        return git(List.of("grep", "--quiet", "-e", "filter=lfs", "HEAD", "--", ":(glob)**/.gitattributes"))
                .exitCode() == 0;
    }

    private void checkOutLfsFiles(GitRepository source) {
        String pull = "Run `git lfs pull` in " + source.root() + ", then run Ferryman again.";
        if (!git(List.of("lfs", "version")).succeeded()) {
            throw new GitException("The repository uses Git LFS, but git-lfs isn't installed. Install it "
                    + "(https://git-lfs.com), then run Ferryman again.");
        }
        Path store = source.commonGitDir().resolve("lfs").resolve("objects");
        if (Files.isDirectory(store)) {
            linkTree(store, commonGitDir().resolve("lfs").resolve("objects"));
        }
        ProcessResult checkout = git(List.of("lfs", "checkout"));
        if (!checkout.succeeded()) {
            throw new GitException("The repository uses Git LFS, and `git lfs checkout` failed in Ferryman's clone:\n"
                    + checkout.stderr().strip() + "\n" + pull);
        }
        List<String> missing = check(List.of("lfs", "ls-files")).lines()
                .map(String::strip)
                .filter(line -> line.matches("\\S+ - .+"))
                .map(line -> line.substring(line.indexOf(" - ") + 3))
                .toList();
        if (!missing.isEmpty()) {
            throw new GitException(missing.size() + " Git LFS file(s) aren't in " + source.root() + "'s LFS store"
                    + " (e.g. " + missing.get(0) + "). " + pull);
        }
    }

    /** Hard-links every file under {@code from} into {@code to} (copies where it can't link). */
    private static void linkTree(Path from, Path to) {
        try (Stream<Path> files = Files.walk(from)) {
            for (Path file : files.filter(Files::isRegularFile).toList()) {
                Path target = to.resolve(from.relativize(file).toString());
                if (Files.exists(target)) {
                    continue;
                }
                Files.createDirectories(target.getParent());
                try {
                    Files.createLink(target, file);
                } catch (IOException | UnsupportedOperationException e) {
                    Files.copy(file, target);
                }
            }
        } catch (IOException e) {
            throw new GitException("Could not copy the Git LFS files from " + from + ": " + e.getMessage());
        }
    }

    /** The URL of {@code origin}, if there is one. */
    public Optional<String> originUrl() {
        ProcessResult result = git(List.of("config", "--get", "remote.origin.url"));
        return result.succeeded() ? Optional.of(result.stdout().strip()) : Optional.empty();
    }

    /**
     * Brings {@code branch} from the repository at {@code from} into this one ({@code git fetch}), fast-forward
     * only: a branch someone changed here, or has checked out here, is left alone.
     *
     * @return empty on success, otherwise git's explanation
     */
    public Optional<String> fetchBranch(Path from, String branch) {
        ProcessResult result = git(List.of("fetch", "--quiet", "--no-tags", from.toString(),
                "refs/heads/" + branch + ":refs/heads/" + branch));
        return result.succeeded() ? Optional.empty() : Optional.of(result.stderr().strip());
    }

    /**
     * Creates {@code branch} at HEAD, checked out in a new worktree at {@code folder}. This repository's own
     * working tree and branch are left alone.
     */
    public GitRepository addWorktree(Path folder, String branch) {
        Path target = folder.toAbsolutePath().normalize();
        check(List.of("worktree", "add", "-b", branch, target.toString(), "HEAD"));
        return new GitRepository(git, target);
    }

    /**
     * Stages all changes except paths matching {@code excludedGlobs} (e.g. {@code **}{@code /target/**}) and
     * commits them.
     *
     * @return the new commit hash, or empty when there was nothing to commit
     */
    public Optional<String> commitAll(
            String message, String authorName, String authorEmail, List<String> excludedGlobs) {
        List<String> add = new ArrayList<>(List.of("add", "--all", "--", "."));
        excludedGlobs.forEach(glob -> add.add(":(exclude,glob)" + glob));
        check(add);
        if (git(List.of("diff", "--cached", "--quiet")).exitCode() == 0) {
            return Optional.empty();
        }
        List<String> commit = new ArrayList<>(List.of(
                "-c", "user.name=" + authorName,
                "-c", "user.email=" + authorEmail,
                "commit", "--no-verify", "--quiet", "--file=-"));
        ProcessResult result = run(git, root, prefixed(commit), message);
        if (!result.succeeded()) {
            throw new GitException("git commit failed:\n" + result.stderr().strip() + result.stdout().strip());
        }
        return Optional.of(head());
    }

    /**
     * Applies a unified diff to the working tree. Models often get hunk line counts wrong ({@code --recount}) and
     * sometimes send hunks without context lines ({@code --unidiff-zero}); every removed line must still match
     * the file exactly. With {@code checkOnly} nothing changes.
     *
     * @param directory prefix for the paths in the patch, relative to the repository root; empty for none
     * @return empty on success, otherwise git's explanation
     */
    public Optional<String> apply(String patch, String directory, boolean checkOnly) {
        List<String> args = new ArrayList<>(List.of("apply", "--recount", "--unidiff-zero", "--whitespace=nowarn"));
        if (checkOnly) {
            args.add("--check");
        }
        if (!directory.isEmpty()) {
            args.add("--directory=" + directory);
        }
        args.add("-");
        ProcessResult result = run(git, root, prefixed(args), patch);
        return result.succeeded() ? Optional.empty() : Optional.of(result.stderr().strip());
    }

    /** The content of {@code path} (relative to the repository root) at {@code revision}, or empty if it has none. */
    public Optional<String> show(String revision, String path) {
        ProcessResult result = git(List.of("show", revision + ":" + path));
        return result.succeeded() ? Optional.of(result.stdout()) : Optional.empty();
    }

    /** Throws away every change to tracked files ({@code git reset --hard HEAD}). */
    public void resetHard() {
        check(List.of("reset", "--hard", "--quiet", "HEAD"));
    }

    /** {@code git diff --numstat} between two commits. */
    public DiffStats diffStats(String from, String to) {
        return DiffStats.parseNumstat(check(List.of("diff", "--numstat", "--no-renames", from, to)));
    }

    private String check(List<String> args) {
        ProcessResult result = git(args);
        if (!result.succeeded()) {
            throw new GitException("git " + String.join(" ", args) + " failed:\n" + result.stderr().strip());
        }
        return result.stdout();
    }

    private ProcessResult git(List<String> args) {
        return run(git, root, prefixed(args), null);
    }

    private static ProcessResult run(String git, Path folder, List<String> args) {
        return run(git, folder, prefixed(args), null);
    }

    private static List<String> prefixed(List<String> args) {
        List<String> all = new ArrayList<>(List.of(
                "-c", "core.hooksPath=/dev/null",
                "-c", "commit.gpgSign=false",
                "-c", "core.quotePath=false"));
        all.addAll(args);
        return all;
    }

    private static ProcessResult run(String git, Path folder, List<String> prefixedArgs, String stdin) {
        List<String> command = new ArrayList<>();
        command.add(git);
        command.addAll(prefixedArgs);
        try {
            return ProcessRunner.run(
                    command, folder, stdin == null ? null : stdin.getBytes(StandardCharsets.UTF_8),
                    TIMEOUT, () -> {});
        } catch (ProcessException e) {
            throw new GitException("Could not run git. Is it installed and on the PATH?", e);
        }
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof GitRepository repo && repo.root.equals(root);
    }

    @Override
    public int hashCode() {
        return Objects.hash(root);
    }

    @Override
    public String toString() {
        return "GitRepository[" + root + "]";
    }
}
