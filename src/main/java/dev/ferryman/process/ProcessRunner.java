package dev.ferryman.process;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Runs a host process (the docker or git CLI), capturing both output streams and enforcing a timeout.
 * Never used to build target projects; those run inside the sandbox.
 */
public final class ProcessRunner {

    /** How long to wait for the process to exit after {@code onTimeout} ran, before force-killing it. */
    private static final Duration KILL_GRACE = Duration.ofSeconds(30);

    private static final Duration READER_JOIN = Duration.ofSeconds(10);

    private ProcessRunner() {}

    /** Runs {@code command} in the current directory with no input and no timeout action. */
    public static ProcessResult run(List<String> command, Duration timeout) {
        return run(command, null, null, timeout, () -> {});
    }

    /**
     * @param workingDir folder to run in, or {@code null} for the current directory
     * @param stdin      bytes to write to the process, or {@code null} for none
     * @param onTimeout  called once when the timeout hits (or the caller is interrupted), e.g. to kill a container
     * @throws ProcessException when the process cannot be started or the caller is interrupted
     */
    public static ProcessResult run(
            List<String> command, Path workingDir, byte[] stdin, Duration timeout, Runnable onTimeout) {
        long start = System.nanoTime();
        Process process;
        try {
            ProcessBuilder builder = new ProcessBuilder(command);
            if (workingDir != null) {
                builder.directory(workingDir.toFile());
            }
            process = builder.start();
        } catch (IOException e) {
            throw new ProcessException("Could not start '" + command.get(0) + "'", e);
        }

        ByteArrayOutputStream stdout = new ByteArrayOutputStream();
        ByteArrayOutputStream stderr = new ByteArrayOutputStream();
        Thread outReader = drain(process.getInputStream(), stdout, "stdout");
        Thread errReader = drain(process.getErrorStream(), stderr, "stderr");

        boolean timedOut = false;
        try {
            writeStdin(process, stdin);
            if (!process.waitFor(timeout.toMillis(), TimeUnit.MILLISECONDS)) {
                timedOut = true;
                onTimeout.run();
                if (!process.waitFor(KILL_GRACE.toMillis(), TimeUnit.MILLISECONDS)) {
                    process.destroyForcibly();
                    process.waitFor();
                }
            }
            outReader.join(READER_JOIN);
            errReader.join(READER_JOIN);
        } catch (InterruptedException e) {
            onTimeout.run();
            process.destroyForcibly();
            Thread.currentThread().interrupt();
            throw new ProcessException("Interrupted while waiting for " + String.join(" ", command), e);
        }

        return new ProcessResult(
                process.exitValue(),
                text(stdout),
                text(stderr),
                timedOut,
                Duration.ofNanos(System.nanoTime() - start));
    }

    private static void writeStdin(Process process, byte[] stdin) {
        try (OutputStream in = process.getOutputStream()) {
            if (stdin != null) {
                in.write(stdin);
            }
        } catch (IOException e) {
            // The process exited before reading all input; its exit code and stderr tell the story.
        }
    }

    private static Thread drain(InputStream stream, ByteArrayOutputStream target, String name) {
        return Thread.ofPlatform().name("ferryman-" + name).daemon().start(() -> {
            try (stream) {
                byte[] buffer = new byte[8192];
                int read;
                while ((read = stream.read(buffer)) != -1) {
                    synchronized (target) {
                        target.write(buffer, 0, read);
                    }
                }
            } catch (IOException e) {
                // Stream closed because the process was killed; keep what was captured so far.
            }
        });
    }

    private static String text(ByteArrayOutputStream buffer) {
        synchronized (buffer) {
            return buffer.toString(StandardCharsets.UTF_8);
        }
    }
}
