package dev.ferryman.git;

import static dev.ferryman.git.TestRepos.git;
import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class BranchReturnTest {

    @TempDir
    Path tempDir;

    @Test
    void bringsTheBranchFromTheCloneIntoTheUsersRepository() throws IOException {
        Path folder = TestRepos.create(tempDir.resolve("app")).toRealPath();
        GitRepository home = GitRepository.open(folder);
        GitRepository clone = home.cloneForUpgrade(tempDir.resolve("work/run/app"), "ferryman/boot4");
        Files.writeString(clone.root().resolve("new.txt"), "x");
        String commit = clone.commitAll("Change", "Ferryman", "f@example.com", List.of()).orElseThrow();

        assertThat(BranchReturn.of(home, clone.root(), "ferryman/boot4").bringBack()).isEmpty();

        assertThat(git(folder, "rev-parse", "ferryman/boot4").strip()).isEqualTo(commit);
    }

    @Test
    void saysWhereTheBranchStillIsWhenItCannotBringItBack() throws IOException {
        Path folder = TestRepos.create(tempDir.resolve("app")).toRealPath();
        GitRepository home = GitRepository.open(folder);
        Path missing = tempDir.resolve("work/gone");

        assertThat(BranchReturn.of(home, missing, "ferryman/boot4").bringBack()).hasValueSatisfying(problem ->
                assertThat(problem).startsWith("Could not bring branch ferryman/boot4 back into " + folder
                        + " (it is still in " + missing + "): "));
    }

    @Test
    void noneDoesNothing() {
        assertThat(BranchReturn.none().bringBack()).isEmpty();
    }
}
