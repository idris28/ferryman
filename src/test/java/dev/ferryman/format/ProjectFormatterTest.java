package dev.ferryman.format;

import static org.assertj.core.api.Assertions.assertThat;

import dev.ferryman.errors.BuildError;
import dev.ferryman.errors.MavenErrorParser;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;

class ProjectFormatterTest {

    private static List<BuildError> errors(String sample) throws IOException {
        try (InputStream in = ProjectFormatterTest.class.getResourceAsStream("/maven-output/" + sample)) {
            return new MavenErrorParser().parse(new String(in.readAllBytes(), StandardCharsets.UTF_8));
        }
    }

    @Test
    void detectsSpringJavaformatInTheFormattingFixture() {
        assertThat(ProjectFormatter.detect(Path.of("src/test/projects/formatting")))
                .contains(new ProjectFormatter(ProjectFormatter.Kind.SPRING_JAVAFORMAT,
                        "io.spring.javaformat:spring-javaformat-maven-plugin"));
    }

    @Test
    void appliesWithoutAVersionSoThePomDecides() {
        ProjectFormatter formatter = ProjectFormatter.detect(Path.of("src/test/projects/formatting")).orElseThrow();

        // Recorded in the sandbox: formatting-apply.txt shows Maven ran spring-javaformat:0.0.47:apply.
        assertThat(formatter.applyCommand())
                .containsExactly("mvn", "-B", "-ntp", "io.spring.javaformat:spring-javaformat-maven-plugin:apply");
    }

    @Test
    void detectsSpotless() {
        String pom = """
                <project><build><plugins><plugin>
                  <groupId>com.diffplug.spotless</groupId>
                  <artifactId>spotless-maven-plugin</artifactId>
                  <version>2.44.0</version>
                </plugin></plugins></build></project>
                """;

        assertThat(ProjectFormatter.detect(pom)).hasValueSatisfying(formatter -> assertThat(formatter.applyCommand())
                .containsExactly("mvn", "-B", "-ntp", "com.diffplug.spotless:spotless-maven-plugin:apply"));
    }

    @Test
    void findsNothingInPomsWithoutAFormatterOrOnlyInPluginManagement() throws IOException {
        assertThat(ProjectFormatter.detect(Path.of("src/test/projects/jackson3"))).isEmpty();
        assertThat(ProjectFormatter.detect("""
                <project><build><pluginManagement><plugins><plugin>
                  <groupId>io.spring.javaformat</groupId><artifactId>spring-javaformat-maven-plugin</artifactId>
                </plugin></plugins></pluginManagement></build></project>
                """)).isEmpty();
        assertThat(ProjectFormatter.detect("<project>")).isEmpty();
        assertThat(ProjectFormatter.detect(Files.createTempDirectory("no-pom"))).isEmpty();
    }

    @Test
    void recognisesTheFormattingErrorsOfPetclinicAndTheFixture() throws IOException {
        assertThat(errors("petclinic-build-01.txt")).singleElement()
                .satisfies(error -> assertThat(ProjectFormatter.isFormattingError(error)).isTrue());
        assertThat(errors("formatting-validate.txt")).singleElement().satisfies(error -> {
            assertThat(ProjectFormatter.isFormattingError(error)).isTrue();
            assertThat(error.file()).isEqualTo("src/main/java/demo/Greeter.java");
        });
    }

    @Test
    void otherErrorsAreNotFormattingErrors() throws IOException {
        assertThat(errors("jackson3-after-recipe.txt")).noneMatch(ProjectFormatter::isFormattingError);
        assertThat(ProjectFormatter.isFormattingError(new BuildError(BuildError.Kind.OTHER, null, null, null,
                "io.spring.javaformat:spring-javaformat-maven-plugin:0.0.47:apply", "x", "x"))).isFalse();
        assertThat(ProjectFormatter.isFormattingError(new BuildError(BuildError.Kind.OTHER, null, null, null,
                "com.diffplug.spotless:spotless-maven-plugin:2.44.0:check", "x", "x"))).isTrue();
    }
}
