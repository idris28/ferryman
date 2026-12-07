package dev.ferryman.git;

import static dev.ferryman.git.TestRepos.git;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class TemporaryCloneTest {

    @TempDir
    Path tempDir;

    @Test
    void clonesTheLastCommitAndDeletesTheCloneWhenClosed() throws IOException {
        Path repo = TestRepos.create(tempDir.resolve("My Drive/app"));
        Files.writeString(repo.resolve("draft.txt"), "not committed");
        Files.writeString(repo.resolve("pom.xml"), "<project>changed</project>\n");
        Path parent = tempDir.resolve("clones");

        Path project;
        try (TemporaryClone clone = TemporaryClone.of(repo, parent)) {
            project = clone.project();
            assertThat(project.getFileName().toString()).isEqualTo("app");
            assertThat(project).startsWith(parent.toRealPath());
            assertThat(project.resolve("pom.xml")).hasContent("<project/>");
            assertThat(project.resolve("draft.txt")).doesNotExist();
            assertThat(git(project, "rev-parse", "HEAD")).isEqualTo(git(repo, "rev-parse", "HEAD"));
            Files.createDirectories(project.resolve("target/classes"));
        }

        assertThat(project).doesNotExist();
        assertThat(parent).isEmptyDirectory();
        assertThat(repo.resolve("pom.xml")).hasContent("<project>changed</project>");
        assertThat(repo.resolve("draft.txt")).exists();
        assertThat(repo.resolve("target")).doesNotExist();
    }

    @Test
    void theBaselineCloneHasTheSubmodulesToo() throws IOException {
        Path repo = TestRepos.create(tempDir.resolve("app")).toRealPath();
        Path lib = TestRepos.create(tempDir.resolve("lib")).toRealPath();
        TestRepos.git(repo, "-c", "protocol.file.allow=always", "submodule", "add", "--quiet", lib.toString(), "lib");
        TestRepos.git(repo, "commit", "--quiet", "-m", "Add lib");

        try (TemporaryClone clone = TemporaryClone.of(repo, tempDir.resolve("clones"))) {
            assertThat(clone.project().resolve("lib/pom.xml")).exists();
        }
    }

    @Test
    void keepsTheProjectsPlaceInsideTheRepository() throws IOException {
        Path repo = TestRepos.create(tempDir.resolve("mono"));
        Files.createDirectories(repo.resolve("services/api"));
        Files.writeString(repo.resolve("services/api/pom.xml"), "<project>api</project>\n");
        git(repo, "add", "--all");
        git(repo, "commit", "--quiet", "--message", "Add api");

        try (TemporaryClone clone = TemporaryClone.of(repo.resolve("services/api"), tempDir.resolve("clones"))) {
            assertThat(clone.project().resolve("pom.xml")).hasContent("<project>api</project>");
            assertThat(clone.project().getParent().getFileName().toString()).isEqualTo("services");
            assertThat(clone.leftOver()).isEmpty();
        }
    }

    @Test
    void clonesADetachedHead() throws IOException {
        Path repo = TestRepos.create(tempDir.resolve("app"));
        String first = git(repo, "rev-parse", "HEAD").strip();
        Files.writeString(repo.resolve("pom.xml"), "<project>second</project>\n");
        git(repo, "commit", "--quiet", "--all", "--message", "Second");
        git(repo, "checkout", "--quiet", "--detach", first);

        try (TemporaryClone clone = TemporaryClone.of(repo, tempDir.resolve("clones"))) {
            assertThat(clone.project().resolve("pom.xml")).hasContent("<project/>");
        }
    }

    @Test
    void refusesAFolderOutsideGitAndLeavesNothingBehind() throws IOException {
        Path plain = Files.createDirectories(tempDir.resolve("plain"));

        assertThatThrownBy(() -> TemporaryClone.of(plain, tempDir.resolve("clones")))
                .isInstanceOf(GitException.class)
                .hasMessageContaining("is not inside a git repository");
        assertThat(tempDir.resolve("clones")).doesNotExist();
    }
}
