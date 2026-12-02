package dev.ferryman.bench;

import static dev.ferryman.git.TestRepos.git;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.ferryman.git.GitException;
import dev.ferryman.git.GitRepository;
import dev.ferryman.git.TestRepos;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Clones of a local "upstream" repository made from a fixture. */
class GitClonesTest {

    @TempDir
    Path tempDir;

    private Path origin;
    private String pinned;
    private String upgrade;
    private GitClones clones;

    @BeforeEach
    void setUp() throws IOException {
        origin = TestRepos.fromFixture(Path.of("src/test/projects/jackson3"), tempDir.resolve("origin")).toRealPath();
        pinned = GitRepository.open(origin).head();
        Files.writeString(origin.resolve("UPGRADED"), "boot 4\n");
        upgrade = GitRepository.open(origin).commitAll("Boot 4", "U", "u@example.invalid", List.of()).orElseThrow();
        clones = new GitClones("git", tempDir.resolve("cache"));
    }

    private BenchApp app(String module, String upstream) {
        return new BenchApp("demo", "file://" + origin, pinned, module, BenchApp.Size.SMALL, List.of(), upstream,
                false, "");
    }

    @Test
    void checksOutThePinnedCommitOnMainWithTheUpstreamCommitTagged() {
        Path project = clones.checkout(app("", upgrade), tempDir.resolve("work/full"));

        assertThat(project).isEqualTo(tempDir.resolve("work/full"));
        assertThat(git(project, "rev-parse", "HEAD").strip()).isEqualTo(pinned);
        assertThat(git(project, "branch", "--show-current").strip()).isEqualTo("main");
        assertThat(git(project, "status", "--porcelain")).isEmpty();
        assertThat(project.resolve("UPGRADED")).doesNotExist();
        assertThat(git(project, "rev-parse", GitClones.UPSTREAM_TAG + "^{commit}").strip()).isEqualTo(upgrade);
        assertThat(tempDir.resolve("cache/demo.git")).isDirectory();
    }

    @Test
    void reusesTheMirrorAndReturnsTheModuleFolder() {
        clones.checkout(app("", null), tempDir.resolve("work/a"));
        Path module = clones.checkout(app("src", null), tempDir.resolve("work/b"));

        assertThat(module).isEqualTo(tempDir.resolve("work/b/src"));
        assertThat(git(tempDir.resolve("work/b"), "tag", "--list").strip()).isEqualTo(GitClones.PINNED_TAG);
    }

    @Test
    void neverRunsTheAppsHooks() throws IOException {
        Path hook = origin.resolve(".git/hooks/post-checkout");
        Files.writeString(hook, "#!/bin/sh\ntouch \"" + tempDir.resolve("hook-ran") + "\"\n");
        hook.toFile().setExecutable(true);

        clones.checkout(app("", null), tempDir.resolve("work/c"));

        assertThat(tempDir.resolve("hook-ran")).doesNotExist();
    }

    @Test
    void failsClearlyForAMissingCommitOrAnExistingFolder() throws IOException {
        BenchApp missing = new BenchApp("demo", "file://" + origin, "0".repeat(40), "", BenchApp.Size.SMALL,
                List.of(), null, false, "");
        Files.createDirectories(tempDir.resolve("work/taken"));

        assertThatThrownBy(() -> clones.checkout(missing, tempDir.resolve("work/x"))).isInstanceOf(GitException.class)
                .hasMessageContaining("0000000000");
        assertThatThrownBy(() -> clones.checkout(app("", null), tempDir.resolve("work/taken")))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
