package dev.ferryman.baseline;

import static org.assertj.core.api.Assertions.assertThat;

import dev.ferryman.sandbox.SandboxConfig;
import dev.ferryman.sandbox.SandboxRunner;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.util.stream.Stream;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Builds the fixture projects in {@code src/test/projects} in the real sandbox.
 * Excluded by default; run with {@code mvn test -Dgroups=docker}.
 */
@Tag("docker")
class MavenBaselineRunnerDockerTest {

    private static final Path FIXTURES = Path.of("src/test/projects");

    @TempDir
    Path tempDir;

    private final MavenBaselineRunner runner = new MavenBaselineRunner(new SandboxRunner(SandboxConfig.defaults()));

    @Test
    void greenSpringBootProject() throws IOException {
        BaselineResult result = runner.run(copy("spring-boot-green"), Duration.ofMinutes(15));

        assertThat(result.green()).isTrue();
        assertThat(result.tests()).contains(new TestSummary(3, 0, 0, 0));
    }

    @Test
    void redProjectWithFailingTests() throws IOException {
        BaselineResult result = runner.run(copy("red-tests"), Duration.ofMinutes(15));

        assertThat(result.green()).isFalse();
        assertThat(result.tests()).contains(new TestSummary(4, 1, 1, 1));
    }

    @Test
    void multiModuleProject() throws IOException {
        BaselineResult result = runner.run(copy("multi-module"), Duration.ofMinutes(15));

        assertThat(result.green()).isTrue();
        assertThat(result.tests()).contains(new TestSummary(5, 0, 0, 1));
    }

    @Test
    void compileError() throws IOException {
        BaselineResult result = runner.run(copy("compile-error"), Duration.ofMinutes(15));

        assertThat(result.green()).isFalse();
        assertThat(result.tests()).isEmpty();
    }

    /** Builds write target/ folders, so build a copy rather than the checked-in fixture. */
    private Path copy(String fixture) throws IOException {
        Path from = FIXTURES.resolve(fixture);
        Path to = tempDir.resolve("with space").resolve(fixture);
        try (Stream<Path> paths = Files.walk(from)) {
            for (Path path : (Iterable<Path>) paths::iterator) {
                Path target = to.resolve(from.relativize(path).toString());
                if (Files.isDirectory(path)) {
                    Files.createDirectories(target);
                } else {
                    Files.copy(path, target, StandardCopyOption.REPLACE_EXISTING);
                }
            }
        }
        return to;
    }
}
