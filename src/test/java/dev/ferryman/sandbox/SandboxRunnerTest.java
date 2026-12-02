package dev.ferryman.sandbox;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class SandboxRunnerTest {

    private static final List<String> MVN = List.of("mvn", "-B", "-ntp", "verify");

    @TempDir
    Path tempDir;

    private final Path project = Path.of("/Users/someone/My Drive/petclinic");

    private SandboxRunner runner(FakeDocker docker) {
        SandboxConfig config = SandboxConfig.defaults().withDocker(docker.executable());
        return new SandboxRunner(config, new SandboxImage(config, "FROM scratch\n"));
    }

    @Test
    void buildsTheDockerRunCommand() {
        SandboxRunner runner = new SandboxRunner(SandboxConfig.defaults(), new SandboxImage(SandboxConfig.defaults(), ""));

        List<String> command = runner.dockerRunCommand("ferryman-sandbox:abc", "ferryman-1", project, MVN);

        assertThat(command).containsExactly(
                "docker", "run",
                "--rm",
                "--name", "ferryman-1",
                "--label", "dev.ferryman.sandbox=true",
                "--init",
                "--cpus", "2",
                "--memory", "4g",
                "--memory-swap", "4g",
                "--pids-limit", "2048",
                "--cap-drop", "ALL",
                "--security-opt", "no-new-privileges",
                "--mount", "type=bind,source=/Users/someone/My Drive/petclinic,target=/work",
                "--mount", "type=volume,source=ferryman-m2,target=/m2",
                "--workdir", "/work",
                "ferryman-sandbox:abc",
                "mvn", "-B", "-ntp", "verify");
    }

    @Test
    void usesConfiguredLimitsAndCacheVolume() {
        SandboxConfig config = new SandboxConfig("docker", "1.5", "2g", "my-cache");
        SandboxRunner runner = new SandboxRunner(config, new SandboxImage(config, ""));

        List<String> command = runner.dockerRunCommand("img", "c", project, MVN);

        assertThat(String.join(" ", command))
                .contains("--cpus 1.5")
                .contains("--memory 2g --memory-swap 2g")
                .contains("type=volume,source=my-cache,target=/m2");
    }

    @Test
    void makesRelativeProjectPathsAbsolute() {
        SandboxRunner runner = new SandboxRunner(SandboxConfig.defaults(), new SandboxImage(SandboxConfig.defaults(), ""));

        List<String> command = runner.dockerRunCommand("img", "c", Path.of("demo/../app"), MVN);

        String expected = Path.of("app").toAbsolutePath().toString();
        assertThat(command).contains("type=bind,source=" + expected + ",target=/work");
    }

    @Test
    void mountsExtraFoldersReadOnlyAtTheirOwnPath() {
        SandboxRunner runner = new SandboxRunner(SandboxConfig.defaults(), new SandboxImage(SandboxConfig.defaults(), ""));
        Path gitDir = Path.of("/Users/someone/My Drive/petclinic/.git");

        List<String> command = runner.dockerRunCommand("img", "c", project, List.of(gitDir), MVN);

        String joined = String.join(" ", command);
        assertThat(command).contains(
                "type=bind,source=/Users/someone/My Drive/petclinic/.git,target=/Users/someone/My Drive/petclinic/.git,readonly");
        assertThat(joined.indexOf("readonly")).isLessThan(joined.indexOf(" img "));
    }

    @Test
    void passesExcludedTestsAsAReadOnlyExcludesFile() throws Exception {
        SandboxConfig config = SandboxConfig.defaults().withExcludedTests(List.of("DatabaseScriptsTest", "**/*IT.java"));
        SandboxRunner runner = new SandboxRunner(config, new SandboxImage(config, ""));

        List<String> command = runner.dockerRunCommand("img", "c", project, MVN);

        String mount = command.get(command.indexOf("--env") - 1);
        assertThat(mount).startsWith("type=bind,source=").endsWith(",target=/ferryman/test-excludes.txt,readonly");
        assertThat(command.get(command.indexOf("--env") + 1)).isEqualTo("MAVEN_ARGS=" + SandboxRunner.IMAGE_MAVEN_ARGS
                + " -Dsurefire.excludesFile=/ferryman/test-excludes.txt -Dfailsafe.excludesFile=/ferryman/test-excludes.txt");
        Path file = Path.of(mount.substring("type=bind,source=".length(), mount.indexOf(",target=")));
        assertThat(java.nio.file.Files.readAllLines(file)).endsWith("**/DatabaseScriptsTest.java", "**/*IT.java");
        assertThat(String.join(" ", command).indexOf("--env")).isLessThan(String.join(" ", command).indexOf(" img "));
    }

    @Test
    void addsNothingWithoutExcludedTests() {
        SandboxRunner runner = new SandboxRunner(SandboxConfig.defaults(), new SandboxImage(SandboxConfig.defaults(), ""));

        assertThat(runner.dockerRunCommand("img", "c", project, MVN)).doesNotContain("--env");
    }

    @Test
    void theRepeatedMavenArgsMatchTheDockerfile() throws Exception {
        assertThat(java.nio.file.Files.readString(Path.of("sandbox/Dockerfile")))
                .contains("ENV MAVEN_ARGS=\"" + SandboxRunner.IMAGE_MAVEN_ARGS + "\"");
    }

    @Test
    void theImageLetsForkedJavacReportEveryError() throws Exception {
        // PatchVerifier.BUILD_COMMAND forks javac so this applies (javac's default is 100 errors).
        assertThat(java.nio.file.Files.readString(Path.of("sandbox/Dockerfile")))
                .contains("ENV JDK_JAVAC_OPTIONS=\"-Xmaxerrs 10000\"");
    }

    @Test
    void quotesMountSourcesContainingCommasOrQuotes() {
        assertThat(SandboxRunner.csvField("source=/a b")).isEqualTo("source=/a b");
        assertThat(SandboxRunner.csvField("source=/a,b")).isEqualTo("\"source=/a,b\"");
        assertThat(SandboxRunner.csvField("source=/a\"b")).isEqualTo("\"source=/a\"\"b\"");
    }

    @Test
    void returnsExitCodeAndBothStreams() throws Exception {
        FakeDocker docker = FakeDocker.withRun(tempDir, "echo 'BUILD FAILURE'; echo 'warning: x' >&2; exit 1");

        SandboxResult result = runner(docker).run(project, MVN, Duration.ofSeconds(20));

        assertThat(result.exitCode()).isEqualTo(1);
        assertThat(result.stdout()).isEqualTo("BUILD FAILURE\n");
        assertThat(result.stderr()).isEqualTo("warning: x\n");
        assertThat(result.timedOut()).isFalse();
        assertThat(result.succeeded()).isFalse();
    }

    @Test
    void passesTheCommandToDockerRun() throws Exception {
        FakeDocker docker = FakeDocker.withRun(tempDir, "exit 0");

        SandboxResult result = runner(docker).run(project, MVN, Duration.ofSeconds(20));

        assertThat(result.succeeded()).isTrue();
        assertThat(docker.calls()).anySatisfy(call -> assertThat(call)
                .startsWith("run --rm --name ferryman-")
                .endsWith("mvn -B -ntp verify"));
    }

    @Test
    void killsTheContainerWhenTheTimeoutIsHit() throws Exception {
        // "run" records its pid and sleeps; "kill" stops it, like docker kill stops the container.
        FakeDocker docker = FakeDocker.create(
                tempDir,
                "exit 0",
                "exit 0",
                "echo started; echo $$ > \"$DIR/run.pid\"; exec sleep 30",
                "kill \"$(cat \"$DIR/run.pid\")\"");

        long start = System.nanoTime();
        SandboxResult result = runner(docker).run(project, MVN, Duration.ofMillis(500));
        Duration elapsed = Duration.ofNanos(System.nanoTime() - start);

        assertThat(result.timedOut()).isTrue();
        assertThat(result.succeeded()).isFalse();
        assertThat(result.stdout()).isEqualTo("started\n");
        assertThat(elapsed).isLessThan(Duration.ofSeconds(10));

        String containerName = docker.calls().stream()
                .filter(call -> call.startsWith("run "))
                .map(call -> call.split(" ")[3])
                .findFirst()
                .orElseThrow();
        assertThat(docker.calls()).contains("kill " + containerName);
    }

    @Test
    void doesNotKillWhenTheCommandFinishesInTime() throws Exception {
        FakeDocker docker = FakeDocker.withRun(tempDir, "exit 0");

        runner(docker).run(project, MVN, Duration.ofSeconds(20));

        assertThat(docker.calls()).noneMatch(call -> call.startsWith("kill"));
    }

    @Test
    void reportsDockerFailuresAsSandboxErrors() throws Exception {
        FakeDocker docker = FakeDocker.withRun(
                tempDir, "echo 'docker: Cannot connect to the Docker daemon.' >&2; exit 125");

        assertThatThrownBy(() -> runner(docker).run(project, MVN, Duration.ofSeconds(20)))
                .isInstanceOf(SandboxException.class)
                .hasMessageContaining("Cannot connect to the Docker daemon");
    }

    @Test
    void reportsAMissingDockerExecutable() {
        SandboxConfig config = SandboxConfig.defaults().withDocker(tempDir.resolve("no-docker").toString());
        SandboxRunner runner = new SandboxRunner(config, new SandboxImage(config, ""));

        assertThatThrownBy(() -> runner.run(project, MVN, Duration.ofSeconds(5)))
                .isInstanceOf(SandboxException.class)
                .hasMessageContaining("Is Docker installed");
    }

    @Test
    void rejectsInvalidArguments() {
        SandboxRunner runner = new SandboxRunner(SandboxConfig.defaults(), new SandboxImage(SandboxConfig.defaults(), ""));

        assertThatThrownBy(() -> runner.run(project, List.of(), Duration.ofMinutes(1)))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> runner.run(project, MVN, Duration.ZERO))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
