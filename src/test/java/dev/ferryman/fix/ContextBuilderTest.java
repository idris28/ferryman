package dev.ferryman.fix;

import static org.assertj.core.api.Assertions.assertThat;

import dev.ferryman.errors.BuildError;
import dev.ferryman.errors.ErrorIdentity;
import dev.ferryman.errors.MavenErrorParser;
import dev.ferryman.runstore.Attempt;
import dev.ferryman.runstore.RunStore;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Runs on a copy of the jackson3 fixture with errors parsed from its recorded sandbox builds. */
class ContextBuilderTest {

    @TempDir
    Path tempDir;

    private Path project;
    private RunStore runStore;
    private ContextBuilder builder;
    private final FailureClasses classes = FailureClasses.bundled();

    @BeforeEach
    void setUp() throws IOException {
        project = copy(Path.of("src/test/projects/jackson3"), tempDir.resolve("jackson3"));
        runStore = RunStore.create(tempDir.resolve("runs"));
        builder = new ContextBuilder(project, runStore, new EditPolicy(false));
    }

    private static List<BuildError> errors(String sample) throws IOException {
        try (InputStream in = ContextBuilderTest.class.getResourceAsStream("/maven-output/" + sample)) {
            return new MavenErrorParser().parse(new String(in.readAllBytes(), StandardCharsets.UTF_8));
        }
    }

    private FailureClasses.FailureClass failureClass(String name) {
        return classes.get(name).orElseThrow();
    }

    @Test
    void compileErrorGetsItsFileThePomAndTheProjectTypesItUses() throws IOException {
        BuildError missingCustomizer = errors("jackson3-after-recipe.txt").get(1);

        FixContext context = builder.build(missingCustomizer, failureClass("JACKSON_3"));

        assertThat(context.editableFiles().keySet())
                .containsExactly("src/main/java/demo/JacksonConfig.java", "pom.xml");
        assertThat(context.editableFiles().get("src/main/java/demo/JacksonConfig.java"))
                .contains("Jackson2ObjectMapperBuilderCustomizer skipNullFields()");
        // Jackson2ObjectMapperBuilderCustomizer and SimpleModule are library types: not in the project.
        assertThat(context.relatedFiles().keySet())
                .containsExactly("src/main/java/demo/Money.java", "src/main/java/demo/MoneySerializer.java");
        assertThat(context.allowedFiles()).containsExactly("src/main/java/demo/JacksonConfig.java", "pom.xml");
        assertThat(context.filesSent()).hasSize(4);
        assertThat(context.errorKey()).isEqualTo(ErrorIdentity.of(missingCustomizer));
        assertThat(context.previousAttempts()).isEmpty();
    }

    @Test
    void generatedCodeIsShownReadOnlyAndBuildConfigGetsThePomToFixTheGenerator() throws IOException {
        Path buildConfig = copy(Path.of("src/test/projects/build-config"), tempDir.resolve("build-config"));
        Files.copy(Path.of("src/test/resources/poms/build-config-after-recipe.xml"), buildConfig.resolve("pom.xml"),
                StandardCopyOption.REPLACE_EXISTING);
        BuildError javax = errors("build-config-after-recipe.txt").stream()
                .filter(error -> error.message().contains("javax.validation")).findFirst().orElseThrow();
        assertThat(javax.file()).startsWith("target/generated-sources/openapi/src/main/java/demo/api/");
        Path generated = buildConfig.resolve(javax.file());
        Files.createDirectories(generated.getParent());
        Files.writeString(generated, "package demo.api;\nimport javax.validation.Valid;\n");
        ContextBuilder generatedProject = new ContextBuilder(buildConfig, runStore, new EditPolicy(false));

        FixContext context = generatedProject.build(javax, failureClass("BUILD_CONFIG"));

        assertThat(context.editableFiles().keySet()).containsExactly("pom.xml");
        assertThat(context.editableFiles().get("pom.xml")).contains("<useSpringBoot4>true</useSpringBoot4>");
        assertThat(context.relatedFiles()).containsKey(javax.file());
        assertThat(context.allowedFiles()).containsExactly("pom.xml");

        FixContext unknown = generatedProject.build(javax, failureClass("UNKNOWN"));
        assertThat(unknown.editableFiles()).isEmpty();
        assertThat(unknown.relatedFiles()).containsKey(javax.file());
    }

