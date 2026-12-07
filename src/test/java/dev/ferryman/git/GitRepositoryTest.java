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

class GitRepositoryTest {

    @TempDir
    Path tempDir;

    private Path folder;
    private GitRepository repo;

    @BeforeEach
    void createRepo() throws IOException {
        folder = TestRepos.create(tempDir.resolve("My Drive/petclinic")).toRealPath();
        repo = GitRepository.open(folder);
    }

    @Test
    void listsItsWorktrees() {
        Path other = folder.resolveSibling("petclinic-ferryman");
        repo.addWorktree(other, "ferryman/boot4");

        assertThat(repo.worktrees()).containsExactly(folder, other);
    }

    @Test
    void clonesForAnUpgradeOnANewBranchThatCanNeverBePushed() {
        String head = repo.head();

        GitRepository clone = repo.cloneForUpgrade(tempDir.resolve("work/run-1/petclinic"), "ferryman/boot4");

        assertThat(clone.root().resolve(".git")).isDirectory();
        assertThat(clone.head()).isEqualTo(head);
        assertThat(clone.currentBranch()).isEqualTo("ferryman/boot4");
        assertThat(clone.originUrl()).contains(folder.toString());
        assertThat(git(clone.root(), "remote", "get-url", "--push", "origin").strip()).isEqualTo(GitRepository.NO_PUSH);
        assertThat(TestRepos.gitResult(clone.root(), "push", "origin", "ferryman/boot4").succeeded()).isFalse();
        // The user's repository has no new branch until it is brought back.
        assertThat(repo.branchExists("ferryman/boot4")).isFalse();
        assertThat(repo.currentBranch()).isEqualTo("main");
    }

    @Test
    void bringsABranchBackFastForwardOnly() throws IOException {
        GitRepository clone = repo.cloneForUpgrade(tempDir.resolve("work/run-1/petclinic"), "ferryman/boot4");
        Files.writeString(clone.root().resolve("upgraded.txt"), "x");
        String commit = clone.commitAll("Upgrade", "Ferryman", "f@example.com", List.of()).orElseThrow();

        assertThat(repo.fetchBranch(clone.root(), "ferryman/boot4")).isEmpty();
        assertThat(git(folder, "rev-parse", "ferryman/boot4").strip()).isEqualTo(commit);
        assertThat(folder.resolve("upgraded.txt")).doesNotExist();

        // Someone committed on the branch in the user's repository: it is left alone.
        git(folder, "checkout", "--quiet", "ferryman/boot4");
        Files.writeString(folder.resolve("mine.txt"), "mine");
        git(folder, "add", "mine.txt");
        git(folder, "commit", "--quiet", "-m", "mine");
        String mine = git(folder, "rev-parse", "HEAD").strip();
        Files.writeString(clone.root().resolve("upgraded.txt"), "y");
        clone.commitAll("More", "Ferryman", "f@example.com", List.of());

        assertThat(repo.fetchBranch(clone.root(), "ferryman/boot4")).isPresent();
        assertThat(git(folder, "rev-parse", "ferryman/boot4").strip()).isEqualTo(mine);
    }

    @Test
    void aRepositoryWithoutOriginHasNoOriginUrl() {
        assertThat(repo.originUrl()).isEmpty();
    }

    @Test
    void opensFromASubfolder() throws IOException {
        Path sub = Files.createDirectories(folder.resolve("src/main"));

        assertThat(GitRepository.open(sub).root()).isEqualTo(folder);
    }

    @Test
    void refusesAFolderOutsideGit() throws IOException {
        Path plain = Files.createDirectories(tempDir.resolve("plain"));

        assertThatThrownBy(() -> GitRepository.open(plain))
                .isInstanceOf(GitException.class)
                .hasMessageContaining("is not inside a git repository");
    }

