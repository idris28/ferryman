package dev.ferryman.git;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class DiffStatsTest {

    private static String load(String name) throws IOException {
        try (InputStream in = DiffStatsTest.class.getResourceAsStream("/stage1-output/" + name)) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    @Test
    void parsesTheParentBumpOfTheRecordedStage() throws IOException {
        DiffStats stats = DiffStats.parseNumstat(load("numstat-parent-bump.txt"));

        assertThat(stats.files()).containsExactly(new DiffStats.FileChange("pom.xml", 1, 1, false));
        assertThat(stats.summary()).isEqualTo("1 file changed, +1 -1");
    }

    @Test
    void parsesAManyFileDiff() throws IOException {
        // Real output of: git diff --numstat --no-renames e3caa89 2c3f122 (this repository, step 2).
        DiffStats stats = DiffStats.parseNumstat(load("numstat-step2.txt"));

        assertThat(stats.filesChanged()).isEqualTo(51);
        assertThat(stats.files()).contains(
                new DiffStats.FileChange("sandbox/Dockerfile", 21, 0, false),
                new DiffStats.FileChange("src/main/java/dev/ferryman/Ferryman.java", 7, 1, false));
        assertThat(stats.insertions()).isEqualTo(2354);
        assertThat(stats.deletions()).isEqualTo(1);
        assertThat(stats.summary()).isEqualTo("51 files changed, +2354 -1");
    }

    @Test
    void handlesBinaryFilesAndPathsWithSpaces() {
        // Format of git's numstat for a binary file, and a path with spaces (core.quotePath=false).
        DiffStats stats = DiffStats.parseNumstat("-\t-\tsrc/main/resources/logo.png\n3\t0\tdocs/My Notes.md\n");

        assertThat(stats.files()).containsExactly(
                new DiffStats.FileChange("src/main/resources/logo.png", 0, 0, true),
                new DiffStats.FileChange("docs/My Notes.md", 3, 0, false));
    }

    @Test
    void emptyOutputMeansNoChanges() {
        DiffStats stats = DiffStats.parseNumstat("");

        assertThat(stats.isEmpty()).isTrue();
        assertThat(stats.summary()).isEqualTo("0 files changed, +0 -0");
    }

    @Test
    void rejectsLinesThatAreNotNumstat() {
        assertThatThrownBy(() -> DiffStats.parseNumstat("pom.xml | 2 +-"))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