    @Test
    void aJackson3TestFailureGetsTheAppsMapperConfigEditableAndItsJacksonSettingsReadOnly() throws IOException {
        Path app = copy(Path.of("src/test/projects/jackson3-config"), tempDir.resolve("jackson3-config"));
        Files.writeString(app.resolve("src/main/resources/application.properties"),
                "\nspring.datasource.password=hunter2\nspring.jackson.time-zone=UTC\n", StandardOpenOption.APPEND);
        BuildError byName = errors("jackson3-config-after-recipe.txt").stream()
                .filter(error -> error.symbol() != null && error.symbol().endsWith("#writesTheStatusByName"))
                .findFirst().orElseThrow();
        ContextBuilder appBuilder = new ContextBuilder(app, runStore, new EditPolicy(false));

        FixContext context = appBuilder.build(byName, failureClass("JACKSON_3"));

        assertThat(context.editableFiles()).containsKey("src/main/java/demo/JacksonConfig.java");
        assertThat(context.relatedFiles().get("src/main/resources/application.properties (spring.jackson settings only)"))
                .isEqualTo("spring.jackson.default-property-inclusion=non_null\n"
                        + "spring.jackson.serialization.indent-output=false\n"
                        + "spring.jackson.time-zone=UTC");
        assertThat(context.relatedFiles().values()).noneMatch(text -> text.contains("hunter2"));
        assertThat(context.allowedFiles()).doesNotContain("src/main/resources/application.properties");

        FixContext otherClass = appBuilder.build(byName, failureClass("UNKNOWN"));
        assertThat(otherClass.editableFiles()).doesNotContainKey("src/main/java/demo/JacksonConfig.java");
        assertThat(otherClass.relatedFiles().keySet()).noneMatch(file -> file.contains("spring.jackson"));
    }

    @Test
    void anAppWithoutJacksonConfigIsOfferedANewOneInItsPackage() throws IOException {
        Path app = copy(Path.of("src/test/projects/jackson3-config"), tempDir.resolve("no-config"));
        Files.delete(app.resolve("src/main/java/demo/JacksonConfig.java"));
        BuildError byName = errors("jackson3-config-after-recipe.txt").stream()
                .filter(error -> error.symbol() != null && error.symbol().endsWith("#writesTheStatusByName"))
                .findFirst().orElseThrow();
        ContextBuilder appBuilder = new ContextBuilder(app, runStore, new EditPolicy(false));

        FixContext context = appBuilder.build(byName, failureClass("JACKSON_3"));

        assertThat(context.newFiles()).containsExactly("src/main/java/demo/JacksonConfig.java");
        assertThat(context.editableFiles().get("src/main/java/demo/JacksonConfig.java"))
                .startsWith("(This file doesn't exist yet.");
        assertThat(context.allowedFiles()).contains("src/main/java/demo/JacksonConfig.java");
        assertThat(appBuilder.build(byName, failureClass("UNKNOWN")).newFiles()).isEmpty();
        assertThat(builder.build(byName, failureClass("JACKSON_3")).newFiles()).as("jackson3 has a JacksonConfig").isEmpty();
    }

    @Test
    void findsMapperConfigurationAndJacksonSettingsInYaml() {
        assertThat(ContextBuilder.yamlJacksonBlock("""
                server:
                  port: 8080
                spring:
                  jackson:
                    default-property-inclusion: non_null
                    serialization:
                      write-dates-as-timestamps: false
                  datasource:
                    url: jdbc:h2:mem:x
                spring.jackson.time-zone: UTC
                """)).isEqualTo("""
                  jackson:
                    default-property-inclusion: non_null
                    serialization:
                      write-dates-as-timestamps: false
                spring.jackson.time-zone: UTC""");
        assertThat(ContextBuilder.yamlJacksonBlock("spring:\n  main:\n    banner-mode: off\n")).isEmpty();
    }