    @Test
    void reportsAMissingGit() {
        assertThatThrownBy(() -> GitRepository.open(tempDir.resolve("no-git").toString(), folder))
                .isInstanceOf(GitException.class)
                .hasMessageContaining("Is it installed");
    }

    @Test
    void cleanTreeHasNoUncommittedChanges() {
        assertThat(repo.uncommittedChanges()).isEmpty();
    }

    @Test
    void reportsModifiedAndUntrackedFilesButNotIgnoredOnes() throws IOException {
        Files.writeString(folder.resolve("pom.xml"), "<project>changed</project>\n");
        Files.createDirectories(folder.resolve("notes"));
        Files.writeString(folder.resolve("notes/todo.txt"), "x");
        Files.createDirectories(folder.resolve("target"));
        Files.writeString(folder.resolve("target/app.jar"), "x");

        assertThat(repo.uncommittedChanges()).containsExactly(" M pom.xml", "?? notes/todo.txt");
    }

    @Test
    void knowsWhichBranchesExist() {
        git(folder, "branch", "ferryman/boot4");

        assertThat(repo.branchExists("ferryman/boot4")).isTrue();
        assertThat(repo.branchExists("ferryman/other")).isFalse();
        assertThat(repo.currentBranch()).isEqualTo("main");
    }

    @Test
    void currentBranchIsNullWhenDetached() {
        git(folder, "checkout", "--quiet", "--detach");

        assertThat(repo.currentBranch()).isNull();
    }

    @Test
    void headFailsInARepositoryWithoutCommits() throws IOException {
        Path empty = Files.createDirectories(tempDir.resolve("empty"));
        git(empty, "init", "--quiet");

        assertThatThrownBy(() -> GitRepository.open(empty).head())
                .isInstanceOf(GitException.class)
                .hasMessageContaining("no commits");
    }

    @Test
    void addsAWorktreeWithoutTouchingTheOriginalCheckout() throws IOException {
        String head = repo.head();
        Path workFolder = tempDir.resolve("My Drive/petclinic-ferryman");

        GitRepository worktree = repo.addWorktree(workFolder, "ferryman/boot4");

        assertThat(worktree.root()).isEqualTo(workFolder.toAbsolutePath().normalize());
        assertThat(worktree.currentBranch()).isEqualTo("ferryman/boot4");
        assertThat(worktree.head()).isEqualTo(head);
        assertThat(worktree.root().resolve("pom.xml")).exists();
        assertThat(repo.currentBranch()).isEqualTo("main");
        assertThat(repo.uncommittedChanges()).isEmpty();
        assertThat(GitRepository.open(worktree.root()).commonGitDir()).isEqualTo(repo.commonGitDir());
        assertThat(repo.commonGitDir()).isEqualTo(folder.resolve(".git"));
    }

    @Test
    void commitsEverythingAsTheGivenAuthorWithoutRunningHooks() throws IOException {
        Path hook = folder.resolve(".git/hooks/pre-commit");
        Files.writeString(hook, "#!/bin/sh\ntouch \"$(git rev-parse --show-toplevel)/hook-ran\"\nexit 1\n");
        Files.setPosixFilePermissions(hook, PosixFilePermissions.fromString("rwxr-xr-x"));
        String before = repo.head();
        Files.writeString(folder.resolve("pom.xml"), "<project>\n  <version>4.2.0</version>\n</project>\n");
        Files.writeString(folder.resolve("NEW.md"), "new\n");

        String commit = repo.commitAll(
                        "Stage 1: OpenRewrite recipe\n\nDetails.", "Ferryman", "ferryman@example.com", List.of())
                .orElseThrow();

        assertThat(commit).isEqualTo(repo.head()).isNotEqualTo(before);
        assertThat(git(folder, "log", "-1", "--format=%an <%ae>|%s|%b").strip())
                .isEqualTo("Ferryman <ferryman@example.com>|Stage 1: OpenRewrite recipe|Details.");
        assertThat(folder.resolve("hook-ran")).doesNotExist();
        assertThat(repo.uncommittedChanges()).isEmpty();
    }

