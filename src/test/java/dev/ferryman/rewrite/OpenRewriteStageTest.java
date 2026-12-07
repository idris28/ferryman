package dev.ferryman.rewrite;

import static dev.ferryman.git.TestRepos.git;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.ferryman.git.DiffStats;
import dev.ferryman.git.TestRepos;
import dev.ferryman.maven.PomParent;
import dev.ferryman.sandbox.FakeDocker;
import dev.ferryman.sandbox.SandboxConfig;
import dev.ferryman.sandbox.SandboxRunner;
import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class OpenRewriteStageTest {

    private static final Path FIXTURE = Path.of("src/test/projects/spring-boot-green");

    @TempDir
    Path tempDir;

    private Path project;
    private Path recorded;

    @BeforeEach
    void setUp() throws IOException, URISyntaxException {
        project = TestRepos.fromFixture(FIXTURE, tempDir.resolve("My Drive/demo")).toRealPath();
        recorded = Path.of(getClass().getResource("/stage1-output/rewrite-run.txt").toURI()).getParent();
    }

    /**
     * A fake docker whose "run" finds the project mounted at /work and does to its pom what the real recipe and
     * versions plugin did when the output in src/test/resources/stage1-output was recorded.
     */
    private FakeDocker docker(String onRecipe) throws IOException {
        return docker(onRecipe, "echo 'no formatter expected'; exit 99");
    }

    /** @param onFormat shell for the project formatter's apply goal */
    private FakeDocker docker(String onRecipe, String onFormat) throws IOException {
        String run = """
                src=""
                for a in "$@"; do
                  case "$a" in
                    type=bind,source=*,target=/work) src="${a#type=bind,source=}"; src="${src%%,target=/work}" ;;
                  esac
                done
                case "$*" in
                  *spring-javaformat-maven-plugin:apply*) %s ;;
                  *rewrite-maven-plugin*) %s ;;
                  *display-parent-updates*)
                    if grep -q '<version>4.2.0</version>' "$src/pom.xml"; then cat '%s/display-parent-updates-latest.txt';
                    else cat '%s/display-parent-updates.txt'; fi ;;
                  *update-parent*)
                    sed -i.bak 's#<version>4.0.10</version>#<version>4.2.0</version>#' "$src/pom.xml" && rm "$src/pom.xml.bak"
                    cat '%s/update-parent.txt' ;;
                esac
                """.formatted(onFormat, onRecipe, recorded, recorded, recorded);
        return FakeDocker.withRun(Files.createDirectories(tempDir.resolve("docker")), run);
    }

    private String recipeBumpsParentTo4010() {
        return "sed -i.bak 's#<version>3.5.6</version>#<version>4.0.10</version>#' \"$src/pom.xml\" && rm \"$src/pom.xml.bak\"; "
                + "cat '" + recorded + "/rewrite-run.txt'";
    }

    private OpenRewriteStage stage(FakeDocker docker) {
        return new OpenRewriteStage(new SandboxRunner(SandboxConfig.defaults().withDocker(docker.executable())),
                workRoot());
    }

    /** Where the tests' clones go, instead of ~/.ferryman/work. */
    private Path workRoot() {
        return tempDir.resolve("work");
    }

    // --- commands

    @Test
    void runsThePinnedRecipeWithoutTouchingGradleFiles() {
        assertThat(OpenRewriteStage.recipeCommand()).containsExactly(
                "mvn", "-B", "-ntp", "-U",
                "org.openrewrite.maven:rewrite-maven-plugin:6.46.1:run",
                "-Drewrite.recipeArtifactCoordinates=org.openrewrite.recipe:rewrite-spring:6.37.1",
                "-Drewrite.activeRecipes=org.openrewrite.java.spring.boot4.UpgradeSpringBoot_4_0",
                "-Drewrite.exclusions=*.gradle,*.gradle.kts,**/*.gradle,**/*.gradle.kts,gradle/**,**/gradle/**,"
                        + "gradlew,gradlew.bat,**/gradlew,**/gradlew.bat");
    }

    @Test
    void checksAndUpdatesTheParentWithThePinnedVersionsPlugin() {
        assertThat(OpenRewriteStage.displayParentUpdatesCommand()).containsExactly(
                "mvn", "-B", "-ntp", "org.codehaus.mojo:versions-maven-plugin:2.25.3:display-parent-updates",
                "-DallowMajorUpdates=false");
        assertThat(OpenRewriteStage.updateParentCommand("4.2.0")).containsExactly(
                "mvn", "-B", "-ntp", "org.codehaus.mojo:versions-maven-plugin:2.25.3:update-parent",
                "-DparentVersion=[4.2.0]", "-DgenerateBackupPoms=false");
    }

    // --- prepare

    @Test
    void preparesACloneInARunFolderUnderTheWorkFolder() throws IOException {
        RecipeStagePlan plan = stage(docker("exit 0")).prepare(project);

        assertThat(plan.repository().root()).isEqualTo(project);
        assertThat(plan.projectPath()).isEqualTo(Path.of(""));
        assertThat(plan.workFolder().getFileName()).hasToString("demo");
        assertThat(plan.workFolder().getParent().getParent()).isEqualTo(workRoot());
        assertThat(plan.workFolder().getParent().getFileName().toString()).matches("\\d{8}-\\d{6}-[0-9a-f]{4}");
        assertThat(plan.branch()).isEqualTo("ferryman/boot4");
        assertThat(plan.workFolder()).doesNotExist();
    }

    @Test
    void supportsAProjectInASubfolderOfTheRepository() throws IOException {
        Path repo = TestRepos.create(tempDir.resolve("mono")).toRealPath();
        Path sub = Files.createDirectories(repo.resolve("services/api"));
        Files.writeString(sub.resolve("pom.xml"), "<project/>");
        git(repo, "add", "--all");
        git(repo, "commit", "--quiet", "-m", "api");

        RecipeStagePlan plan = stage(docker("exit 0")).prepare(sub);

        assertThat(plan.projectPath()).isEqualTo(Path.of("services/api"));
        assertThat(plan.workFolder().getFileName()).hasToString("mono");
    }

    @Test
    void refusesAFolderThatIsNotAGitRepository() throws IOException {
        Path plain = Files.createDirectories(tempDir.resolve("plain"));

        assertThatThrownBy(() -> stage(docker("exit 0")).prepare(plain))
                .isInstanceOf(StageRefusedException.class)
                .hasMessageContaining("not inside a git repository");
    }

    @Test
    void refusesADirtyWorkingTree() throws IOException {
        Files.writeString(project.resolve("pom.xml"), "<project>edited</project>");
        Files.writeString(project.resolve("scratch.txt"), "x");

        assertThatThrownBy(() -> stage(docker("exit 0")).prepare(project))
                .isInstanceOf(StageRefusedException.class)
                .hasMessageContaining("uncommitted changes")
                .hasMessageContaining(" M pom.xml")
                .hasMessageContaining("?? scratch.txt");
    }

    @Test
    void refusesWhenTheBranchAlreadyExistsAndSaysHowToDeleteIt() throws IOException {
        git(project, "branch", "ferryman/boot4");

        assertThatThrownBy(() -> stage(docker("exit 0")).prepare(project))
                .isInstanceOf(StageRefusedException.class)
                .hasMessage("An earlier run left branch ferryman/boot4 behind. To run again, remove it (this deletes "
                        + "that run's changes):\n  git -C '" + project + "' branch -D ferryman/boot4");
        runCleanup();
        assertThat(stage(docker("exit 0")).prepare(project).branch()).isEqualTo("ferryman/boot4");
    }

    @Test
    void refusesWhenALeftOverFolderExistsAndSaysHowToDeleteIt() throws IOException {
        Path folder = Files.createDirectories(project.resolveSibling("demo-ferryman"));

        assertThatThrownBy(() -> stage(docker("exit 0")).prepare(project))
                .isInstanceOf(StageRefusedException.class)
                .hasMessage("An earlier run left demo-ferryman behind. To run again, remove it (this deletes that "
                        + "run's changes):\n  rm -rf '" + folder + "'");
        runCleanup();
        assertThat(folder).doesNotExist();
    }

    @Test
    void anEarlierRunsWorktreeAndBranchGetOneCommandEach() throws IOException {
        Path worktree = project.resolveSibling("demo-ferryman");
        git(project, "worktree", "add", "--quiet", "-b", "ferryman/boot4", worktree.toString(), "HEAD");

        assertThatThrownBy(() -> stage(docker("exit 0")).prepare(project))
                .isInstanceOf(StageRefusedException.class)
                .hasMessage("An earlier run left demo-ferryman (a worktree of this repository) and branch "
                        + "ferryman/boot4 behind. To run again, remove them (this deletes that run's changes):\n"
                        + "  git -C '" + project + "' worktree remove --force '" + worktree + "'\n"
                        + "  git -C '" + project + "' branch -D ferryman/boot4");
        runCleanup();
        assertThat(worktree).doesNotExist();
        assertThat(stage(docker("exit 0")).prepare(project).workFolder()).startsWithRaw(workRoot());
    }

    @Test
    void anEarlierRunsCloneAndBranchGetOneCommandEach() throws IOException {
        OpenRewriteStage stage = stage(docker("echo '[ERROR] Recipe(s) not found'; exit 1"));
        Path clone = stage.run(stage.prepare(project), Duration.ofMinutes(1)).workFolder();

        assertThatThrownBy(() -> stage(docker("exit 0")).prepare(project))
                .isInstanceOf(StageRefusedException.class)
                .hasMessage("An earlier run left a clone in " + clone + " and branch ferryman/boot4 behind. To run "
                        + "again, remove them (this deletes that run's changes):\n"
                        + "  rm -rf " + OpenRewriteStage.shellPath(clone.getParent(), null) + "\n"
                        + "  git -C '" + project + "' branch -D ferryman/boot4");
        runCleanup();
        assertThat(clone.getParent()).doesNotExist();
        assertThat(stage(docker("exit 0")).prepare(project).branch()).isEqualTo("ferryman/boot4");
    }

    @Test
    void anotherRepositorysCloneIsNotALeftOver() throws IOException {
        Path other = TestRepos.fromFixture(FIXTURE, tempDir.resolve("elsewhere/demo")).toRealPath();
        OpenRewriteStage stage = stage(docker("exit 0"));
        stage.run(stage.prepare(other), Duration.ofMinutes(1));

        assertThat(stage.prepare(project).branch()).isEqualTo("ferryman/boot4");
    }

    @Test
    void cleanupPathsStayValidWhenTheHomeFolderIsPrintedAsTilde() {
        assertThat(OpenRewriteStage.shellPath(Path.of("/Users/ann/My Drive/app"), "/Users/ann"))
                .isEqualTo("\"$HOME/My Drive/app\"");
        assertThat(OpenRewriteStage.shellPath(Path.of("/Users/ann/$x \"q\""), "/Users/ann"))
                .isEqualTo("\"$HOME/\\$x \\\"q\\\"\"");
        assertThat(OpenRewriteStage.shellPath(Path.of("/Users/anne/app"), "/Users/ann")).isEqualTo("/Users/anne/app");
        assertThat(OpenRewriteStage.shellPath(Path.of("/srv/it's here"), "/Users/ann")).isEqualTo("'/srv/it'\\''s here'");
    }

    /** Runs the commands from the refusal message, as a user would paste them. */
    private void runCleanup() throws IOException {
        String message;
        try {
            stage(docker("exit 0")).prepare(project);
            throw new AssertionError("expected a refusal");
        } catch (StageRefusedException e) {
            message = e.getMessage();
        }
        for (String line : message.lines().skip(1).map(String::strip).toList()) {
            dev.ferryman.process.ProcessResult result = dev.ferryman.process.ProcessRunner.run(
                    List.of("bash", "-c", line), tempDir, null, Duration.ofSeconds(30), () -> {});
            assertThat(result.succeeded()).as(line + ": " + result.stderr()).isTrue();
        }
    }

    // --- run

    @Test
    void appliesTheRecipeBumpsTheParentAndCommitsOnTheNewBranch() throws IOException {
        String originalHead = git(project, "rev-parse", "HEAD").strip();
        String originalPom = Files.readString(project.resolve("pom.xml"));
        FakeDocker docker = docker(recipeBumpsParentTo4010());
        OpenRewriteStage stage = stage(docker);

        RecipeStageResult result = stage.run(stage.prepare(project), Duration.ofMinutes(1));

        assertThat(result.succeeded()).isTrue();
        Path worktree = result.workFolder();
        assertThat(worktree).startsWithRaw(workRoot());
        assertThat(worktree.resolve(".git")).isDirectory();
        assertThat(result.baseCommit()).isEqualTo(originalHead);
        assertThat(PomParent.read(worktree.resolve("pom.xml"))).map(PomParent::version).contains("4.2.0");
        assertThat(result.diff().files()).containsExactly(new DiffStats.FileChange("pom.xml", 1, 1, false));
        assertThat(result.fromVersion()).contains("3.5.6");
        assertThat(result.toVersion()).contains("4.2.0");
        assertThat(result.formatterDiff().isEmpty()).isTrue();
        assertThat(result.log()).contains(
                "Parent spring-boot-starter-parent 3.5.6 -> 4.0.10 (recipe)",
                "Parent spring-boot-starter-parent 4.0.10 -> 4.2.0 (org.codehaus.mojo:versions-maven-plugin:2.25.3)");

        String commit = result.commit().orElseThrow();
        assertThat(git(worktree, "rev-parse", "HEAD").strip()).isEqualTo(commit);
        assertThat(git(worktree, "rev-parse", "HEAD~1").strip()).isEqualTo(originalHead);
        assertThat(git(worktree, "log", "-1", "--format=%an <%ae>%n%B"))
                .startsWith("Ferryman <ferryman@users.noreply.github.com>\nStage 1: OpenRewrite recipe\n\n")
                .contains("Recipe: org.openrewrite.java.spring.boot4.UpgradeSpringBoot_4_0")
                .contains("rewrite-spring:6.37.1")
                .contains("3.5.6 -> 4.0.10 (recipe)")
                .contains("4.0.10 -> 4.2.0");

        // The branch is back in the user's repository; nothing can be pushed from the clone.
        assertThat(git(project, "rev-parse", "ferryman/boot4").strip()).isEqualTo(commit);
        assertThat(result.log()).last().asString().isEqualTo("Branch ferryman/boot4 brought back into " + project);
        assertThat(git(worktree, "remote", "get-url", "--push", "origin").strip()).isEqualTo("no-push");
        assertThat(git(worktree, "remote", "get-url", "origin").strip()).isEqualTo(project.toString());

        // The user's checkout is untouched.
        assertThat(git(project, "rev-parse", "HEAD").strip()).isEqualTo(originalHead);
        assertThat(git(project, "branch", "--show-current").strip()).isEqualTo("main");
        assertThat(Files.readString(project.resolve("pom.xml"))).isEqualTo(originalPom);
        assertThat(git(project, "status", "--porcelain")).isEmpty();
    }

    @Test
    void buildsTheCloneWithNothingElseMounted() throws IOException {
        FakeDocker docker = docker(recipeBumpsParentTo4010());
        OpenRewriteStage stage = stage(docker);

        Path clone = stage.run(stage.prepare(project), Duration.ofMinutes(1)).workFolder();

        List<String> runs = docker.calls().stream().filter(call -> call.startsWith("run ")).toList();
        // recipe, display-parent-updates, update-parent
        assertThat(runs).hasSize(3);
        assertThat(runs).allSatisfy(call -> assertThat(call)
                .contains("type=bind,source=" + clone + ",target=/work")
                .doesNotContain(",readonly"));
    }

    @Test
    void leavesTheWorktreeAndCommitsNothingWhenTheRecipeFails() throws IOException {
        OpenRewriteStage stage = stage(docker("echo '[ERROR] Recipe(s) not found'; exit 1"));

        RecipeStageResult result = stage.run(stage.prepare(project), Duration.ofMinutes(1));

        assertThat(result.succeeded()).isFalse();
        assertThat(result.failedStep()).isEqualTo("OpenRewrite recipe");
        assertThat(result.failedOutput()).contains("Recipe(s) not found");
        assertThat(result.commit()).isEmpty();
        assertThat(result.workFolder()).exists();
        assertThat(git(result.workFolder(), "rev-parse", "HEAD").strip()).isEqualTo(result.baseCommit());
    }

    @Test
    void stopsBeforeAnyBuildWhenTheSubmodulesCannotBeCheckedOut() throws IOException {
        Path lib = TestRepos.create(tempDir.resolve("lib-origin")).toRealPath();
        git(project, "-c", "protocol.file.allow=always", "submodule", "add", "--quiet", lib.toString(), "lib");
        git(project, "commit", "--quiet", "-m", "Add lib");
        git(project, "submodule", "deinit", "--quiet", "--force", "lib");
        git(lib, "config", "core.bare", "true");
        Files.move(lib.resolve(".git"), tempDir.resolve("lib-gone"));
        FakeDocker docker = docker(recipeBumpsParentTo4010());
        OpenRewriteStage stage = stage(docker);

        RecipeStageResult result = stage.run(stage.prepare(project), Duration.ofMinutes(1));

        assertThat(result.succeeded()).isFalse();
        assertThat(result.failedStep()).isEqualTo("git submodule and LFS setup");
        assertThat(result.failedOutput()).startsWith("The repository has git submodules, and Ferryman couldn't "
                + "check them out in its clone:");
        assertThat(result.log()).last().asString()
                .isEqualTo("git submodule and LFS setup failed; the clone is left as it is for inspection");
        assertThat(docker.calls()).noneMatch(call -> call.startsWith("run "));
    }

    @Test
    void skipsTheParentBumpWhenTheRecipeDidNotReach4() throws IOException {
        FakeDocker docker = docker("cat '" + recorded + "/rewrite-run.txt'");
        OpenRewriteStage stage = stage(docker);

        RecipeStageResult result = stage.run(stage.prepare(project), Duration.ofMinutes(1));

        assertThat(result.succeeded()).isTrue();
        assertThat(result.log()).anySatisfy(line -> assertThat(line).contains("left the parent at 3.5.6"));
        assertThat(result.commit()).isEmpty();
        assertThat(result.log()).anySatisfy(line -> assertThat(line).contains("Nothing to commit"));
        assertThat(docker.calls()).noneMatch(call -> call.contains("versions-maven-plugin"));
    }

    @Test
    void skipsTheParentBumpForProjectsWithoutTheSpringBootParent() throws IOException {
        Path plain = TestRepos.fromFixture(Path.of("src/test/projects/red-tests"), tempDir.resolve("plain")).toRealPath();
        FakeDocker docker = docker("echo 'nothing to do'");
        OpenRewriteStage stage = stage(docker);

        RecipeStageResult result = stage.run(stage.prepare(plain), Duration.ofMinutes(1));

        assertThat(result.log()).anySatisfy(line -> assertThat(line).contains("Parent bump skipped"));
        assertThat(result.fromVersion()).isEmpty();
        assertThat(result.toVersion()).isEmpty();
        assertThat(docker.calls()).noneMatch(call -> call.contains("display-parent-updates"));
    }

    // --- Stage 1b: project formatter

    private Path formattingProject() throws IOException {
        return TestRepos.fromFixture(Path.of("src/test/projects/formatting"), tempDir.resolve("fmt")).toRealPath();
    }

    private String formatterOutput() {
        return "cat '" + recorded.resolveSibling("maven-output").resolve("formatting-apply.txt") + "'";
    }

    @Test
    void runsTheProjectFormatterAfterTheRecipeAndCommitsItSeparately() throws IOException {
        Path project = formattingProject();
        FakeDocker docker = docker(recipeBumpsParentTo4010(),
                "printf '\\n' >> \"$src/src/main/java/demo/Greeter.java\"; " + formatterOutput());
        OpenRewriteStage stage = stage(docker);

        RecipeStageResult result = stage.run(stage.prepare(project), Duration.ofMinutes(1));

        assertThat(result.succeeded()).isTrue();
        Path worktree = result.workFolder();
        assertThat(git(worktree, "log", "--format=%s", "-2"))
                .isEqualTo("Stage 1b: project formatter\nStage 1: OpenRewrite recipe\n");
        assertThat(git(worktree, "show", "--name-only", "--format=", "HEAD").strip())
                .isEqualTo("src/main/java/demo/Greeter.java");
        assertThat(result.log()).element(result.log().size() - 2).asString()
                .startsWith("Committed ").contains("\"Stage 1b: project formatter\" (1 file changed, +1 -0)");
        assertThat(docker.calls()).anySatisfy(call -> assertThat(call)
                .endsWith(" mvn -B -ntp io.spring.javaformat:spring-javaformat-maven-plugin:apply"));
        // The stage 1 diff is still the recipe's own.
        assertThat(result.diff().files()).extracting(DiffStats.FileChange::path).containsExactly("pom.xml");
        assertThat(result.formatterDiff().files())
                .containsExactly(new DiffStats.FileChange("src/main/java/demo/Greeter.java", 1, 0, false));
    }

    @Test
    void aFormatterThatChangesNothingCommitsNothing() throws IOException {
        OpenRewriteStage stage = stage(docker(recipeBumpsParentTo4010(), formatterOutput()));

        RecipeStageResult result = stage.run(stage.prepare(formattingProject()), Duration.ofMinutes(1));

        assertThat(result.log()).element(result.log().size() - 2).asString()
                .isEqualTo("Stage 1b: the project formatter changed nothing");
        assertThat(git(result.workFolder(), "log", "-1", "--format=%s").strip()).isEqualTo("Stage 1: OpenRewrite recipe");
    }

    @Test
    void aFailingFormatterIsLoggedAndUndone() throws IOException {
        OpenRewriteStage stage = stage(docker(recipeBumpsParentTo4010(),
                "printf 'half-formatted\\n' >> \"$src/src/main/java/demo/Greeter.java\"; exit 1"));

        RecipeStageResult result = stage.run(stage.prepare(formattingProject()), Duration.ofMinutes(1));

        assertThat(result.succeeded()).isTrue();
        assertThat(result.log()).element(result.log().size() - 2).asString()
                .contains("spring-javaformat-maven-plugin:apply failed with exit code 1; continuing without it");
        assertThat(git(result.workFolder(), "status", "--porcelain")).isEmpty();
        assertThat(git(result.workFolder(), "log", "-1", "--format=%s").strip()).isEqualTo("Stage 1: OpenRewrite recipe");
    }

    @Test
    void skipsStage1bWithoutAFormatter() throws IOException {
        OpenRewriteStage stage = stage(docker(recipeBumpsParentTo4010()));

        RecipeStageResult result = stage.run(stage.prepare(project), Duration.ofMinutes(1));

        assertThat(result.log()).element(result.log().size() - 2).asString().contains("Stage 1b skipped");
    }
}
