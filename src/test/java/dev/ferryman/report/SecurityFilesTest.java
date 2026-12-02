package dev.ferryman.report;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class SecurityFilesTest {

    @TempDir
    Path tempDir;

    @Test
    void findsTheSecurityClassesOfTheSecurity7Fixture() {
        assertThat(SecurityFiles.in(Path.of("src/test/projects/security7"))).containsExactly(
                "src/main/java/demo/SecurityConfig.java",
                "src/main/java/demo/SignedInUserAuthorizationManager.java",
                "src/test/java/demo/SecurityRulesTest.java");
    }

    @Test
    void findsNothingInAProjectWithoutSpringSecurity() {
        assertThat(SecurityFiles.in(Path.of("src/test/projects/jackson3"))).isEmpty();
    }

    @Test
    void skipsBuildOutputAndToleratesOddEncodings() throws IOException {
        write("target/generated/Gen.java", "import org.springframework.security.core.Authentication;");
        write("api/target/Gen.java", "import org.springframework.security.core.Authentication;");
        write("api/src/main/java/A.java", "class A { org.springframework.security.core.Authentication a; }");
        Files.write(tempDir.resolve("api/src/main/java/B.java"), new byte[] {(byte) 0xE9, 'x'});

        assertThat(SecurityFiles.in(tempDir)).containsExactly("api/src/main/java/A.java");
    }

    private void write(String path, String content) throws IOException {
        Path file = tempDir.resolve(path);
        Files.createDirectories(file.getParent());
        Files.writeString(file, content);
    }
}