    @Test
    void kotlinSourcesAreFoundAndOffered() throws IOException {
        Files.createDirectories(project.resolve("src/main/kotlin/demo"));
        Files.createDirectories(project.resolve("src/test/kotlin/demo"));
        Files.writeString(project.resolve("src/main/kotlin/demo/Prices.kt"), "package demo\n\nclass Prices\n");
        Files.writeString(project.resolve("src/test/kotlin/demo/PricesTest.kt"), "package demo\n\nclass PricesTest\n");
        BuildError kotlinc = new BuildError(BuildError.Kind.COMPILE, "src/main/kotlin/demo/Prices.kt", 3, 1,
                "ErrorAttributes", "Unresolved reference 'ErrorAttributes'.", "x");
        BuildError kotlinTest = new BuildError(BuildError.Kind.TEST, null, null, null, "demo.PricesTest#total",
                "expected: 3 but was: 4", "x");

        assertThat(builder.sourceRoots()).contains(project.resolve("src/main/kotlin"), project.resolve("src/test/kotlin"));
        FixContext compile = builder.build(kotlinc, failureClass("MODULE_RELOCATION"));
        assertThat(compile.editableFiles()).containsKey("src/main/kotlin/demo/Prices.kt");
        assertThat(compile.relatedFiles()).isEmpty();
        assertThat(builder.sourceExcerpt(kotlinc)).startsWith("src/main/kotlin/demo/Prices.kt\n").contains(">   3 | class Prices");
        FixContext test = builder.build(kotlinTest, failureClass("UNKNOWN"));
        assertThat(test.editableFiles()).containsKey("src/test/kotlin/demo/PricesTest.kt");
    }

    @Test
    void aKotlincErrorInTheKotlinFixtureOffersItsKotlinFile() throws IOException {
        Path app = copy(Path.of("src/test/projects/kotlin-app"), tempDir.resolve("kotlin-app"));
        BuildError missing = errors("kotlin-app-args-split.txt").stream()
                .filter(error -> error.line() == 10).findFirst().orElseThrow();
        ContextBuilder kotlin = new ContextBuilder(app, runStore, new EditPolicy(false));

        FixContext context = kotlin.build(missing, failureClass("MODULE_RELOCATION"));

        assertThat(context.editableFiles()).containsOnlyKeys("src/main/kotlin/demo/HarbourErrorAttributes.kt", "pom.xml");
        assertThat(context.editableFiles().get("src/main/kotlin/demo/HarbourErrorAttributes.kt"))
                .contains("class HarbourErrorAttributes : DefaultErrorAttributes()");
        assertThat(kotlin.sourceExcerpt(missing)).contains(">  10 | class HarbourErrorAttributes");
    }

    @Test
    void aFailedTestGetsTheRootCauseOfItsBuildsReports() throws IOException {
        Path reports = Files.createDirectories(project.resolve("target/surefire-reports"));
        Files.copy(Path.of("src/test/resources/surefire-reports/jag-scss/ca.bc.gov.open.scss.HealthControllerTests.txt"),
                reports.resolve("ca.bc.gov.open.scss.HealthControllerTests.txt"));
        BuildError health = new BuildError(BuildError.Kind.TEST, null, null, null,
                "ca.bc.gov.open.scss.HealthControllerTests#health", "Failed to load ApplicationContext", "x");
        TestReports read = TestReports.read(project);

        FixContext context = builder.build(health, failureClass("UNKNOWN"), read);

        assertThat(context.relatedFiles().get(
                "target/surefire-reports/ca.bc.gov.open.scss.HealthControllerTests.txt (root cause)"))
                .contains("NoUniqueBeanDefinitionException");
        assertThat(context.allowedFiles()).noneMatch(file -> file.contains("surefire-reports"));
        assertThat(builder.sourceExcerpt(health, read)).contains("Root cause, from target/surefire-reports/"
                + "ca.bc.gov.open.scss.HealthControllerTests.txt:\nCaused by: org.springframework.beans.factory.");
        // The reports of another build (e.g. one whose patch was rejected) are not looked at.
        assertThat(builder.build(health, failureClass("UNKNOWN"), TestReports.none()).relatedFiles().keySet())
                .noneMatch(file -> file.endsWith("(root cause)"));
        assertThat(builder.sourceExcerpt(health, TestReports.none())).doesNotContain("Root cause");
    }

