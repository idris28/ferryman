package dev.ferryman.sandbox;

import dev.ferryman.process.ProcessException;
import dev.ferryman.process.ProcessResult;
import dev.ferryman.process.ProcessRunner;
import java.time.Duration;
import java.util.List;

/** Runs the docker CLI on the host and turns "could not start" into a {@link SandboxException}. */
final class DockerCli {

    private DockerCli() {}

    static ProcessResult run(List<String> command, byte[] stdin, Duration timeout, Runnable onTimeout) {
        try {
            return ProcessRunner.run(command, null, stdin, timeout, onTimeout);
        } catch (ProcessException e) {
            String message = e.getCause() instanceof InterruptedException
                    ? e.getMessage()
                    : "Could not start '" + command.get(0) + "'. Is Docker installed and on the PATH?";
            throw new SandboxException(message, e);
        }
    }
}
