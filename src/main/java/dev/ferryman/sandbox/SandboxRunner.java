package dev.ferryman.sandbox;

import dev.ferryman.process.ProcessResult;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Runs a command inside a fresh, throw-away sandbox container.
 *
 * <p>The project is bind-mounted read-write at {@value #WORKDIR}, the shared Maven cache volume at
 * {@value #CACHE_DIR}. CPU and memory are limited, capabilities are dropped, and the container is
 * killed when the timeout is hit.
 */
public final class SandboxRunner {

    public static final String WORKDIR = "/work";
    public static final String CACHE_DIR = "/m2";

    /** MAVEN_ARGS as set in the image's Dockerfile; repeated when Ferryman adds to it. */
    static final String IMAGE_MAVEN_ARGS = "-Dmaven.repo.local=/m2/repository"
            + " -Daether.syncContext.named.factory=file-lock -Daether.syncContext.named.nameMapper=file-gav";

    /** Where the excluded-tests file is mounted; Surefire and Failsafe append its patterns to the project's. */
    static final String EXCLUDES_FILE = "/ferryman/test-excludes.txt";

    /** {@code docker run} exits with 125 when Docker itself failed, before the command started. */
    static final int DOCKER_RUN_ERROR = 125;

    private static final Duration KILL_TIMEOUT = Duration.ofSeconds(30);

    private final SandboxConfig config;
    private final SandboxImage image;
    private Path excludesFile;

    public SandboxRunner(SandboxConfig config) {
        this(config, new SandboxImage(config));
    }

    public SandboxRunner(SandboxConfig config, SandboxImage image) {
        this.config = Objects.requireNonNull(config, "config");
        this.image = Objects.requireNonNull(image, "image");
    }

    /**
     * Runs {@code command} in {@code project} inside the sandbox.
     *
     * @throws SandboxException when Docker is unavailable or fails before the command runs
     */
    public SandboxResult run(Path project, List<String> command, Duration timeout) {
        return run(project, List.of(), command, timeout);
    }

    /**
     * Like {@link #run(Path, List, Duration)}, and also mounts each of {@code readOnlyMounts} read-only at its
     * own host path, e.g. the main repository's {@code .git} folder that a worktree's {@code .git} file points to.
     */
    public SandboxResult run(Path project, List<Path> readOnlyMounts, List<String> command, Duration timeout) {
        Objects.requireNonNull(project, "project");
        Objects.requireNonNull(readOnlyMounts, "readOnlyMounts");
        if (command.isEmpty()) {
            throw new IllegalArgumentException("command must not be empty");
        }
        if (timeout.isZero() || timeout.isNegative()) {
            throw new IllegalArgumentException("timeout must be positive");
        }

        String imageName = image.ensureBuilt();
        String containerName = "ferryman-" + UUID.randomUUID();
        List<String> dockerRun = dockerRunCommand(imageName, containerName, project, readOnlyMounts, command);

        ProcessResult output = DockerCli.run(dockerRun, null, timeout, () -> kill(containerName));

        if (!output.timedOut() && output.exitCode() == DOCKER_RUN_ERROR) {
            throw new SandboxException("docker run failed:\n" + output.stderr().strip());
        }
        return new SandboxResult(
                output.exitCode(), output.stdout(), output.stderr(), output.timedOut(), output.duration());
    }

    List<String> dockerRunCommand(String imageName, String containerName, Path project, List<String> command) {
        return dockerRunCommand(imageName, containerName, project, List.of(), command);
    }

    List<String> dockerRunCommand(
            String imageName, String containerName, Path project, List<Path> readOnlyMounts, List<String> command) {
        String source = project.toAbsolutePath().normalize().toString();
        List<String> args = new ArrayList<>(List.of(
                config.docker(), "run",
                "--rm",
                "--name", containerName,
                "--label", "dev.ferryman.sandbox=true",
                "--init",
                "--cpus", config.cpus(),
                "--memory", config.memory(),
                "--memory-swap", config.memory(),
                "--pids-limit", "2048",
                "--cap-drop", "ALL",
                "--security-opt", "no-new-privileges",
                "--mount", "type=bind," + csvField("source=" + source) + ",target=" + WORKDIR,
                "--mount", "type=volume,source=" + config.cacheVolume() + ",target=" + CACHE_DIR));
        for (Path mount : readOnlyMounts) {
            String path = mount.toAbsolutePath().normalize().toString();
            args.addAll(List.of(
                    "--mount", "type=bind," + csvField("source=" + path) + "," + csvField("target=" + path) + ",readonly"));
        }
        if (!config.excludedTests().isEmpty()) {
            String file = excludesFile().toString();
            args.addAll(List.of(
                    "--mount", "type=bind," + csvField("source=" + file) + ",target=" + EXCLUDES_FILE + ",readonly",
                    "--env", "MAVEN_ARGS=" + IMAGE_MAVEN_ARGS
                            + " -Dsurefire.excludesFile=" + EXCLUDES_FILE
                            + " -Dfailsafe.excludesFile=" + EXCLUDES_FILE));
        }
        args.addAll(List.of("--workdir", WORKDIR, imageName));
        args.addAll(command);
        return args;
    }

    /** The excluded tests as a Surefire excludes file, written once per runner. */
    private synchronized Path excludesFile() {
        if (excludesFile == null) {
            try {
                Path file = Files.createTempFile("ferryman-test-excludes", ".txt");
                file.toFile().deleteOnExit();
                Files.writeString(file, "# Left out by ferryman (tests the sandbox can't run)\n" + String.join("\n",
                        config.excludedTests().stream().map(SandboxConfig::surefirePattern).toList()) + "\n");
                excludesFile = file;
            } catch (IOException e) {
                throw new SandboxException("Could not write the excluded-tests file: " + e.getMessage());
            }
        }
        return excludesFile;
    }

    /** Quotes a {@code --mount} field when needed; Docker parses the value as CSV. */
    static String csvField(String field) {
        if (field.contains(",") || field.contains("\"")) {
            return "\"" + field.replace("\"", "\"\"") + "\"";
        }
        return field;
    }

    private void kill(String containerName) {
        // Killing the docker CLI alone can leave the container running, so kill the container itself.
        DockerCli.run(List.of(config.docker(), "kill", containerName), null, KILL_TIMEOUT, () -> {});
    }
}