    @Test
    void findsTheModulePomOfAFile() throws IOException {
        Files.createDirectories(project.resolve("api/target/generated-sources/x"));
        Files.writeString(project.resolve("api/pom.xml"), "<project/>");

        assertThat(builder.modulePom("api/target/generated-sources/x/A.java")).contains("api/pom.xml");
        assertThat(builder.modulePom("api/src/main/java/demo/A.java")).contains("api/pom.xml");
        // The project's own pom.xml is added anyway, so it isn't a module pom.
        assertThat(builder.modulePom("src/main/java/demo/JacksonConfig.java")).isEmpty();
        assertThat(builder.modulePom("target/generated-sources/A.java")).isEmpty();
    }

    @Test
    void leavesThePomOutWhenTheClassDoesNotAllowPomEdits() throws IOException {
        FixContext context = builder.build(errors("jackson3-after-recipe.txt").get(0), failureClass("SPRING_SECURITY_7"));

        assertThat(context.editableFiles().keySet()).containsExactly("src/main/java/demo/JacksonConfig.java");
    }

    @Test
    void testFailureOffersTheTestAndTheMainCodeItUses() throws IOException {
        BuildError failure = errors("jackson3-tests-fail.txt").get(0);

        FixContext context = builder.build(failure, failureClass("JACKSON_3"));

        // The fix for a failing test usually belongs in main code; test-file changes must pass TestGuard.
        // JACKSON_3 also gets the app's mapper configuration (JacksonConfig), so a fix can apply app-wide.
        assertThat(context.editableFiles().keySet()).containsExactly(
                "src/test/java/demo/OrderJsonServiceTest.java",
                "src/main/java/demo/OrderJsonService.java",
                "src/main/java/demo/Order.java",
                "src/main/java/demo/Money.java",
                "src/main/java/demo/JacksonConfig.java",
                "pom.xml");
        assertThat(context.relatedFiles()).isEmpty();
        assertThat(context.pomRule()).startsWith("Only these changes: add a spring-boot-starter-* dependency");
    }

    @Test
    void neverOffersTestResourcesWithoutTheFlagOrEnvFilesAtAll() throws IOException {
        Files.createDirectories(project.resolve("src/test/resources"));
        Files.writeString(project.resolve("src/test/resources/expected.json"), "{}");
        Files.writeString(project.resolve(".env"), "DB_PASSWORD=hunter2");
        BuildError inResources = new BuildError(BuildError.Kind.OTHER, "src/test/resources/expected.json", 1, 1,
                null, "x", "x");
        BuildError inEnv = new BuildError(BuildError.Kind.OTHER, ".env", 1, 1, null, "x", "x");

        assertThat(builder.build(inResources, failureClass("UNKNOWN")).editableFiles()).isEmpty();
        assertThat(builder.build(inEnv, failureClass("UNKNOWN")).filesSent()).isEmpty();

        ContextBuilder withFlag = new ContextBuilder(project, runStore, new EditPolicy(true));
        assertThat(withFlag.build(inResources, failureClass("UNKNOWN")).editableFiles().keySet())
                .containsExactly("src/test/resources/expected.json", "pom.xml");
        assertThat(withFlag.build(inEnv, failureClass("UNKNOWN")).filesSent()).doesNotContain(".env");
    }

    @Test
    void masksSecretsInTheFilesItSends() throws IOException {
        Files.createDirectories(project.resolve("src/main/resources"));
        Files.writeString(project.resolve("src/main/resources/application.properties"),
                "spring.datasource.password=hunter2\nserver.port=8080\n");
        BuildError inProperties = new BuildError(BuildError.Kind.OTHER, "src/main/resources/application.properties",
                1, 1, null, "x", "x");

        FixContext context = builder.build(inProperties, failureClass("PROPERTY_RENAMED"));

        assertThat(context.secretsMasked()).isEqualTo(1);
        assertThat(context.editableFiles().get("src/main/resources/application.properties"))
                .isEqualTo("spring.datasource.password=<MASKED_SECRET>\nserver.port=8080\n");
        assertThat(builder.sourceExcerpt(inProperties)).contains("<MASKED_SECRET>").doesNotContain("hunter2");
    }

