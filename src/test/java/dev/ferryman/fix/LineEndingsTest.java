package dev.ferryman.fix;

import static org.assertj.core.api.Assertions.assertThat;

import dev.ferryman.git.GitRepository;
import dev.ferryman.git.TestRepos;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** basta's CRLF files and the model's patches for them from the first bench run (see src/test/resources/crlf/). */
class LineEndingsTest {

    private static final String MODEL_ENTITY = "src/main/java/no/nav/aura/basta/rest/dataobjects/ModelEntityDO.java";
    private static final String VALIDATION = "src/main/java/no/nav/aura/basta/util/ValidationHelper.java";

    @TempDir
    Path tempDir;

    private static String resource(String name) throws IOException {
        try (InputStream in = LineEndingsTest.class.getResourceAsStream("/crlf/" + name)) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    /** A repository holding the file as the recipe left it. */
    private GitRepository repoWith(String path, String content) throws IOException {
        Path root = TestRepos.create(tempDir.resolve("repo"));
        Files.createDirectories(root.resolve(path).getParent());
        Files.writeString(root.resolve(path), content);
        GitRepository repo = GitRepository.open(root);
        repo.commitAll("basta file", "T", "t@example.invalid", List.of());
        return repo;
    }

    private static String adapt(GitRepository repo, String patch) {
        return LineEndings.adapt(PatchRules.normalize(patch), file -> {
            try {
                return Optional.of(Files.readString(repo.root().resolve(file)));
            } catch (IOException e) {
                return Optional.empty();
            }
        });
    }

    @Test
    void aCrlfFileTakesThePatchAndStaysCrlf() throws IOException {
        String original = resource("ModelEntityDO.java");
        GitRepository repo = repoWith(MODEL_ENTITY, original);
        String patch = PatchRules.normalize(resource("ModelEntityDO.attempt.diff"));

        assertThat(repo.apply(patch, "", true)).as("the recorded patch fails as the model wrote it").isPresent();
        String adapted = adapt(repo, patch);
        assertThat(repo.apply(adapted, "", true)).isEmpty();
        repo.apply(adapted, "", false);

        String patched = Files.readString(repo.root().resolve(MODEL_ENTITY));
        assertThat(patched).doesNotContain("com.sun.xml.txw2.annotation.XmlElement");
        assertThat(patched.replace("\r\n", "")).doesNotContain("\n");
    }

    @Test
    void aMixedFileKeepsEachLinesEnding() throws IOException {
        String original = resource("ValidationHelper.java");
        GitRepository repo = repoWith(VALIDATION, original);
        String adapted = adapt(repo, resource("ValidationHelper.attempt.diff"));

        assertThat(repo.apply(adapted, "", true)).isEmpty();
        repo.apply(adapted, "", false);

        List<LineEndings.Line> before = LineEndings.lines(original);
        List<LineEndings.Line> after = LineEndings.lines(Files.readString(repo.root().resolve(VALIDATION)));
        assertThat(after.stream().filter(line -> line.text().contains("InputFormat")).findFirst())
                .as("added import").isPresent();
        // Lines the patch didn't touch keep their ending.
        for (LineEndings.Line line : before) {
            if (line.text().startsWith("    public ") || line.text().startsWith("    private ")) {
                assertThat(after).as(line.text()).contains(line);
            }
        }
    }

    @Test
    void leavesLfFilesAndUnknownFilesAlone() {
        String patch = "--- a/A.java\n+++ b/A.java\n@@ -1,2 +1,2 @@\n a\n-b\n+c\n";

        assertThat(LineEndings.adapt(patch, file -> Optional.of("a\nb\n"))).isEqualTo(patch);
        assertThat(LineEndings.adapt(patch, file -> Optional.empty())).isEqualTo(patch);
    }

    @Test
    void addedLinesTakeTheEndingOfTheLineBeforeThem() {
        String patch = "--- a/A.java\n+++ b/A.java\n@@ -1,2 +1,3 @@\n a\n+new\n b\n";

        assertThat(LineEndings.adapt(patch, file -> Optional.of("a\r\nb\n")))
                .isEqualTo("--- a/A.java\n+++ b/A.java\n@@ -1,2 +1,3 @@\n a\r\n+new\r\n b\n");
    }

    @Test
    void findsTheHunkNearestToItsLineNumber() {
        List<LineEndings.Line> file = LineEndings.lines("x\ny\nx\ny\n");

        assertThat(LineEndings.find(List.of("x", "y"), file, 2)).isEqualTo(2);
        assertThat(LineEndings.find(List.of("x", "y"), file, 0)).isZero();
        assertThat(LineEndings.find(List.of("z"), file, 0)).isEqualTo(-1);
    }
}
