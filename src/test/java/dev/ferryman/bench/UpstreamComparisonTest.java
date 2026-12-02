package dev.ferryman.bench;

import static dev.ferryman.git.TestRepos.git;
import static org.assertj.core.api.Assertions.assertThat;

import dev.ferryman.git.GitRepository;
import dev.ferryman.git.TestRepos;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** An "upstream" upgrade and a "Ferryman" branch made by hand in a test repository. */
class UpstreamComparisonTest {

    @TempDir
    Path tempDir;

    @Test
    void comparesLinesAndFilesFromThePinnedCommit() throws IOException {
        Path project = TestRepos.fromFixture(Path.of("src/test/projects/jackson3"), tempDir.resolve("app")).toRealPath();
        GitRepository repo = GitRepository.open(project);
        String pinned = repo.head();

        git(project, "checkout", "-q", "-b", "upstream");
        replace(project.resolve("pom.xml"), "3.5.6", "4.0.0");
        Files.writeString(project.resolve("README.upgrade"), "Moved to Boot 4\n");
        String upstream = repo.commitAll("upstream", "U", "u@example.invalid", List.of()).orElseThrow();

        git(project, "checkout", "-q", "-b", "ferryman", pinned);
        replace(project.resolve("pom.xml"), "3.5.6", "4.2.0");
        replace(project.resolve("src/main/java/demo/JacksonConfig.java"), "package demo;", "package demo;\n");
        String ours = repo.commitAll("ferryman", "F", "f@example.invalid", List.of()).orElseThrow();

        UpstreamComparison comparison = UpstreamComparison.of(repo, pinned, ours, upstream);

        assertThat(comparison.upstreamCommit()).isEqualTo(upstream);
        assertThat(comparison.ferrymanFiles()).isEqualTo(2);
        assertThat(comparison.ferrymanAdded()).isEqualTo(2);
        assertThat(comparison.ferrymanDeleted()).isEqualTo(1);
        assertThat(comparison.upstreamFiles()).isEqualTo(2);
        assertThat(comparison.upstreamAdded()).isEqualTo(2);
        assertThat(comparison.bothFiles()).containsExactly("pom.xml");
        assertThat(comparison.ferrymanOnly()).containsExactly("src/main/java/demo/JacksonConfig.java");
        assertThat(comparison.upstreamOnly()).containsExactly("README.upgrade");
    }

    private static void replace(Path file, String from, String to) throws IOException {
        Files.writeString(file, Files.readString(file).replaceFirst(java.util.regex.Pattern.quote(from), to));
    }
}
