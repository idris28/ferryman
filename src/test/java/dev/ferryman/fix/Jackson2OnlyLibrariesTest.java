package dev.ferryman.fix;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.ferryman.errors.BuildError;
import dev.ferryman.errors.MavenErrorParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.api.Test;

class Jackson2OnlyLibrariesTest {

    private final Jackson2OnlyLibraries libraries = Jackson2OnlyLibraries.bundled();

    private static BuildError compile(String message) {
        return new BuildError(BuildError.Kind.COMPILE, "src/main/java/demo/A.java", 10, 5, null, message, message);
    }

    @Test
    void findsTheZjsonpatchCallInTheFixtureAfterTheRecipe() throws IOException {
        List<BuildError> errors = new MavenErrorParser().parse(
                Files.readString(Path.of("src/test/resources/maven-output/jackson2-library-after-recipe.txt")));
        String source = Files.readString(Path.of("src/test/projects/jackson2-library/src/main/java/demo/ChangeTracker.java"))
                .replace("com.fasterxml.jackson.databind", "tools.jackson.databind");

        assertThat(errors).hasSize(1);
        assertThat(libraries.library(errors.get(0), source)).contains("zjsonpatch");
    }

    /** The messages are the real ones from the 2026-12-03 bench (messaging-lib, netzgrafik, basta). */
    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "no suitable method found for fromJson(String,tools.jackson.databind.ObjectMapper) | com.twilio.rest.api.v2010.account.Message | Twilio SDK",
        "no suitable method found for fromJson(InputStream,tools.jackson.databind.ObjectMapper) | com.twilio.rest.api.v2010.account.Message | Twilio SDK",
        "incompatible types: tools.jackson.databind.JsonNode cannot be converted to com.fasterxml.jackson.databind.JsonNode | com.flipkart.zjsonpatch.JsonDiff | zjsonpatch",
        "no suitable method found for validate(tools.jackson.databind.JsonNode) | com.networknt.schema.JsonSchema | networknt json-schema-validator"})
    void findsTheMismatchesSeenInTheBench(String message, String imported, String library) {
        String source = "package demo;\nimport tools.jackson.databind.JsonNode;\nimport " + imported + ";\n";

        assertThat(libraries.library(compile(message), source)).contains(library);
    }

    @Test
    void needsBothAJacksonMismatchAndAnImportOfAKnownLibrary() {
        String zjsonpatch = "import com.flipkart.zjsonpatch.JsonDiff;\n";
        String mismatch = "incompatible types: tools.jackson.databind.JsonNode cannot be converted to "
                + "com.fasterxml.jackson.databind.JsonNode";

        assertThat(libraries.library(compile(mismatch), "import com.example.Other;\n")).isEmpty();
        assertThat(libraries.library(compile("cannot find symbol"), zjsonpatch)).isEmpty();
        assertThat(libraries.library(compile("package tools.jackson.databind does not exist"), zjsonpatch)).isEmpty();
        assertThat(libraries.library(compile(mismatch), "import com.flipkart.zjsonpatchx.Diff;\n")).isEmpty();
        assertThat(libraries.library(compile(mismatch), null)).isEmpty();
        BuildError test = new BuildError(BuildError.Kind.TEST, null, null, null, "demo.ATest#a", mismatch, mismatch);
        assertThat(libraries.library(test, zjsonpatch)).isEmpty();
    }

    @Test
    void readsItsListFormat() {
        Jackson2OnlyLibraries one = Jackson2OnlyLibraries.parse("# comment\n\ncom.example.json   Example JSON\n");
        assertThat(one.library(compile("no suitable method found for read(tools.jackson.databind.JsonNode)"),
                "import com.example.json.Reader;")).contains("Example JSON");
        assertThatThrownBy(() -> Jackson2OnlyLibraries.parse("com.example\n"))
                .hasMessage("Expected '<package> <name>': com.example");
    }
}
