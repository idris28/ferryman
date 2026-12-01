package dev.ferryman.cli;

import dev.ferryman.baseline.BaselineResult;
import dev.ferryman.baseline.BaselineRunner;
import dev.ferryman.baseline.MavenBaselineRunner;
import dev.ferryman.sandbox.SandboxException;
import java.io.PrintWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.Callable;
import picocli.CommandLine.Command;
import picocli.CommandLine.Model.CommandSpec;
import picocli.CommandLine.Option;
import picocli.CommandLine.Parameters;
import picocli.CommandLine.ParameterException;
import picocli.CommandLine.Spec;

/**
 * {@code ferryman run <projectPath> [--baseline-only] [--timeout 15m]}.
 */
@Command(
        name = "run",
        mixinStandardHelpOptions = true,
        description = "Builds the project in the sandbox to get a baseline, then upgrades it.",
        exitCodeListHeading = "%nExit codes:%n",
        exitCodeList = {
            "0:Baseline build is green",
            "1:Baseline build is red",
            "2:Invalid arguments",
            "3:Sandbox (Docker) problem"
        })
public final class RunCommand implements Callable<Integer> {

    public static final int EXIT_GREEN = 0;
    public static final int EXIT_RED = 1;
    public static final int EXIT_SANDBOX_ERROR = 3;

    @Spec
    CommandSpec spec;

    @Parameters(index = "0", paramLabel = "<projectPath>", description = "Root folder of the Maven project to upgrade.")
    Path projectPath;

    @Option(names = "--baseline-only", description = "Only run the baseline build; do not upgrade.")
    boolean baselineOnly;

    @Option(
            names = "--timeout",
            paramLabel = "<duration>",
            defaultValue = "15m",
            converter = DurationConverter.class,
            description = "Maximum time for one sandbox build, e.g. 90s, 15m, 1h (default: ${DEFAULT-VALUE}).")
    Duration timeout;

    public Path projectPath() {
        return projectPath;
    }

    public boolean baselineOnly() {
        return baselineOnly;
    }

    public Duration timeout() {
        return timeout;
    }

    /** Lines of build output shown when the baseline is red. */
    static final int OUTPUT_TAIL_LINES = 40;

    private final BaselineRunner baselineRunner;

    public RunCommand(BaselineRunner baselineRunner) {
        this.baselineRunner = Objects.requireNonNull(baselineRunner, "baselineRunner");
    }

    @Override
    public Integer call() {
        Path project = validatedProject();
        PrintWriter out = spec.commandLine().getOut();

        out.printf("Project: %s%n", project);
        out.printf("Running baseline build in the sandbox: %s (timeout %s)%n",
                String.join(" ", MavenBaselineRunner.COMMAND), format(timeout));
        out.flush();

        BaselineResult baseline;
        try {
            baseline = baselineRunner.run(project, timeout);
        } catch (SandboxException e) {
            PrintWriter err = spec.commandLine().getErr();
            err.println("Sandbox error: " + e.getMessage());
            err.flush();
            return EXIT_SANDBOX_ERROR;
        }

        out.println(describe(baseline));
        if (!baseline.green()) {
            out.printf("--- last %d lines of build output ---%n", OUTPUT_TAIL_LINES);
            out.println(tail(baseline.build().stdout(), OUTPUT_TAIL_LINES));
            out.println("Ferryman needs a green baseline before it can upgrade the project.");
            out.flush();
            return EXIT_RED;
        }
        if (!baselineOnly) {
            out.println("Upgrade steps are not implemented yet; stopping after the baseline.");
        }
        out.flush();
        return EXIT_GREEN;
    }

    static String describe(BaselineResult baseline) {
        StringBuilder line = new StringBuilder("Baseline: ").append(baseline.status());
        baseline.tests().ifPresentOrElse(
                t -> line.append(String.format(" - %d tests run, %d failures, %d errors, %d skipped",
                        t.testsRun(), t.failures(), t.errors(), t.skipped())),
                () -> line.append(" - no test results (the build stopped before tests ran)"));
        line.append(" in ").append(format(baseline.build().duration()));
        if (baseline.build().timedOut()) {
            line.append(" - timed out, build was stopped");
        } else if (!baseline.green()) {
            line.append(" - mvn exit code ").append(baseline.build().exitCode());
        }
        return line.toString();
    }

    static String format(Duration duration) {
        long seconds = duration.toSeconds();
        if (seconds < 60) {
            return seconds + "s";
        }
        long minutes = seconds / 60;
        if (minutes < 60) {
            return seconds % 60 == 0 ? minutes + "m" : minutes + "m " + seconds % 60 + "s";
        }
        long hours = minutes / 60;
        return minutes % 60 == 0 ? hours + "h" : hours + "h " + minutes % 60 + "m";
    }

    static String tail(String text, int lines) {
        List<String> all = text.lines().toList();
        return String.join("\n", all.subList(Math.max(0, all.size() - lines), all.size()));
    }

    /** Resolves the project path and checks that it is a Maven project root. */
    Path validatedProject() {
        Path project = projectPath.toAbsolutePath().normalize();
        if (!Files.isDirectory(project)) {
            throw new ParameterException(spec.commandLine(), "Project folder does not exist: " + project);
        }
        if (!Files.isRegularFile(project.resolve("pom.xml"))) {
            throw new ParameterException(spec.commandLine(), "No pom.xml found in " + project);
        }
        return project;
    }
}
