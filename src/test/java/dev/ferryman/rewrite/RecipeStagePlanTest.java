package dev.ferryman.rewrite;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.ferryman.git.GitRepository;
import dev.ferryman.git.TestRepos;
import java.io.IOException;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class RecipeStagePlanTest {

    @TempDir
    Path tempDir;

    @Test
    void requiresAProjectPathRelativeToTheRepository() throws IOException {
        GitRepository repo = GitRepository.open(TestRepos.create(tempDir.resolve("repo")));

        assertThatThrownBy(() -> new RecipeStagePlan(repo, Path.of("/abs"), tempDir.resolve("wt"), "b"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new RecipeStagePlan(repo, Path.of(""), null, "b"))
                .isInstanceOf(NullPointerException.class);
    }
}