    @Test
    void theFlagOffersThePomForEveryClass() throws IOException {
        ContextBuilder withFlag = new ContextBuilder(project, runStore, new EditPolicy(true));

        FixContext context = withFlag.build(errors("jackson3-after-recipe.txt").get(0), failureClass("SPRING_SECURITY_7"));

        assertThat(context.editableFiles().keySet()).contains("pom.xml");
        assertThat(context.pomRule()).startsWith("Any build change (--allow-build-edits is on)");
    }

    @Test
    void testFailureWithoutAppFrameUsesTheTestClass() {
        BuildError contextFailure = new BuildError(BuildError.Kind.TEST, null, null, null,
                "demo.OrderControllerTest#writesMoneyAsTextDatesAsIsoAndSkipsNulls",
                "java.lang.IllegalStateException: Failed to load ApplicationContext", "[ERROR] ...");

        FixContext context = builder.build(contextFailure, failureClass("UNKNOWN"));

        assertThat(context.editableFiles().keySet()).containsExactly("src/test/java/demo/OrderControllerTest.java");
    }

    @Test
    void dependencyErrorEditsThePom() {
        BuildError unmanaged = new BuildError(BuildError.Kind.DEPENDENCY, null, 23, 21,
                "org.springframework.retry:spring-retry",
                "'dependencies.dependency.version' for org.springframework.retry:spring-retry:jar is missing.", "x");

        FixContext context = builder.build(unmanaged, failureClass("DEPENDENCY_VERSION"));

        assertThat(context.editableFiles().keySet()).containsExactly("pom.xml");
        assertThat(context.relatedFiles()).isEmpty();
    }

    @Test
    void includesEarlierFailedAttemptsForTheSameError() throws IOException {
        BuildError error = errors("jackson3-after-recipe.txt").get(1);
        String key = ErrorIdentity.of(error);
        runStore.record(attempt(1, key, Attempt.Outcome.NEW_ERRORS));
        runStore.record(attempt(2, "COMPILE|other|x|y", Attempt.Outcome.NOT_IMPROVED));

        FixContext context = builder.build(error, failureClass("JACKSON_3"));

        assertThat(context.previousAttempts()).extracting(Attempt::number).containsExactly(1);
    }

    @Test
    void unparsableJavaHasNoRelatedFiles() throws IOException {
        Files.writeString(project.resolve("src/main/java/demo/JacksonConfig.java"), "class {{{ nope");

        FixContext context = builder.build(errors("jackson3-after-recipe.txt").get(1), failureClass("JACKSON_3"));

        assertThat(context.relatedFiles()).isEmpty();
    }

    @Test
    void sourceExcerptMarksTheErrorLine() throws IOException {
        String excerpt = builder.sourceExcerpt(errors("jackson3-after-recipe.txt").get(1));

        assertThat(excerpt.lines().toList())
                .first().isEqualTo("src/main/java/demo/JacksonConfig.java");
        assertThat(excerpt)
                .contains("\n   12 |  */\n   13 | @Configuration\n")
                .contains("\n>  17 |     Jackson2ObjectMapperBuilderCustomizer skipNullFields() {\n")
                .endsWith("\n   22 |     SimpleModule moneyModule() {")
                .doesNotContain("  11 |")
                .doesNotContain("  23 |");
    }

    @Test
    void sourceExcerptWithoutFile() {
        BuildError other = new BuildError(BuildError.Kind.OTHER, null, null, null, null, "boom", "x");

        assertThat(builder.sourceExcerpt(other)).isEqualTo("(no source file for this error)");
    }

    @Test
    void findsSourceRootsOfModules() throws IOException {
        Files.createDirectories(project.resolve("core/src/main/java/demo"));
        Files.createDirectories(project.resolve("target/generated/src/main/java"));

        assertThat(builder.sourceRoots()).containsExactly(
                project.resolve("core/src/main/java"), project.resolve("src/main/java"), project.resolve("src/test/java"));
    }

    private Attempt attempt(int number, String key, Attempt.Outcome outcome) {
        return new Attempt(runStore.runId(), number, Attempt.FIX, key, "JACKSON_3", List.of(), "diff", "why",
                outcome, "", "claude-opus-5-5", 1, 1, BigDecimal.ONE, runStore.now());
    }

    private static Path copy(Path from, Path to) throws IOException {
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
        return to.toRealPath();
    }
}
