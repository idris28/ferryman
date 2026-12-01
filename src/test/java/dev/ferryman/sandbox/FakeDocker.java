package dev.ferryman.sandbox;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.List;

/**
 * A shell script that stands in for the docker CLI in tests. Every call appends its arguments to
 * {@code calls.log}; each docker subcommand gets its own shell snippet.
 */
public final class FakeDocker {

    private final Path dir;
    private final Path script;

    private FakeDocker(Path dir) {
        this.dir = dir;
        this.script = dir.resolve("docker");
    }

    /**
     * @param dir     an empty temp folder
     * @param inspect shell for {@code docker image inspect}
     * @param build   shell for {@code docker build} (stdin holds the Dockerfile)
     * @param run     shell for {@code docker run}
     * @param kill    shell for {@code docker kill}
     */
    public static FakeDocker create(Path dir, String inspect, String build, String run, String kill) throws IOException {
        FakeDocker fake = new FakeDocker(dir);
        String body = """
                #!/bin/sh
                DIR="$(cd "$(dirname "$0")" && pwd)"
                printf '%%s\\n' "$*" >> "$DIR/calls.log"
                case "$1" in
                  image) %s ;;
                  build) %s ;;
                  run)   %s ;;
                  kill)  %s ;;
                  *)     echo "unexpected: $*" >&2; exit 99 ;;
                esac
                """.formatted(inspect, build, run, kill);
        Files.writeString(fake.script, body);
        Files.setPosixFilePermissions(fake.script, PosixFilePermissions.fromString("rwxr-xr-x"));
        return fake;
    }

    /** Image already present; {@code docker run} executes {@code run}. */
    public static FakeDocker withRun(Path dir, String run) throws IOException {
        return create(dir, "exit 0", "exit 0", run, "exit 0");
    }

    public String executable() {
        return script.toString();
    }

    Path dir() {
        return dir;
    }

    public List<String> calls() throws IOException {
        Path log = dir.resolve("calls.log");
        return Files.exists(log) ? Files.readAllLines(log) : List.of();
    }
}
