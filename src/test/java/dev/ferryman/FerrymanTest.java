package dev.ferryman;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.PrintWriter;
import java.io.StringWriter;
import org.junit.jupiter.api.Test;
import picocli.CommandLine;

class FerrymanTest {

    private final StringWriter out = new StringWriter();
    private final StringWriter err = new StringWriter();

    private int execute(String... args) {
        CommandLine cli = Ferryman.newCommandLine();
        cli.setOut(new PrintWriter(out));
        cli.setErr(new PrintWriter(err));
        return cli.execute(args);
    }

    @Test
    void printsVersion() {
        assertThat(execute("--version")).isZero();
        assertThat(out.toString()).startsWith("ferryman ");
    }

    @Test
    void printsHelp() {
        assertThat(execute("--help")).isZero();
        assertThat(out.toString())
                .contains("Usage: ferryman")
                .contains("Spring Boot 3.5 Maven apps to Spring Boot 4.2");
    }

    @Test
    void registersTheRunSubcommand() {
        assertThat(Ferryman.newCommandLine().getSubcommands()).containsKey("run");
    }

    @Test
    void failsWithUsageErrorWhenNoSubcommandIsGiven() {
        assertThat(execute()).isEqualTo(CommandLine.ExitCode.USAGE);
        assertThat(err.toString()).contains("Missing required subcommand");
    }
}
