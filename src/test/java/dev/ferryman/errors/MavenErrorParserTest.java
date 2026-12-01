package dev.ferryman.errors;

import static dev.ferryman.errors.BuildError.Kind.COMPILE;
import static dev.ferryman.errors.BuildError.Kind.OTHER;
import static dev.ferryman.errors.Samples.lines;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** One test per sample in src/test/resources/maven-output, asserting the exact records. */
class MavenErrorParserTest {

    private final MavenErrorParser parser = new MavenErrorParser();

    private List<BuildError> parse(String sample) {
        String output = Samples.load(sample);
        List<BuildError> errors = parser.parse(output);
        Samples.assertEveryErrorLineKeptOnce(output, errors);
        return errors;
    }

    // --- green builds

    @ParameterizedTest
    @ValueSource(strings = {"spring-boot-green.txt", "multi-module.txt", "petclinic-build-03.txt", "petclinic-build-04.txt"})
    void greenBuildsHaveNoErrors(String sample) {
        // petclinic-build-03/04 also contain [WARNING] lines in javac format (deprecations); those are not errors.
        assertThat(parse(sample)).isEmpty();
    }

    // --- compile errors

    @Test
    void compileError() {
        String sample = "compile-error.txt";

        assertThat(parse(sample)).containsExactly(new BuildError(
                COMPILE,
                "src/main/java/demo/Greeter.java",
                6,
                27,
                "variable nam",
                "cannot find symbol",
                lines(sample, 15, 15, 17, 19, 28, 38)));
    }

    @Test
    void boot4CompileErrors() {
        String sample = "boot4-compile-errors.txt";

        assertThat(parse(sample)).containsExactly(
                new BuildError(
                        COMPILE,
                        "src/test/java/demo/DemoApplicationTests.java",
                        8,
                        50,
                        "org.springframework.boot.test.mock.mockito",
                        "package org.springframework.boot.test.mock.mockito does not exist",
                        // The COMPILATION ERROR header and Maven's closing goal block go with the first error.
                        lines(sample, 23, 23, 25, 25, 41, 42, 50, 56)),
                new BuildError(
                        COMPILE,
                        "src/test/java/demo/GreetingServiceTests.java",
                        9,
                        50,
                        "org.springframework.boot.test.mock.mockito",
                        "package org.springframework.boot.test.mock.mockito does not exist",
                        lines(sample, 26, 26, 43, 43)),
                new BuildError(
                        COMPILE,
                        "src/test/java/demo/DemoApplicationTests.java",
                        13,
                        6,
                        "class MockBean",
                        "cannot find symbol",
                        lines(sample, 27, 29, 44, 46)),
                new BuildError(
                        COMPILE,
                        "src/test/java/demo/GreetingServiceTests.java",
                        14,
                        6,
                        "class MockBean",
                        "cannot find symbol",
                        lines(sample, 30, 32, 47, 49)));
    }

    // --- other

    @Test
    void petclinicFormattingViolation() {
        String sample = "petclinic-build-01.txt";

        assertThat(parse(sample)).containsExactly(new BuildError(
                OTHER,
                "src/test/java/org/springframework/samples/petclinic/system/CrashControllerIntegrationTests.java",
                null,
                null,
                "io.spring.javaformat:spring-javaformat-maven-plugin:0.0.47:validate",
                "Formatting violations found in the following files:",
                lines(sample, 1579, 1589)));
    }

    @Test
    void keepsUnknownErrorLinesAsOther() {
        String output = "[INFO] Building x\n[ERROR] Something nobody has seen before\n[INFO] BUILD FAILURE\n";

        assertThat(parser.parse(output)).containsExactly(new BuildError(
                OTHER, null, null, null, null, "Something nobody has seen before",
                "[ERROR] Something nobody has seen before"));
    }

    @Test
    void makesHostPathsRelativeToTheGivenRoot() {
        MavenErrorParser hostParser = new MavenErrorParser("/Users/someone/app/", List.of());
        String output = "[ERROR] /Users/someone/app/src/main/java/A.java:[1,2] ';' expected\n";

        assertThat(hostParser.parse(output)).singleElement()
                .extracting(BuildError::file)
                .isEqualTo("src/main/java/A.java");
    }
}
