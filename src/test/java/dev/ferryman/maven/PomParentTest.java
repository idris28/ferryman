package dev.ferryman.maven;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class PomParentTest {

    @TempDir
    Path tempDir;

    @Test
    void readsTheSpringBootParentOfAFixtureProject() {
        PomParent parent = PomParent.read(Path.of("src/test/projects/spring-boot-green/pom.xml")).orElseThrow();

        assertThat(parent).isEqualTo(new PomParent("org.springframework.boot", "spring-boot-starter-parent", "3.5.6"));
        assertThat(parent.isSpringBootStarterParent()).isTrue();
        assertThat(parent.coordinates()).isEqualTo("org.springframework.boot:spring-boot-starter-parent:3.5.6");
    }

    @Test
    void emptyWithoutAParent() {
        assertThat(PomParent.read(Path.of("src/test/projects/red-tests/pom.xml"))).isEmpty();
    }

    @Test
    void recognisesOtherParents() {
        PomParent parent = PomParent.read(Path.of("src/test/projects/multi-module/core/pom.xml")).orElseThrow();

        assertThat(parent.artifactId()).isEqualTo("multi-module");
        assertThat(parent.isSpringBootStarterParent()).isFalse();
    }

    @Test
    void ignoresVersionElementsOutsideTheParent() throws IOException {
        Path pom = tempDir.resolve("pom.xml");
        Files.writeString(pom, """
                <project>
                  <version>1.0.0</version>
                  <parent>
                    <groupId>org.springframework.boot</groupId>
                    <artifactId>spring-boot-starter-parent</artifactId>
                    <!-- the version below is what counts -->
                    <version> 4.0.10 </version>
                  </parent>
                </project>
                """);

        assertThat(PomParent.read(pom)).map(PomParent::version).contains("4.0.10");
    }

    @Test
    void refusesDoctypes() throws IOException {
        Path pom = tempDir.resolve("pom.xml");
        Files.writeString(pom, """
                <?xml version="1.0"?>
                <!DOCTYPE project [<!ENTITY x SYSTEM "file:///etc/passwd">]>
                <project><parent><groupId>&x;</groupId></parent></project>
                """);

        assertThatThrownBy(() -> PomParent.read(pom)).isInstanceOf(IllegalArgumentException.class);
    }
}
