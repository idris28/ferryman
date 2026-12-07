package dev.ferryman.git;

import dev.ferryman.process.ProcessResult;
import dev.ferryman.process.ProcessRunner;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/** Creates small throw-away git repositories for tests. */
public final class TestRepos {

    private TestRepos() {}

    /** A repository on branch {@code main} with one commit containing {@code pom.xml}. */
    public static Path create(Path folder) throws IOException {
        Files.createDirectories(folder);
        git(folder, "init", "--quiet", "--initial-branch=main");
        git(folder, "config", "user.name", "Test User");
        git(folder, "config", "user.email", "test@example.com");
        git(folder, "config", "commit.gpgSign", "false");
        Files.writeString(folder.resolve("pom.xml"), "<project/>\n");
        Files.writeString(folder.resolve(".gitignore"), "target/\n");
        git(folder, "add", "--all");
        git(folder, "commit", "--quiet", "--message", "Initial commit");
        return folder;
    }

    /** A repository on branch {@code main} whose one commit holds a copy of {@code fixture}. */
    public static Path fromFixture(Path fixture, Path folder) throws IOException {
        Files.createDirectories(folder);
        try (var paths = Files.walk(fixture)) {
            for (Path path : (Iterable<Path>) paths::iterator) {
                Path target = folder.resolve(fixture.relativize(path).toString());
                if (Files.isDirectory(path)) {
                    Files.createDirectories(target);
                } else {
                    Files.copy(path, target);
                }
            }
        }
        Files.writeString(folder.resolve(".gitignore"), "target/\n");
        git(folder, "init", "--quiet", "--initial-branch=main");
        git(folder, "config", "user.name", "Test User");
        git(folder, "config", "user.email", "test@example.com");
        git(folder, "config", "commit.gpgSign", "false");
        git(folder, "add", "--all");
        git(folder, "commit", "--quiet", "--message", "Initial commit");
        return folder;
    }

    public static String git(Path folder, String... args) {
        ProcessResult result = gitResult(folder, args);
        if (!result.succeeded()) {
            throw new IllegalStateException("git " + String.join(" ", args) + " failed: " + result.stderr());
        }
        return result.stdout();
    }

    /** Runs git without checking the result, for commands that are expected to fail. */
    public static ProcessResult gitResult(Path folder, String... args) {
        List<String> command = new ArrayList<>(List.of("git", "-c", "core.hooksPath=/dev/null"));
        command.addAll(List.of(args));
        return ProcessRunner.run(command, folder, null, Duration.ofSeconds(30), () -> {});
    }
}
