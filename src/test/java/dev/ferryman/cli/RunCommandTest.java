package dev.ferryman.cli;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.ferryman.baseline.BaselineResult;
import dev.ferryman.baseline.BaselineRunner;
import dev.ferryman.baseline.TestSummary;
import dev.ferryman.sandbox.SandboxException;
import dev.ferryman.sandbox.SandboxResult;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import picocli.CommandLine;

class RunCommandTest {

    private static final BaselineRunner NOT_CALLED = (project, timeout) -> {
        throw new AssertionError("baseline should not run");
    };

    @TempDir
    Path tempDir;

    private Path project;
    private final StringWriter out = new StringWriter();
    private final StringWriter err = new StringWriter();
    private final List<String> baselineCalls = new ArrayList<>();

    @BeforeEach
    void createProject() throws IOException {
        project = Files.createDirectories(tempDir.resolve("My Drive/petclinic"));
        Files.writeString(project.resolve("pom.xml"), "<project/>");
    }

    private RunCommand parse(String... args) {
        RunCommand command = new RunCommand(NOT_CALLED);
        new CommandLine(command).parseArgs(args);
        return command;
    }

    private int execute(BaselineRunner baseline, String... args) {
        CommandLine cli = new CommandLine(new RunCommand(baseline));
        cli.setOut(new PrintWriter(out));
        cli.setErr(new PrintWriter(err));
        return cli.execute(args);
    }

    private BaselineRunner returning(BaselineResult result) {
        return (path, timeout) -> {
            baselineCalls.add(path + " " + timeout);
            return result;
        };
    }

    private static BaselineResult green(int tests) {
        SandboxResult build = new SandboxResult(0, "[INFO] BUILD SUCCESS\n", "", false, Duration.ofSeconds(83));
        return new BaselineResult(BaselineResult.Status.GREEN, Optional.of(new TestSummary(tests, 0, 0, 0)), build);
    }

    private static BaselineResult red(String stdout, boolean timedOut, Optional<TestSummary> tests) {
        SandboxResult build = new SandboxResult(timedOut ? 137 : 1, stdout, "", timedOut, Duration.ofSeconds(5));
        return new BaselineResult(BaselineResult.Status.RED, tests, build);
    }

    // --- argument parsing

    @Test
    void usesDefaultsWhenOnlyThePathIsGiven() {
        RunCommand command = parse(project.toString());

        assertThat(command.projectPath()).isEqualTo(project);
        assertThat(command.baselineOnly()).isFalse();
        assertThat(command.timeout()).isEqualTo(Duration.ofMinutes(15));
    }

    @Test
    void parsesAllOptions() {
        RunCommand command = parse("--baseline-only", "--timeout", "90s", project.toString());

        assertThat(command.baselineOnly()).isTrue();
        assertThat(command.timeout()).isEqualTo(Duration.ofSeconds(90));
        assertThat(command.projectPath()).isEqualTo(project);
    }

    @Test
    void acceptsTimeoutWithEqualsSign() {
        assertThat(parse(project.toString(), "--timeout=1h").timeout()).isEqualTo(Duration.ofHours(1));
    }

    @Test
    void keepsSpacesInThePath() {
        assertThat(parse(project.toString()).projectPath().toString()).contains("My Drive");
    }

    @Test
    void requiresAProjectPath() {
        assertThatThrownBy(() -> parse("--baseline-only"))
                .isInstanceOf(CommandLine.MissingParameterException.class)
                .hasMessageContaining("<projectPath>");
    }

    @Test
    void rejectsAnInvalidTimeout() {
        assertThat(execute(NOT_CALLED, "--timeout", "soon", project.toString())).isEqualTo(CommandLine.ExitCode.USAGE);
        assertThat(err.toString()).contains("not a valid duration");
    }

    @Test
    void rejectsUnknownOptions() {
        assertThat(execute(NOT_CALLED, "--fast", project.toString())).isEqualTo(CommandLine.ExitCode.USAGE);
    }

