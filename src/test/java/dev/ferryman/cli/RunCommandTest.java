package dev.ferryman.cli;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import picocli.CommandLine;

class RunCommandTest {

    @TempDir
    Path tempDir;

    private Path project;
    private final StringWriter out = new StringWriter();
    private final StringWriter err = new StringWriter();

    @BeforeEach
    void createProject() throws IOException {
        project = Files.createDirectories(tempDir.resolve("My Drive/petclinic"));
        Files.writeString(project.resolve("pom.xml"), "<project/>");
    }

    private RunCommand parse(String... args) {
        RunCommand command = new RunCommand();
        new CommandLine(command).parseArgs(args);
        return command;
    }

    private int execute(String... args) {
        CommandLine cli = new CommandLine(new RunCommand());
        cli.setOut(new PrintWriter(out));
        cli.setErr(new PrintWriter(err));
        return cli.execute(args);
    }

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
        assertThat(execute("--timeout", "soon", project.toString())).isEqualTo(CommandLine.ExitCode.USAGE);
        assertThat(err.toString()).contains("not a valid duration");
    }

    @Test
    void rejectsUnknownOptions() {
        assertThat(execute("--fast", project.toString())).isEqualTo(CommandLine.ExitCode.USAGE);
    }

    @Test
    void rejectsAMissingFolder() {
        assertThat(execute(tempDir.resolve("nope").toString())).isEqualTo(CommandLine.ExitCode.USAGE);
        assertThat(err.toString()).contains("Project folder does not exist");
    }

    @Test
    void rejectsAFolderWithoutPom() throws IOException {
        Path empty = Files.createDirectory(tempDir.resolve("empty"));

        assertThat(execute(empty.toString())).isEqualTo(CommandLine.ExitCode.USAGE);
        assertThat(err.toString()).contains("No pom.xml found");
    }
}
