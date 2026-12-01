package dev.ferryman.maven;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.ferryman.maven.ParentUpdateParser.ParentUpdate;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class ParentUpdateParserTest {

    private final ParentUpdateParser parser = new ParentUpdateParser();

    /** Real output of versions-maven-plugin 2.25.3, recorded in the sandbox. */
    private static String load(String name) throws IOException {
        try (InputStream in = ParentUpdateParserTest.class.getResourceAsStream("/stage1-output/" + name)) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    @Test
    void readsTheNewerParentVersion() throws IOException {
        assertThat(parser.parse(load("display-parent-updates.txt"))).contains(new ParentUpdate(
                "org.springframework.boot", "spring-boot-starter-parent", "4.0.10", "4.2.0"));
    }

    @Test
    void emptyWhenTheParentIsTheLatestVersion() throws IOException {
        assertThat(parser.parse(load("display-parent-updates-latest.txt"))).isEmpty();
    }

    @Test
    void emptyForOutputWithoutParentInformation() throws IOException {
        assertThat(parser.parse(load("update-parent.txt"))).isEmpty();
    }

    @Test
    void acceptsDotPaddingBetweenNameAndVersions() {
        String output = """
                [INFO] The parent project has a newer version:
                [INFO]   org.springframework.boot:spring-boot-starter-parent ...... 4.0.10 -> 4.2.0
                """;

        assertThat(parser.parse(output)).map(ParentUpdate::newVersion).contains("4.2.0");
    }

    @Test
    void failsLoudlyOnAnUnexpectedFormat() {
        String output = "[INFO] The parent project has a newer version:\n[INFO] something else\n";

        assertThatThrownBy(() -> parser.parse(output)).isInstanceOf(IllegalArgumentException.class);
    }
}
