package dev.ferryman;

import static dev.ferryman.git.TestRepos.git;
import static org.assertj.core.api.Assertions.assertThat;

import dev.ferryman.baseline.SurefireSummaryParser;
import dev.ferryman.baseline.TestSummary;
import dev.ferryman.fix.PatchVerifier;
import dev.ferryman.git.GitRepository;
import dev.ferryman.maven.PomParent;
import dev.ferryman.sandbox.SandboxConfig;
import dev.ferryman.sandbox.SandboxResult;
import dev.ferryman.sandbox.SandboxRunner;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import picocli.CommandLine;

/**
 * spring-petclinic at the last commit on Spring Boot 3.5.6, upgraded end to end with the real {@code ferryman run}.
 * Expected: GREEN on 4.2.0 with the same number of tests executed as the baseline, from the recipe and the
 * formatter alone - no AI
 * patches and no model calls. A US$0.50 cap limits the cost if the fix loop does call the model (the test fails
 * then).
 *
 * <p>The sandbox has no Docker, so petclinic's Testcontainers/Compose database tests don't run there; the
 * baseline in the sandbox is the reference, not the 58 tests of a run with Docker.
 *
 * <p>Needs Docker, network (GitHub, Maven Central) and Anthropic credentials. Run with
 * {@code mvn test -Dgroups=live -DexcludedTestGroups=none -Dtest=PetclinicLiveTest}. Set
 * {@code -Dferryman.petclinic.repo=<path or URL>} to clone from somewhere else.
 */
@Tag("live")
class PetclinicLiveTest {

    private static final String REPO = System.getProperty(
            "ferryman.petclinic.repo", "https://github.com/spring-projects/spring-petclinic.git");
    /** "feat: enhance error page with localized messages", the parent of "Upgrade to Spring Boot 4.0.0-M2". */
    private static final String COMMIT = "66747e344ec6d4ec5fce2c603c1b61eeeadda8ff";
    private static final List<String> GRADLE_FILES =
            List.of("build.gradle", "settings.gradle", "gradlew", "gradlew.bat", "gradle/wrapper/gradle-wrapper.properties");
    private static final Pattern BASELINE = Pattern.compile(
            "Baseline: GREEN - (\\d+) tests run, 0 failures, 0 errors, (\\d+) skipped");

    @TempDir
    Path tempDir;

    @Test
    void upgradesPetclinicToBoot42WithoutAi() throws IOException {
        Path project = Files.createDirectories(tempDir.resolve("spring-petclinic"));
        git(project, "init", "--quiet", "--initial-branch=main");
        git(project, "remote", "add", "origin", REPO);
        git(project, "fetch", "--quiet", "--depth", "1", "origin", COMMIT);
        git(project, "checkout", "--quiet", "-B", "main", COMMIT);
        project = project.toRealPath();

        StringWriter out = new StringWriter();
        StringWriter err = new StringWriter();
        CommandLine cli = Ferryman.newCommandLine();
        cli.setOut(new PrintWriter(out, true));
        cli.setErr(new PrintWriter(err, true));
        int exit = cli.execute("run", project.toString(), "--timeout", "30m", "--max-cost", "0.50");
        String console = out.toString();
        System.out.println(console);
        System.err.println(err);

        assertThat(exit).as(console + err).isZero();
        assertThat(console)
                .contains("Result: GREEN - build is green; 0 patch(es) kept, 0 blocked; 0 model call(s), US$0.00");

        Path worktree = project.resolveSibling("spring-petclinic-ferryman");
        assertThat(PomParent.read(worktree.resolve("pom.xml"))).map(PomParent::version).contains("4.2.0");
        List<String> commits = git(worktree, "log", "--format=%s", COMMIT + "..HEAD").lines().toList();
        assertThat(commits).as("recipe and formatter only").containsExactly(
                "Stage 1b: project formatter", "Stage 1: OpenRewrite recipe");
        List<String> diffGradle = new java.util.ArrayList<>(List.of("diff", "--name-only", COMMIT, "HEAD", "--"));
        diffGradle.addAll(GRADLE_FILES);
        assertThat(git(worktree, diffGradle.toArray(String[]::new))).as("Gradle files untouched").isBlank();

        Matcher baseline = BASELINE.matcher(console);
        assertThat(baseline.find()).as("baseline line in:\n" + console).isTrue();
        // Compare tests actually executed (run - skipped): Boot 3.5.6 doesn't count the Docker-only
        // PostgresIntegrationTests at all (0 run), Boot 4.2 counts them as 2 run, 2 skipped. Recorded:
        // baseline 56 run / 2 skipped, upgraded 58 run / 4 skipped, 54 executed in both.
        TestSummary upgraded = testsOf(worktree, GitRepository.open(project).commonGitDir());
        int executedBefore = Integer.parseInt(baseline.group(1)) - Integer.parseInt(baseline.group(2));
        assertThat(upgraded.testsRun() - upgraded.skipped()).as("tests executed").isEqualTo(executedBefore);
        assertThat(upgraded.failures() + upgraded.errors()).isZero();
        assertThat(git(project, "branch", "--show-current").strip()).isEqualTo("main");
    }

    /** Builds the upgraded worktree once more in the sandbox to read its test counts. */
    private static TestSummary testsOf(Path worktree, Path gitDir) {
        SandboxResult build = new SandboxRunner(SandboxConfig.defaults())
                .run(worktree, List.of(gitDir), PatchVerifier.BUILD_COMMAND, Duration.ofMinutes(30));
        assertThat(build.succeeded()).as(build.stdout()).isTrue();
        return new SurefireSummaryParser().parse(build.stdout()).orElseThrow();
    }
}
