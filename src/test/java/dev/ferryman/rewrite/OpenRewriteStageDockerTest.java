package dev.ferryman.rewrite;

import static dev.ferryman.git.TestRepos.git;
import static org.assertj.core.api.Assertions.assertThat;

import dev.ferryman.git.TestRepos;
import dev.ferryman.maven.PomParent;
import dev.ferryman.sandbox.SandboxConfig;
import dev.ferryman.sandbox.SandboxResult;
import dev.ferryman.sandbox.SandboxRunner;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Runs stage 1 for real on the Spring Boot 3.5 fixture, which also carries a Gradle build like petclinic does.
 * Excluded by default; run with {@code mvn test -Dgroups=docker}.
 */
@Tag("docker")
class OpenRewriteStageDockerTest {

    private static final String GRADLE_WRAPPER = """
            distributionBase=GRADLE_USER_HOME
            distributionPath=wrapper/dists
            distributionUrl=https\\://services.gradle.org/distributions/gradle-8.14.3-bin.zip
            zipStoreBase=GRADLE_USER_HOME
            zipStorePath=wrapper/dists
            """;

    private static final String BUILD_GRADLE = """
            plugins {
                id 'java'
                id 'org.springframework.boot' version '3.5.6'
                id 'io.spring.dependency-management' version '1.1.7'
            }
            """;

    @TempDir
    Path tempDir;

    @Test
    void upgradesTheSpringBootFixtureTo42OnANewBranch() throws IOException {
        Path project = TestRepos.fromFixture(
                Path.of("src/test/projects/spring-boot-green"), tempDir.resolve("My Drive/demo")).toRealPath();
        Files.createDirectories(project.resolve("gradle/wrapper"));
        Files.writeString(project.resolve("gradle/wrapper/gradle-wrapper.properties"), GRADLE_WRAPPER);
        Files.writeString(project.resolve("build.gradle"), BUILD_GRADLE);
        git(project, "add", "--all");
        git(project, "commit", "--quiet", "-m", "Add Gradle build");
        String originalHead = git(project, "rev-parse", "HEAD").strip();

        OpenRewriteStage stage = new OpenRewriteStage(new SandboxRunner(SandboxConfig.defaults()), tempDir.resolve("work"));
        RecipeStageResult result = stage.run(stage.prepare(project), Duration.ofMinutes(15));

        assertThat(result.succeeded()).as(String.join("\n", result.log()) + "\n" + result.failedOutput()).isTrue();
        Path worktree = result.workFolder();
        assertThat(PomParent.read(worktree.resolve("pom.xml"))).map(PomParent::version).contains("4.2.0");
        assertThat(result.commit()).isPresent();
        assertThat(result.diff().files()).extracting(f -> f.path()).contains("pom.xml");
        assertThat(result.diff().files()).extracting(f -> f.path())
                .noneMatch(path -> path.contains("gradle") || path.contains("target/"));
        assertThat(Files.readString(worktree.resolve("gradle/wrapper/gradle-wrapper.properties")))
                .isEqualTo(GRADLE_WRAPPER);
        assertThat(git(worktree, "log", "-1", "--format=%s").strip()).isEqualTo("Stage 1: OpenRewrite recipe");

        assertThat(git(project, "rev-parse", "HEAD").strip()).isEqualTo(originalHead);
        assertThat(git(project, "status", "--porcelain")).isEmpty();
        assertThat(PomParent.read(project.resolve("pom.xml"))).map(PomParent::version).contains("3.5.6");
    }

    /**
     * digital-twin-registry (v0.2 heldout run): git-commit-id-maven-plugin 5.0.0 can't read a git worktree's packed
     * objects, so stage 1 failed before the recipe ran. Ferryman's clone has a real .git folder.
     */
    @Test
    void runsTheRecipeOnAProjectWhoseBuildReadsGitWithAnOldJGit() throws IOException {
        Path project = TestRepos.fromFixture(
                Path.of("src/test/projects/git-commit-id"), tempDir.resolve("git-commit-id")).toRealPath();
        git(project, "gc", "--quiet"); // packed objects, as in any real clone
        SandboxRunner sandbox = new SandboxRunner(SandboxConfig.defaults());

        // How earlier versions worked: a worktree, with the main .git folder mounted. The plugin fails there.
        Path worktree = tempDir.resolve("git-commit-id-old");
        git(project, "worktree", "add", "--quiet", "-b", "old-worktree", worktree.toString(), "HEAD");
        SandboxResult old = sandbox.run(worktree, List.of(project.resolve(".git")),
                List.of("mvn", "-B", "-ntp", "initialize"), Duration.ofMinutes(10));
        assertThat(old.succeeded()).isFalse();
        assertThat(old.stdout()).contains("Could not get HEAD Ref");
        git(project, "worktree", "remove", "--force", worktree.toString());
        git(project, "branch", "-D", "old-worktree");

        OpenRewriteStage stage = new OpenRewriteStage(sandbox, tempDir.resolve("work"));
        RecipeStageResult result = stage.run(stage.prepare(project), Duration.ofMinutes(15));

        assertThat(result.succeeded()).as(String.join("\n", result.log()) + "\n" + result.failedOutput()).isTrue();
        assertThat(result.log()).anySatisfy(line -> assertThat(line).startsWith("Recipe "));
        assertThat(PomParent.read(result.workFolder().resolve("pom.xml"))).map(PomParent::version).contains("4.2.0");
        assertThat(git(project, "rev-parse", "ferryman/boot4").strip()).isEqualTo(result.commit().orElseThrow());
    }

    @Test
    void formatsWhatTheRecipeRewroteInStage1b() throws IOException {
        // Like petclinic: the recipe renames @SpringBootTest properties, moves TestRestTemplate and adds an
        // annotation, and its rewritten annotation no longer matches spring-javaformat.
        Path project = TestRepos.fromFixture(
                Path.of("src/test/projects/formatting-recipe"), tempDir.resolve("fmt")).toRealPath();

        OpenRewriteStage stage = new OpenRewriteStage(new SandboxRunner(SandboxConfig.defaults()), tempDir.resolve("work"));
        RecipeStageResult result = stage.run(stage.prepare(project), Duration.ofMinutes(15));

        assertThat(result.succeeded()).as(String.join("\n", result.log())).isTrue();
        Path worktree = result.workFolder();
        assertThat(git(worktree, "log", "--format=%s", "-2"))
                .isEqualTo("Stage 1b: project formatter\nStage 1: OpenRewrite recipe\n");
        assertThat(git(worktree, "show", "--name-only", "--format=", "HEAD").strip())
                .isEqualTo("src/test/java/demo/GreeterIntegrationTests.java");
        assertThat(Files.readString(worktree.resolve("src/test/java/demo/GreeterIntegrationTests.java")))
                .contains("properties = { \"spring.web.error.include-message=ALWAYS\"");
    }
}
