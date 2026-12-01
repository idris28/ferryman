package dev.ferryman.sandbox;

import dev.ferryman.process.ProcessResult;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.HexFormat;
import java.util.List;
import java.util.Objects;

/**
 * The sandbox Docker image. Its tag is a hash of the Dockerfile packed into the jar, so changing the
 * Dockerfile automatically leads to a fresh image the next time Ferryman runs.
 */
public final class SandboxImage {

    public static final String REPOSITORY = "ferryman-sandbox";

    static final String DOCKERFILE_RESOURCE = "/sandbox/Dockerfile";

    private static final Duration INSPECT_TIMEOUT = Duration.ofSeconds(30);
    private static final Duration BUILD_TIMEOUT = Duration.ofMinutes(10);

    private final SandboxConfig config;
    private final String dockerfile;

    public SandboxImage(SandboxConfig config) {
        this(config, bundledDockerfile());
    }

    SandboxImage(SandboxConfig config, String dockerfile) {
        this.config = Objects.requireNonNull(config, "config");
        this.dockerfile = Objects.requireNonNull(dockerfile, "dockerfile");
    }

    /** Full image name, e.g. {@code ferryman-sandbox:3f9a1c2b7d4e}. */
    public String name() {
        return REPOSITORY + ":" + tagFor(dockerfile);
    }

    /** Builds the image unless it already exists locally, and returns its name. */
    public String ensureBuilt() {
        String name = name();
        ProcessResult inspect =
                DockerCli.run(List.of(config.docker(), "image", "inspect", name), null, INSPECT_TIMEOUT, () -> {});
        if (inspect.exitCode() == 0 && !inspect.timedOut()) {
            return name;
        }

        // "-" reads the Dockerfile from stdin with an empty build context; the Dockerfile copies no files.
        ProcessResult build = DockerCli.run(
                List.of(config.docker(), "build", "--tag", name, "-"),
                dockerfile.getBytes(StandardCharsets.UTF_8),
                BUILD_TIMEOUT,
                () -> {});
        if (build.timedOut()) {
            throw new SandboxException("Building sandbox image " + name + " took longer than " + BUILD_TIMEOUT);
        }
        if (build.exitCode() != 0) {
            throw new SandboxException("Building sandbox image " + name + " failed (exit " + build.exitCode() + "):\n"
                    + build.stderr().strip());
        }
        return name;
    }

    static String tagFor(String dockerfile) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(dockerfile.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash).substring(0, 12);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is always available", e);
        }
    }

    static String bundledDockerfile() {
        try (InputStream in = SandboxImage.class.getResourceAsStream(DOCKERFILE_RESOURCE)) {
            if (in == null) {
                throw new IllegalStateException(DOCKERFILE_RESOURCE + " is missing from the classpath");
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