    @Test
    void leavesExcludedPathsOutOfTheCommit() throws IOException {
        // A project that forgot to ignore target/: build output must not be committed.
        Files.writeString(folder.resolve(".gitignore"), "");
        Files.createDirectories(folder.resolve("core/target/classes"));
        Files.writeString(folder.resolve("core/target/classes/App.class"), "x");
        Files.writeString(folder.resolve("pom.xml"), "<project>changed</project>\n");

        String commit = repo.commitAll("change", "Ferryman", "ferryman@example.com", List.of("**/target/**"))
                .orElseThrow();

        assertThat(git(folder, "show", "--name-only", "--format=", commit).lines())
                .containsExactlyInAnyOrder(".gitignore", "pom.xml");
        assertThat(repo.uncommittedChanges()).containsExactly("?? core/target/classes/App.class");
    }

    @Test
    void commitsNothingWhenNothingChanged() {
        String before = repo.head();

        assertThat(repo.commitAll("nothing", "Ferryman", "ferryman@example.com", List.of())).isEmpty();
        assertThat(repo.head()).isEqualTo(before);
    }

    @Test
    void checksAndAppliesAPatchAndResetsIt() throws IOException {
        String patch = """
                --- a/pom.xml
                +++ b/pom.xml
                @@ -1,1 +1,1 @@
                -<project/>
                +<project>changed</project>
                """;

        assertThat(repo.apply(patch, "", true)).isEmpty();
        assertThat(Files.readString(folder.resolve("pom.xml"))).isEqualTo("<project/>\n");

        assertThat(repo.apply(patch, "", false)).isEmpty();
        assertThat(Files.readString(folder.resolve("pom.xml"))).isEqualTo("<project>changed</project>\n");

        repo.resetHard();
        assertThat(Files.readString(folder.resolve("pom.xml"))).isEqualTo("<project/>\n");
    }

    @Test
    void explainsAPatchThatDoesNotApply() {
        String patch = "--- a/pom.xml\n+++ b/pom.xml\n@@ -1,1 +1,1 @@\n-<something else/>\n+<project/>\n";

        assertThat(repo.apply(patch, "", true)).hasValueSatisfying(reason -> assertThat(reason).contains("patch failed"));
    }

    @Test
    void appliesInsideASubfolder() throws IOException {
        Path module = Files.createDirectories(folder.resolve("services/api"));
        Files.writeString(module.resolve("pom.xml"), "<project/>\n");
        git(folder, "add", "--all");
        git(folder, "commit", "--quiet", "-m", "api");
        String patch = "--- a/pom.xml\n+++ b/pom.xml\n@@ -1,1 +1,1 @@\n-<project/>\n+<project>api</project>\n";

        assertThat(repo.apply(patch, "services/api", false)).isEmpty();

        assertThat(Files.readString(module.resolve("pom.xml"))).isEqualTo("<project>api</project>\n");
        assertThat(Files.readString(folder.resolve("pom.xml"))).isEqualTo("<project/>\n");
    }

    @Test
    void reportsDiffStatsBetweenCommits() throws IOException {
        String before = repo.head();
        Files.writeString(folder.resolve("pom.xml"), "<project>\n  <version>4.2.0</version>\n</project>\n");
        Files.writeString(folder.resolve("NEW.md"), "a\nb\n");
        String after = repo.commitAll("change", "Ferryman", "ferryman@example.com", List.of()).orElseThrow();

        DiffStats stats = repo.diffStats(before, after);

        assertThat(stats.files()).containsExactly(
                new DiffStats.FileChange("NEW.md", 2, 0, false),
                new DiffStats.FileChange("pom.xml", 3, 1, false));
        assertThat(stats.summary()).isEqualTo("2 files changed, +5 -1");
    }
}