    @Test
    void rejectsAMissingFolder() {
        assertThat(execute(NOT_CALLED, tempDir.resolve("nope").toString())).isEqualTo(CommandLine.ExitCode.USAGE);
        assertThat(err.toString()).contains("Project folder does not exist");
    }

    @Test
    void rejectsAFolderWithoutPom() throws IOException {
        Path empty = Files.createDirectory(tempDir.resolve("empty"));

        assertThat(execute(NOT_CALLED, empty.toString())).isEqualTo(CommandLine.ExitCode.USAGE);
        assertThat(err.toString()).contains("No pom.xml found");
    }

    // --- running the baseline

    @Test
    void passesTheProjectAndTimeoutToTheBaseline() {
        execute(returning(green(3)), "--baseline-only", "--timeout", "2m", project.toString());

        assertThat(baselineCalls).containsExactly(project + " PT2M");
    }

    @Test
    void greenBaselineExitsWithZeroAndReportsTheTestCount() {
        int exit = execute(returning(green(58)), "--baseline-only", project.toString());

        assertThat(exit).isEqualTo(RunCommand.EXIT_GREEN);
        assertThat(out.toString())
                .contains("mvn -B -ntp verify (timeout 15m)")
                .contains("Baseline: GREEN - 58 tests run, 0 failures, 0 errors, 0 skipped in 1m 23s")
                .doesNotContain("not implemented");
    }

    @Test
    void withoutBaselineOnlySaysTheUpgradeIsNotImplementedYet() {
        int exit = execute(returning(green(3)), project.toString());

        assertThat(exit).isEqualTo(RunCommand.EXIT_GREEN);
        assertThat(out.toString()).contains("Upgrade steps are not implemented yet");
    }

    @Test
    void redBaselineExitsWithOneAndShowsTheEndOfTheOutput() {
        String stdout = IntStream.rangeClosed(1, 100).mapToObj(i -> "line " + i).collect(Collectors.joining("\n"));

        int exit = execute(returning(red(stdout, false, Optional.of(new TestSummary(4, 1, 1, 1)))), project.toString());

        assertThat(exit).isEqualTo(RunCommand.EXIT_RED);
        assertThat(out.toString())
                .contains("Baseline: RED - 4 tests run, 1 failures, 1 errors, 1 skipped in 5s - mvn exit code 1")
                .contains("line 61\n")
                .contains("line 100")
                .doesNotContain("line 60\n")
                .contains("needs a green baseline")
                .doesNotContain("not implemented");
    }

    @Test
    void timedOutBaselineIsRed() {
        int exit = execute(returning(red("", true, Optional.empty())), project.toString());

        assertThat(exit).isEqualTo(RunCommand.EXIT_RED);
        assertThat(out.toString())
                .contains("no test results")
                .contains("timed out, build was stopped");
    }

    @Test
    void sandboxProblemsExitWithThree() {
        BaselineRunner broken = (path, timeout) -> {
            throw new SandboxException("Could not start 'docker'. Is Docker installed and on the PATH?");
        };

        assertThat(execute(broken, project.toString())).isEqualTo(RunCommand.EXIT_SANDBOX_ERROR);
        assertThat(err.toString()).contains("Sandbox error: Could not start 'docker'");
    }

    @Test
    void formatsDurations() {
        assertThat(RunCommand.format(Duration.ofSeconds(45))).isEqualTo("45s");
        assertThat(RunCommand.format(Duration.ofMinutes(15))).isEqualTo("15m");
        assertThat(RunCommand.format(Duration.ofSeconds(83))).isEqualTo("1m 23s");
        assertThat(RunCommand.format(Duration.ofHours(1))).isEqualTo("1h");
        assertThat(RunCommand.format(Duration.ofMinutes(90))).isEqualTo("1h 30m");
    }
}
