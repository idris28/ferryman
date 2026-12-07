package dev.ferryman.git;

import static dev.ferryman.git.TestRepos.git;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * {@link GitRepository#checkOutSubmodulesAndLfs} on real git. git-lfs is replaced by a fake (a wrapper around git
 * that answers {@code git lfs ...} itself), so the tests don't depend on it being installed.
 */
class SubmodulesAndLfsTest {

    @TempDir
    Path tempDir;

    private Path app;

    @BeforeEach
    void createRepo() throws IOException {
        app = TestRepos.create(tempDir.resolve("app")).toRealPath();
    }

    // --- submodules

    /** Adds {@code lib} as a submodule of {@code app}, cloned from a repository that is deleted afterwards. */
    private void addSubmoduleWhoseRemoteIsGone() throws IOException {
        Path lib = TestRepos.create(tempDir.resolve("lib-origin")).toRealPath();
        Files.writeString(lib.resolve("Lib.java"), "class Lib {}");
        git(lib, "add", "Lib.java");
        git(lib, "commit", "--quiet", "-m", "lib");
        git(app, "-c", "protocol.file.allow=always", "submodule", "add", "--quiet", lib.toString(), "lib");
        git(app, "commit", "--quiet", "-m", "Add lib");
        deleteTree(lib);
    }

    @Test
    void checksOutSubmodulesFromTheUsersOwnCheckoutWithoutTheirRemote() throws IOException {
        addSubmoduleWhoseRemoteIsGone();
        GitRepository home = GitRepository.open(app);
        GitRepository clone = home.cloneForUpgrade(tempDir.resolve("work/run/app"), "ferryman/boot4");

        clone.checkOutSubmodulesAndLfs(home);

        assertThat(clone.root().resolve("lib/Lib.java")).hasContent("class Lib {}");
        assertThat(git(clone.root(), "status", "--porcelain")).isEmpty();
    }

    @Test
    void stopsWithWhatToDoWhenASubmoduleCannotBeCheckedOut() throws IOException {
        addSubmoduleWhoseRemoteIsGone();
        git(app, "submodule", "deinit", "--quiet", "--force", "lib");
        GitRepository home = GitRepository.open(app);
        GitRepository clone = home.cloneForUpgrade(tempDir.resolve("work/run/app"), "ferryman/boot4");

        assertThatThrownBy(() -> clone.checkOutSubmodulesAndLfs(home))
                .isInstanceOf(GitException.class)
                .hasMessageStartingWith("The repository has git submodules, and Ferryman couldn't check them out in "
                        + "its clone:\n")
                .hasMessageEndingWith("Check that `git submodule update --init --recursive` works in " + app
                        + ", then run Ferryman again.");
    }

    @Test
    void aRepositoryWithoutSubmodulesOrLfsNeedsNothing() {
        GitRepository home = GitRepository.open(app);
        GitRepository clone = home.cloneForUpgrade(tempDir.resolve("work/run/app"), "ferryman/boot4");

        clone.checkOutSubmodulesAndLfs(home);

        assertThat(clone.usesLfs()).isFalse();
    }

    // --- Git LFS

    /**
     * A git that hands {@code lfs} commands to a fake: {@code lfs version} fails when {@code no-lfs} exists,
     * {@code lfs ls-files} prints the file {@code ls-files}, and every lfs command is logged in {@code lfs.log}.
     */
    private String fakeGit() throws IOException {
        Path dir = Files.createDirectories(tempDir.resolve("fake-git"));
        String realGit = which("git");
        Path script = dir.resolve("git");
        Files.writeString(script, """
                #!/bin/sh
                DIR='%s'
                lfs=0; for a in "$@"; do [ "$a" = lfs ] && lfs=1; done
                if [ $lfs = 0 ]; then exec '%s' "$@"; fi
                while [ "$1" != lfs ]; do shift; done; shift
                echo "$1" >> "$DIR/lfs.log"
                case "$1" in
                  version) [ -e "$DIR/no-lfs" ] && { echo "git: 'lfs' is not a git command." >&2; exit 1; }
                           echo "git-lfs/3.6.0 (fake)" ;;
                  checkout) exit 0 ;;
                  ls-files) cat "$DIR/ls-files" ;;
                esac
                """.formatted(dir, realGit));
        Files.setPosixFilePermissions(script, PosixFilePermissions.fromString("rwxr-xr-x"));
        return script.toString();
    }

