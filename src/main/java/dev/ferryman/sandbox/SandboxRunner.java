package dev.ferryman.sandbox;

import dev.ferryman.process.ProcessResult;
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

    /** {@code docker run} exits with 125 when Docker itself failed, before the command started. */
    static final int DOCKER_RUN_ERROR = 125;

    private static final Duration KILL_TIMEOUT = Duration.ofSeconds(30);

    private final SandboxConfig config;
    private final SandboxImage image;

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
        Objects.requireNonNull(project, "project");
        if (command.isEmpty()) {
            throw new IllegalArgumentException("command must not be empty");
        }
        if (timeout.isZero() || timeout.isNegative()) {
            throw new IllegalArgumentException("timeout must be positive");
        }

        String imageName = image.ensureBuilt();
        String containerName = "ferryman-" + UUID.randomUUID();
        List<String> dockerRun = dockerRunCommand(imageName, containerName, project, command);

        ProcessResult output = DockerCli.run(dockerRun, null, timeout, () -> kill(containerName));

        if (!output.timedOut() && output.exitCode() == DOCKER_RUN_ERROR) {
            throw new SandboxException("docker run failed:\n" + output.stderr().strip());
        }
        return new SandboxResult(
                output.exitCode(), output.stdout(), output.stderr(), output.timedOut(), output.duration());
    }

    List<String> dockerRunCommand(String imageName, String containerName, Path project, List<String> command) {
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
                "--mount", "type=volume,source=" + config.cacheVolume() + ",target=" + CACHE_DIR,
                "--workdir", WORKDIR,
                imageName));
        args.addAll(command);
        return args;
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
