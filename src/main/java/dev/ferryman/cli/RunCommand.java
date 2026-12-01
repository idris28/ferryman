package dev.ferryman.cli;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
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

    @Override
    public Integer call() {
        Path project = validatedProject();
        spec.commandLine().getOut().printf("Project: %s%n", project);
        spec.commandLine().getOut().println("Baseline build is not wired up yet.");
        return EXIT_GREEN;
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