    private static String which(String command) {
        return dev.ferryman.process.ProcessRunner.run(List.of("sh", "-c", "command -v " + command), null, null,
                java.time.Duration.ofSeconds(10), () -> {}).stdout().strip();
    }

    /** Marks *.bin as LFS, commits a pointer file and puts its object in the user's LFS store. */
    private void trackModelWithLfs() throws IOException {
        Files.writeString(app.resolve(".gitattributes"), "*.bin filter=lfs diff=lfs merge=lfs -text\n");
        Files.writeString(app.resolve("model.bin"), "version https://git-lfs.github.com/spec/v1\noid sha256:ab12\n"
                + "size 4\n");
        git(app, "add", ".gitattributes", "model.bin");
        git(app, "commit", "--quiet", "-m", "LFS");
        Path object = app.resolve(".git/lfs/objects/ab/12/ab12");
        Files.createDirectories(object.getParent());
        Files.writeString(object, "data");
    }

    @Test
    void fillsInLfsFilesFromTheUsersStore() throws IOException {
        trackModelWithLfs();
        String git = fakeGit();
        Files.writeString(tempDir.resolve("fake-git/ls-files"), "ab12 * model.bin\n");
        GitRepository home = GitRepository.open(git, app);
        GitRepository clone = home.cloneForUpgrade(tempDir.resolve("work/run/app"), "ferryman/boot4");

        clone.checkOutSubmodulesAndLfs(home);

        assertThat(clone.root().resolve(".git/lfs/objects/ab/12/ab12")).hasContent("data");
        assertThat(Files.readAllLines(tempDir.resolve("fake-git/lfs.log"))).containsExactly("version", "checkout",
                "ls-files");
    }

    @Test
    void stopsWhenGitLfsIsNotInstalled() throws IOException {
        trackModelWithLfs();
        String git = fakeGit();
        Files.writeString(tempDir.resolve("fake-git/no-lfs"), "");
        GitRepository home = GitRepository.open(git, app);
        GitRepository clone = home.cloneForUpgrade(tempDir.resolve("work/run/app"), "ferryman/boot4");

        assertThatThrownBy(() -> clone.checkOutSubmodulesAndLfs(home))
                .isInstanceOf(GitException.class)
                .hasMessage("The repository uses Git LFS, but git-lfs isn't installed. Install it "
                        + "(https://git-lfs.com), then run Ferryman again.");
    }

    @Test
    void stopsWhenLfsFilesAreMissingFromTheUsersStore() throws IOException {
        trackModelWithLfs();
        String git = fakeGit();
        Files.writeString(tempDir.resolve("fake-git/ls-files"), "ab12 - model.bin\ncd34 * other.bin\n");
        GitRepository home = GitRepository.open(git, app);
        GitRepository clone = home.cloneForUpgrade(tempDir.resolve("work/run/app"), "ferryman/boot4");

        assertThatThrownBy(() -> clone.checkOutSubmodulesAndLfs(home))
                .isInstanceOf(GitException.class)
                .hasMessage("1 Git LFS file(s) aren't in " + app + "'s LFS store (e.g. model.bin). Run "
                        + "`git lfs pull` in " + app + ", then run Ferryman again.");
    }

    private static void deleteTree(Path folder) throws IOException {
        try (var paths = Files.walk(folder)) {
            for (Path path : paths.sorted(java.util.Comparator.reverseOrder()).toList()) {
                Files.delete(path);
            }
        }
    }
}
