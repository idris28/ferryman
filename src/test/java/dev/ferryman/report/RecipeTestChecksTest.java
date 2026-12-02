package dev.ferryman.report;

import static dev.ferryman.git.TestRepos.git;
import static org.assertj.core.api.Assertions.assertThat;

import dev.ferryman.git.DiffStats.FileChange;
import dev.ferryman.git.GitRepository;
import dev.ferryman.git.TestRepos;
import dev.ferryman.report.RecipeTestChecks.Check;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** TestGuard on a "recipe commit" made by hand on the security7 fixture. */
class RecipeTestChecksTest {

    private static final String TEST = "src/test/java/demo/SecurityRulesTest.java";
    private static final String OLD_IMPORT = "org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc";
    private static final String NEW_IMPORT = "org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc";

    @TempDir
    Path tempDir;

    private Path project;
    private GitRepository repo;
    private String base;

    private void setUp() throws IOException {
        project = TestRepos.fromFixture(Path.of("src/test/projects/security7"), tempDir.resolve("s7")).toRealPath();
        repo = GitRepository.open(project);
        base = repo.head();
    }

    private String recipeCommit(String from, String to) throws IOException {
        Path file = project.resolve(TEST);
        Files.writeString(file, Files.readString(file).replace(from, to));
        return repo.commitAll("recipe", "Ferryman", "ferryman@example.invalid", List.of()).orElseThrow();
    }

    private static List<FileChange> changed(String... files) {
        return java.util.Arrays.stream(files).map(file -> new FileChange(file, 1, 1, false)).toList();
    }

    @Test
    void anImportMoveLeavesTheAssertionsUnchanged() throws IOException {
        setUp();
        String commit = recipeCommit(OLD_IMPORT, NEW_IMPORT);

        List<Check> checks = RecipeTestChecks.of(repo, base, Optional.of(commit), changed("pom.xml", TEST));

        assertThat(checks).containsExactly(new Check(TEST, Check.Status.UNCHANGED, ""));
        assertThat(checks.get(0).describe()).isEqualTo("assertions unchanged (checked by TestGuard)");
    }

    @Test
    void aChangedExpectationIsReported() throws IOException {
        setUp();
        String commit = recipeCommit("status().isForbidden()", "status().isOk()");

        Check check = RecipeTestChecks.of(repo, base, Optional.of(commit), changed(TEST)).get(0);

        assertThat(check.status()).isEqualTo(Check.Status.CHANGED);
        assertThat(check.finding()).startsWith("removes or changes a check: ").contains("isForbidden");
        assertThat(check.describe()).startsWith("TestGuard: removes or changes a check: ");
    }

    @Test
    void addedDeletedAndUnparseableFilesAreSaidSo() throws IOException {
        setUp();
        Files.writeString(project.resolve("src/test/java/demo/NewTest.java"), "class NewTest {}");
        Files.writeString(project.resolve(TEST), "class SecurityRulesTest {");
        git(project, "rm", "-q", "src/main/java/demo/SecurityConfig.java");
        String commit = repo.commitAll("recipe", "Ferryman", "ferryman@example.invalid", List.of()).orElseThrow();

        List<Check> checks = RecipeTestChecks.of(repo, base, Optional.of(commit),
                changed("src/test/java/demo/NewTest.java", TEST, "src/main/java/demo/SecurityConfig.java"));

        assertThat(checks).containsExactly(
                new Check("src/test/java/demo/NewTest.java", Check.Status.CHANGED, "added by the recipe"),
                new Check(TEST, Check.Status.NOT_CHECKED, "can't be checked because it doesn't parse after the recipe"));
    }

    @Test
    void nothingToCheckWithoutARecipeCommit() throws IOException {
        setUp();

        assertThat(RecipeTestChecks.of(repo, base, Optional.empty(), changed(TEST))).isEmpty();
    }
}
