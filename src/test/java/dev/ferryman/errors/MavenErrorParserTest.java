package dev.ferryman.errors;

import static dev.ferryman.errors.BuildError.Kind.COMPILE;
import static dev.ferryman.errors.BuildError.Kind.DEPENDENCY;
import static dev.ferryman.errors.BuildError.Kind.OTHER;
import static dev.ferryman.errors.BuildError.Kind.TEST;
import static dev.ferryman.errors.Samples.lines;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import dev.ferryman.errors.BuildError.Kind;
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
    @ValueSource(strings = {
        "spring-boot-green.txt", "multi-module.txt", "petclinic-build-03.txt", "petclinic-build-04.txt",
        "jackson3-fixed.txt"
    })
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

    @Test
    void jackson3AfterTheRecipe() {
        String sample = "jackson3-after-recipe.txt";

        assertThat(parse(sample)).containsExactly(
                new BuildError(
                        COMPILE,
                        "src/main/java/demo/JacksonConfig.java",
                        5,
                        54,
                        "org.springframework.boot.autoconfigure.jackson",
                        "package org.springframework.boot.autoconfigure.jackson does not exist",
                        lines(sample, 16, 16, 18, 18, 30, 31, 35, 41)),
                new BuildError(
                        COMPILE,
                        "src/main/java/demo/JacksonConfig.java",
                        17,
                        5,
                        "class Jackson2ObjectMapperBuilderCustomizer",
                        "cannot find symbol",
                        lines(sample, 19, 21, 32, 34)));
    }

    @Test
    void jackson3PatchWithADifferentCompileError() {
        String sample = "jackson3-new-error.txt";

        assertThat(parse(sample)).containsExactly(
                new BuildError(
                        COMPILE,
                        "src/main/java/demo/JacksonConfig.java",
                        5,
                        54,
                        "class Jackson3ObjectMapperBuilderCustomizer",
                        "cannot find symbol",
                        lines(sample, 16, 16, 18, 20, 32, 35, 39, 45)),
                new BuildError(
                        COMPILE,
                        "src/main/java/demo/JacksonConfig.java",
                        17,
                        5,
                        "class Jackson3ObjectMapperBuilderCustomizer",
                        "cannot find symbol",
                        lines(sample, 21, 23, 36, 38)));
    }

    @Test
    void security7AfterTheRecipeKeepsJavacsRequiredFoundAndReasonLines() {
        List<BuildError> errors = parse("security7-after-recipe.txt");

        assertThat(errors).hasSize(9).allSatisfy(error -> assertThat(error.kind()).isEqualTo(COMPILE));
        assertThat(errors).extracting(BuildError::symbol).containsExactly(
                "class AntPathRequestMatcher", "class AntPathRequestMatcher", "class AntPathRequestMatcher",
                "variable AntPathRequestMatcher", "variable AntPathRequestMatcher", null,
                "method setUserDetailsService(org.springframework.security.core.userdetails.UserDetailsService)",
                null, null);
        BuildError constructor = errors.get(5);
        assertThat(constructor.line()).isEqualTo(55);
        assertThat(constructor.rawExcerpt())
                .contains("\n  required: org.springframework.security.core.userdetails.UserDetailsService\n  found:    no arguments\n")
                .contains("\n[ERROR]   required: org.springframework.security.core.userdetails.UserDetailsService\n");
    }

    // --- test failures

    @Test
    void jackson3TestFailureWithAMultiLineAssertJMessage() {
        String sample = "jackson3-tests-fail.txt";

        // AssertJ's message has blank lines in it; the block still runs to the app frame at line 54.
        assertThat(parse(sample)).containsExactly(new BuildError(
                TEST,
                "demo/OrderJsonServiceTest.java",
                26,
                null,
                "demo.OrderJsonServiceTest#usesTheAppsJacksonSettings",
                "java.lang.AssertionError: Expecting actual: "
                        + "\"{\"id\":7,\"placedOn\":\"2026-12-01\",\"total\":\"3.00 USD\",\"note\":null}\" "
                        + "not to contain: \"note\"",
                lines(sample, 45, 54, 79, 80, 87, 87, 95, 105)));
    }

    @Test
    void redTests() {
        String sample = "red-tests.txt";

        assertThat(parse(sample)).containsExactly(
                new BuildError(
                        TEST,
                        "demo/CalculatorTest.java",
                        22,
                        null,
                        "demo.CalculatorTest#throwsUnexpectedly",
                        "java.lang.IllegalStateException: boom",
                        // per-class line, the block, the Results headers, its own summary item, the totals
                        // and Maven's closing surefire goal block
                        lines(sample, 28, 34, 52, 52, 54, 55, 57, 57, 65, 75)),
                new BuildError(
                        TEST,
                        "demo/CalculatorTest.java",
                        17,
                        null,
                        "demo.CalculatorTest#failsAnAssertion",
                        "org.opentest4j.AssertionFailedError: expected: <5> but was: <4>",
                        lines(sample, 36, 47, 53, 53)));
    }

    @Test
    void petclinicPostgresContextFailure() {
        String sample = "petclinic-build-02.txt";
        MavenErrorParser petclinic = new MavenErrorParser("/work", List.of("org.springframework.samples.petclinic"));
        String output = Samples.load(sample);

        List<BuildError> errors = petclinic.parse(output);

        Samples.assertEveryErrorLineKeptOnce(output, errors);
        // No petclinic frame in either trace: the context failed before any test code ran.
        assertThat(errors).containsExactly(
                new BuildError(
                        TEST,
                        null,
                        null,
                        null,
                        "org.springframework.samples.petclinic.PostgresIntegrationTests#testFindAll",
                        lines(sample, 2497, 2497).strip(),
                        lines(sample, 2495, 2583, 2988, 2989, 2992, 2992, 3000, 3010)),
                new BuildError(
                        TEST,
                        null,
                        null,
                        null,
                        "org.springframework.samples.petclinic.PostgresIntegrationTests#testOwnerDetails",
                        lines(sample, 2586, 2586).strip(),
                        lines(sample, 2585, 2606, 2990, 2990)));
        assertThat(errors.get(0).message()).startsWith("java.lang.IllegalStateException: Failed to load ApplicationContext");
    }

    @Test
    void splitsTestNames() {
        assertThat(MavenErrorParser.splitTestName("demo.FooTest.adds")).containsExactly("demo.FooTest", "adds");
        assertThat(MavenErrorParser.splitTestName("demo.FooTest.adds(int)[1]")).containsExactly("demo.FooTest", "adds(int)[1]");
        assertThat(MavenErrorParser.splitTestName("demo.FooTest")).containsExactly("demo.FooTest", null);
        assertThat(MavenErrorParser.simpleTestName("demo.FooTest#adds(int)[1]")).isEqualTo("FooTest.adds");
        assertThat(MavenErrorParser.simpleTestName("demo.FooTest")).isEqualTo("FooTest");
    }

    // --- dependency errors

    @Test
    void dependencyNotFound() {
        String sample = "dependency-not-found.txt";

        assertThat(parse(sample)).containsExactly(new BuildError(
                DEPENDENCY,
                null,
                null,
                null,
                "dev.ferryman.fixtures:does-not-exist",
                "Could not find artifact dev.ferryman.fixtures:does-not-exist:jar:1.0.0 in central "
                        + "(https://repo.maven.apache.org/maven2)",
                lines(sample, 14, 23)));
    }

    @Test
    void dependencyVersionNoLongerManaged() {
        String sample = "dependency-unmanaged-version.txt";

        // Maven lists the problem twice; both copies and the section around them are one error.
        assertThat(parse(sample)).containsExactly(new BuildError(
                DEPENDENCY,
                "pom.xml",
                23,
                21,
                "org.springframework.retry:spring-retry",
                "'dependencies.dependency.version' for org.springframework.retry:spring-retry:jar is missing.",
                lines(sample, 2, 14)));
    }

    @Test
    void oneErrorPerMissingArtifactInTheOlderOneLineFormat() {
        String output = """
                [ERROR] Failed to execute goal on project app: Could not resolve dependencies for project g:app:jar:1: \
                The following artifacts could not be resolved: g:a:jar:1 (absent), g:b:jar:2 (absent): \
                Could not find artifact g:a:jar:1 in central (https://repo.maven.apache.org/maven2) -> [Help 1]
                [ERROR] Could not find artifact g:b:jar:2 in central (https://repo.maven.apache.org/maven2)
                """;

        assertThat(parser.parse(output))
                .extracting(BuildError::kind, BuildError::symbol)
                .containsExactly(
                        tuple(DEPENDENCY, "g:a"),
                        tuple(DEPENDENCY, "g:b"));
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

    /**
     * Real kotlinc output through kotlin-maven-plugin 2.4.21: promregator after the recipe, with its combined compiler
     * argument split and a moved Spring Boot import added to its one Kotlin file, so that kotlinc reports errors.
     */
    @Test
    void readsKotlincErrorsAsCompileErrorsWithFileLineAndSymbol() {
        List<BuildError> errors = parse("promregator-kotlinc-errors.txt");

        String file = "src/main/java/org/cloudfoundry/promregator/lite/discovery/DiscoveryControllerV2.kt";
        assertThat(errors).extracting(BuildError::kind, BuildError::file, BuildError::line, BuildError::column,
                        BuildError::symbol, BuildError::message)
                .containsExactly(
                        tuple(Kind.COMPILE, file, 11, 45, "error", "Unresolved reference 'error'."),
                        tuple(Kind.COMPILE, file, 13, 26, "ErrorAttributes", "Unresolved reference 'ErrorAttributes'."));
        // The repeat in Maven's "Failed to execute goal" summary and the goal itself belong to the first error.
        assertThat(errors.get(0).rawExcerpt()).contains("kotlin-maven-plugin:2.4.21:compile");
    }

    /** Real output: promregator after the recipe, where Kotlin 2.4.21 rejects a combined compiler argument. */
    @Test
    void aRejectedKotlinArgumentIsAnOtherErrorWithoutAFile() {
        List<BuildError> errors = parse("promregator-kotlin-args.txt");

        assertThat(errors).extracting(BuildError::kind, BuildError::file).allSatisfy(
                kindAndFile -> assertThat(kindAndFile.toList()).containsExactly(Kind.OTHER, null));
        assertThat(errors).extracting(BuildError::message)
                .anySatisfy(message -> assertThat(message).contains("Unknown -Xjsr305 mode: strict -Xopt-in=kotlin.RequiresOptIn"));
    }

    /** Real output: the kotlin-app fixture after the recipe and the split compiler argument. */
    @Test
    void readsEveryKotlincErrorOfTheKotlinFixture() {
        List<BuildError> errors = parse("kotlin-app-args-split.txt");

        assertThat(errors).extracting(BuildError::kind).containsOnly(Kind.COMPILE);
        assertThat(errors).extracting(BuildError::file).containsOnly("src/main/kotlin/demo/HarbourErrorAttributes.kt");
        assertThat(errors).extracting(BuildError::line, BuildError::symbol).containsExactlyInAnyOrder(
                tuple(4, "error"), tuple(10, "DefaultErrorAttributes"), tuple(13, "DefaultErrorAttributes"),
                tuple(13, "getErrorAttributes"));
    }

    /**
     * Real output: the kotlin-app fixture with its Kotlin source fixed but without the restclient starter, so all five
     * Kotlin tests (backtick names with spaces) fail. Every one is a TEST error; nothing is left over as OTHER.
     */
    @Test
    void readsKotlinTestNamesWithSpaces() {
        List<BuildError> errors = parse("kotlin-app-tests-fail.txt");

        assertThat(errors).extracting(BuildError::kind).containsOnly(Kind.TEST);
        assertThat(errors).extracting(BuildError::symbol).containsExactlyInAnyOrder(
                "demo.ShipsTest#an unknown ship is not found", "demo.ShipsTest#error bodies keep the status",
                "demo.ShipsTest#finds one ship", "demo.ShipsTest#error bodies name the service",
                "demo.ShipsTest#lists ships by name");
        assertThat(errors.get(0).message()).startsWith("org.junit.jupiter.api.extension.ParameterResolutionException");
    }

    @Test
    void aBacktickTestNameMayStartWithACapital() {
        assertThat(MavenErrorParser.splitTestName("demo.ShipsTest.GET returns ships"))
                .containsExactly("demo.ShipsTest", "GET returns ships");
        assertThat(MavenErrorParser.splitTestName("demo.ShipsTest")).containsExactly("demo.ShipsTest", null);
        assertThat(MavenErrorParser.splitTestName("demo.Outer.Inner")).containsExactly("demo.Outer.Inner", null);
    }
}
