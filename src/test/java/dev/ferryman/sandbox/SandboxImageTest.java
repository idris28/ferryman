package dev.ferryman.sandbox;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class SandboxImageTest {

    private static final String DOCKERFILE = "FROM maven:3.9.12-eclipse-temurin-21\nUSER ferryman\n";

    @TempDir
    Path tempDir;

    private SandboxImage image(FakeDocker docker) {
        return new SandboxImage(SandboxConfig.defaults().withDocker(docker.executable()), DOCKERFILE);
    }

    @Test
    void tagIsAStableHashOfTheDockerfile() {
        assertThat(SandboxImage.tagFor(DOCKERFILE))
                .hasSize(12)
                .matches("[0-9a-f]{12}")
                .isEqualTo(SandboxImage.tagFor(DOCKERFILE))
                .isNotEqualTo(SandboxImage.tagFor(DOCKERFILE + "# changed\n"));
    }

    @Test
    void nameUsesTheFerrymanRepository() {
        SandboxImage image = new SandboxImage(SandboxConfig.defaults(), DOCKERFILE);

        assertThat(image.name()).isEqualTo("ferryman-sandbox:" + SandboxImage.tagFor(DOCKERFILE));
    }

    @Test
    void bundledDockerfileIsOnTheClasspath() {
        assertThat(SandboxImage.bundledDockerfile())
                .contains("eclipse-temurin-21")
                .contains("USER ferryman");
    }

    @Test
    void skipsTheBuildWhenTheImageExists() throws Exception {
        FakeDocker docker = FakeDocker.create(tempDir, "exit 0", "exit 1", "exit 0", "exit 0");
        SandboxImage image = image(docker);

        assertThat(image.ensureBuilt()).isEqualTo(image.name());
        assertThat(docker.calls()).containsExactly("image inspect " + image.name());
    }

    @Test
    void buildsFromTheDockerfileOnStdinWhenTheImageIsMissing() throws Exception {
        FakeDocker docker = FakeDocker.create(
                tempDir, "exit 1", "cat > \"$DIR/stdin\"", "exit 0", "exit 0");
        SandboxImage image = image(docker);

        assertThat(image.ensureBuilt()).isEqualTo(image.name());
        assertThat(docker.calls()).containsExactly(
                "image inspect " + image.name(),
                "build --tag " + image.name() + " -");
        assertThat(Files.readString(tempDir.resolve("stdin"))).isEqualTo(DOCKERFILE);
    }

    @Test
    void reportsAFailedBuild() throws Exception {
        FakeDocker docker = FakeDocker.create(
                tempDir, "exit 1", "cat > /dev/null; echo 'pull access denied' >&2; exit 1", "exit 0", "exit 0");

        assertThatThrownBy(() -> image(docker).ensureBuilt())
                .isInstanceOf(SandboxException.class)
                .hasMessageContaining("failed (exit 1)")
                .hasMessageContaining("pull access denied");
    }
}
