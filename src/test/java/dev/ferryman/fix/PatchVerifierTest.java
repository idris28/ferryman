package dev.ferryman.fix;

import static dev.ferryman.git.TestRepos.git;
import static org.assertj.core.api.Assertions.assertThat;

import dev.ferryman.errors.BuildError;
import dev.ferryman.errors.MavenErrorParser;
import dev.ferryman.git.GitRepository;
import dev.ferryman.git.TestRepos;
import dev.ferryman.runstore.Attempt.Outcome;
import dev.ferryman.sandbox.FakeDocker;
import dev.ferryman.sandbox.SandboxConfig;
import dev.ferryman.sandbox.SandboxResult;
import dev.ferryman.sandbox.SandboxRunner;
import java.io.IOException;
import java.io.InputStream;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Real git on the jackson3 fixture; the sandbox is a fake docker that prints one of the builds recorded in
 * src/test/resources/maven-output.
 */
class PatchVerifierTest {

    private static final String CONFIG = "src/main/java/demo/JacksonConfig.java";
    private static final Set<String> ALLOWED = Set.of(CONFIG, "pom.xml");

    /** Swaps the Boot 3 customizer for the Boot 4 one, against the fixture's JacksonConfig, with context lines. */
    private static final String FIX = """
            diff --git a/src/main/java/demo/JacksonConfig.java b/src/main/java/demo/JacksonConfig.java
            --- a/src/main/java/demo/JacksonConfig.java
            +++ b/src/main/java/demo/JacksonConfig.java
            @@ -2,9 +2,9 @@

             import com.fasterxml.jackson.annotation.JsonInclude;
             import com.fasterxml.jackson.databind.module.SimpleModule;
            -import org.springframework.boot.autoconfigure.jackson.Jackson2ObjectMapperBuilderCustomizer;
            +import org.springframework.boot.jackson.autoconfigure.JsonMapperBuilderCustomizer;
             import org.springframework.context.annotation.Bean;
             import org.springframework.context.annotation.Configuration;

            @@ -14,7 +14,7 @@
             class JacksonConfig {

                 @Bean
            -    Jackson2ObjectMapperBuilderCustomizer skipNullFields() {
            +    JsonMapperBuilderCustomizer skipNullFields() {
                     return builder -> builder.serializationInclusion(JsonInclude.Include.NON_NULL);
                 }

            """;

    @TempDir
    Path tempDir;

    private Path project;
    private Path recorded;
    private FakeDocker docker;
    private FixTarget target;
    private PatchVerifier verifier;
    private BuildOutcome before;
    private String originalConfig;

    @BeforeEach
    void setUp() throws IOException, URISyntaxException {
        project = TestRepos.fromFixture(Path.of("src/test/projects/jackson3"), tempDir.resolve("jackson3")).toRealPath();
        originalConfig = Files.readString(project.resolve(CONFIG));
        recorded = Path.of(getClass().getResource("/maven-output/jackson3-fixed.txt").toURI()).getParent();
        Path dockerDir = Files.createDirectories(tempDir.resolve("docker"));
        docker = FakeDocker.withRun(dockerDir,
                "cat \"$(cat \"$DIR/next-output\")\"; exit \"$(cat \"$DIR/next-exit\")\"");
        SandboxConfig config = SandboxConfig.defaults().withDocker(docker.executable());
        verifier = new PatchVerifier(new SandboxRunner(config), new MavenErrorParser());
        target = new FixTarget(GitRepository.open(project), "", List.of());
        before = outcome("jackson3-after-recipe.txt", 1);
    }

    private void nextBuild(String sample, int exitCode) throws IOException {
        Files.writeString(tempDir.resolve("docker/next-output"), recorded.resolve(sample).toString());
        Files.writeString(tempDir.resolve("docker/next-exit"), String.valueOf(exitCode));
    }

    private static BuildOutcome outcome(String sample, int exitCode) throws IOException {
        try (InputStream in = PatchVerifierTest.class.getResourceAsStream("/maven-output/" + sample)) {
            String output = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            return BuildOutcome.of(new SandboxResult(exitCode, output, "", false, Duration.ofSeconds(3)),
                    new MavenErrorParser());
        }
    }

    private Verification verify(String diff) {
        return verifier.verify(target, diff, new PatchVerifier.Scope(ALLOWED, new EditPolicy(false), jackson3()), before, "Stage 2: fix JACKSON_3 in JacksonConfig.java",
                Duration.ofMinutes(1));
    }

    private static FailureClasses.FailureClass jackson3() {
        return FailureClasses.bundled().get("JACKSON_3").orElseThrow();
    }

    private long builds() throws IOException {
        return docker.calls().stream().filter(call -> call.startsWith("run ")).count();
    }

    @Test
    void keepsAPatchThatMakesTheBuildGreen() throws IOException {
        String head = git(project, "rev-parse", "HEAD").strip();
        nextBuild("jackson3-fixed.txt", 0);

        Verification verification = verify(FIX);

        assertThat(verification.outcome()).isEqualTo(Outcome.KEPT);
        assertThat(verification.detail()).isEqualTo("build is green");
        assertThat(verification.commit()).hasValueSatisfying(commit ->
                assertThat(git(project, "rev-parse", "HEAD~1").strip()).isEqualTo(head));
        assertThat(git(project, "log", "-1", "--format=%an|%s").strip())
                .isEqualTo("Ferryman|Stage 2: fix JACKSON_3 in JacksonConfig.java");
        assertThat(Files.readString(project.resolve(CONFIG))).contains("JsonMapperBuilderCustomizer skipNullFields()");
        assertThat(git(project, "status", "--porcelain")).isEmpty();
    }

    @Test
    void createsAFileOnlyWhenItWasOfferedAsNew() throws IOException {
        String created = "src/main/java/demo/EnumsByName.java";
        String diff = """
                --- /dev/null
                +++ b/src/main/java/demo/EnumsByName.java
                @@ -0,0 +1,3 @@
                +package demo;
                +
                +class EnumsByName {}
                """;
        nextBuild("jackson3-fixed.txt", 0);

        Verification kept = verifier.verify(target, diff, new PatchVerifier.Scope(Set.of(created), new EditPolicy(false),
                jackson3(), null, Set.of(created)), before, "Stage 2: fix JACKSON_3", Duration.ofMinutes(1));

        assertThat(kept.outcome()).isEqualTo(Outcome.KEPT);
        assertThat(project.resolve(created)).hasContent("package demo;\n\nclass EnumsByName {}");
        assertThat(git(project, "show", "--stat", "--format=", "HEAD")).contains(created);

        Verification refused = verifier.verify(target, diff.replace("EnumsByName", "Other"),
                new PatchVerifier.Scope(Set.of("src/main/java/demo/Other.java"), new EditPolicy(false), jackson3(), null,
                        Set.of(created)), before, "msg", Duration.ofMinutes(1));
        assertThat(refused.outcome()).isEqualTo(Outcome.REJECTED_SCOPE);
        assertThat(project.resolve("src/main/java/demo/Other.java")).doesNotExist();
    }

    @Test
    void aChangeToAKotlinTestIsBlockedWithTheDiffToApplyByHand() throws IOException {
        String kotlinTest = "src/test/kotlin/demo/OrderTest.kt";
        Files.createDirectories(project.resolve(kotlinTest).getParent());
        Files.writeString(project.resolve(kotlinTest), "package demo\n\nimport org.junit.jupiter.api.Test\n");
        git(project, "add", "--all");
        git(project, "commit", "--quiet", "--message", "Add a Kotlin test");
        String diff = """
                --- a/src/test/kotlin/demo/OrderTest.kt
                +++ b/src/test/kotlin/demo/OrderTest.kt
                @@ -1,3 +1,3 @@
                 package demo
                 
                -import org.junit.jupiter.api.Test
                +import org.junit.jupiter.api.Disabled
                """;

        Verification verification = verifier.verify(target, diff,
                new PatchVerifier.Scope(Set.of(kotlinTest), new EditPolicy(false), jackson3()), before, "msg",
                Duration.ofMinutes(1));

        assertThat(verification.outcome()).isEqualTo(Outcome.BLOCKED);
        assertThat(verification.detail()).startsWith("Kotlin test file needs a change; Ferryman can't verify Kotlin "
                        + "tests yet. Option: apply this change by hand:\n--- a/src/test/kotlin/demo/OrderTest.kt")
                .contains("+import org.junit.jupiter.api.Disabled");
        assertThat(Files.readString(project.resolve(kotlinTest))).contains("import org.junit.jupiter.api.Test");
        assertThat(builds()).isZero();
    }

    @Test
    void testFailuresThatTheEarlierBuildNeverReachedAreNotNew() throws IOException {
        // Before: 2 compile errors, tests never ran. After: compiles, one test fails.
        nextBuild("jackson3-tests-fail.txt", 1);

        Verification verification = verify(FIX);

        assertThat(verification.outcome()).isEqualTo(Outcome.KEPT);
        assertThat(verification.detail()).isEqualTo("2 error(s) fixed, 1 revealed (the earlier build hadn't reached them), 1 left");
        assertThat(verification.after()).hasValueSatisfying(after ->
                assertThat(after.errors()).singleElement().extracting(e -> e.kind().name()).isEqualTo("TEST"));
        assertThat(verification.commit()).isPresent();
    }

    @Test
    void undoesAPatchThatSwapsInNewCompileErrors() throws IOException {
        nextBuild("jackson3-new-error.txt", 1);

        Verification verification = verify(FIX);

        assertThat(verification.outcome()).isEqualTo(Outcome.NEW_ERRORS);
        assertThat(verification.detail())
                .startsWith("new errors:\n")
                .contains("COMPILE src/main/java/demo/JacksonConfig.java:5 cannot find symbol (class Jackson3ObjectMapperBuilderCustomizer)");
        assertThat(verification.commit()).isEmpty();
        assertThat(Files.readString(project.resolve(CONFIG))).isEqualTo(originalConfig);
        assertThat(git(project, "status", "--porcelain")).isEmpty();
    }

    @Test
    void undoesAPatchThatChangesNothing() throws IOException {
        nextBuild("jackson3-after-recipe.txt", 1);

        Verification verification = verify(FIX);

        assertThat(verification.outcome()).isEqualTo(Outcome.NOT_IMPROVED);
        assertThat(verification.detail()).startsWith("no error went away; still:\nCOMPILE src/main/java/demo/JacksonConfig.java:5");
        assertThat(Files.readString(project.resolve(CONFIG))).isEqualTo(originalConfig);
    }

    @Test
    void refusesFilesOutsideTheAllowedOnesWithoutBuilding() throws IOException {
        String money = """
                --- a/src/main/java/demo/Money.java
                +++ b/src/main/java/demo/Money.java
                @@ -1,1 +1,1 @@
                -package demo;
                +package demo; // touched
                """;

        Verification verification = verify(money);

        assertThat(verification.outcome()).isEqualTo(Outcome.REJECTED_SCOPE);
        assertThat(verification.detail()).isEqualTo("patch edits files it was not offered: src/main/java/demo/Money.java");
        assertThat(builds()).isZero();
    }

    @Test
    void undoesAPatchThatDisablesATestWithoutBuilding() throws IOException {
        String testFile = "src/test/java/demo/OrderJsonServiceTest.java";
        String original = Files.readString(project.resolve(testFile));
        String disable = """
                --- a/src/test/java/demo/OrderJsonServiceTest.java
                +++ b/src/test/java/demo/OrderJsonServiceTest.java
                @@ -18,3 +18,4 @@

                     @Test
                +    @Disabled("Jackson 3")
                     void usesTheAppsJacksonSettings() {
                """;

        Verification verification = verifier.verify(target, disable,
                new PatchVerifier.Scope(Set.of(testFile), new EditPolicy(false), jackson3()), before, "x",
                Duration.ofMinutes(1));

        assertThat(verification.outcome()).isEqualTo(Outcome.REJECTED_TEST_GUARD);
        assertThat(verification.detail()).contains("disables a test with OrderJsonServiceTest#usesTheAppsJacksonSettings()");
        assertThat(builds()).isZero();
        assertThat(Files.readString(project.resolve(testFile))).isEqualTo(original);
        assertThat(git(project, "status", "--porcelain")).isEmpty();
    }

    @Test
    void aPatchTouchingAMaskedLineIsBlocked() throws IOException {
        String secret = """
                --- a/src/main/resources/application.properties
                +++ b/src/main/resources/application.properties
                @@ -1,1 +1,1 @@
                -spring.datasource.password=<MASKED_SECRET>
                +spring.datasource.password=<MASKED_SECRET>
                +spring.datasource.hikari.maximum-pool-size=5
                """;

        Verification verification = verifier.verify(target, secret,
                new PatchVerifier.Scope(Set.of("src/main/resources/application.properties"), new EditPolicy(false),
                        jackson3()), before, "x", Duration.ofMinutes(1));

        assertThat(verification.outcome()).isEqualTo(Outcome.BLOCKED);
        assertThat(verification.detail()).isEqualTo("line contains a secret: src/main/resources/application.properties");
        assertThat(builds()).isZero();
    }

    @Test
    void refusesMavenConfigEvenWithTheFlag() throws IOException {
        String skip = "--- a/.mvn/maven.config\n+++ b/.mvn/maven.config\n@@ -1 +1 @@\n--ntp\n+-DskipTests\n";

        Verification verification = verifier.verify(target, skip,
                new PatchVerifier.Scope(Set.of(".mvn/maven.config"), new EditPolicy(true), jackson3()), before, "x",
                Duration.ofMinutes(1));

        assertThat(verification.outcome()).isEqualTo(Outcome.REJECTED_SCOPE);
        assertThat(verification.detail()).contains(".mvn/ is never edited");
        assertThat(builds()).isZero();
    }

    @Test
    void refusesAPatchThatDoesNotApply() throws IOException {
        String stale = FIX.replace("-    Jackson2ObjectMapperBuilderCustomizer skipNullFields() {", "-    Something else() {");

        Verification verification = verify(stale);

        assertThat(verification.outcome()).isEqualTo(Outcome.APPLY_FAILED);
        assertThat(verification.detail()).contains("patch failed");
        assertThat(builds()).isZero();
        assertThat(Files.readString(project.resolve(CONFIG))).isEqualTo(originalConfig);
    }

    @Test
    void acceptsDiffHeadersWithoutGitPrefixesWrongLineCountsAndNoContext() throws IOException {
        nextBuild("jackson3-fixed.txt", 0);
        String loose = """
                --- src/main/java/demo/JacksonConfig.java
                +++ src/main/java/demo/JacksonConfig.java
                @@ -5,7 +5,7 @@
                -import org.springframework.boot.autoconfigure.jackson.Jackson2ObjectMapperBuilderCustomizer;
                +import org.springframework.boot.jackson.autoconfigure.JsonMapperBuilderCustomizer;
                """;

        assertThat(verify(loose).outcome()).isEqualTo(Outcome.KEPT);
        assertThat(Files.readString(project.resolve(CONFIG)))
                .contains("import org.springframework.boot.jackson.autoconfigure.JsonMapperBuilderCustomizer;");
    }

    @Test
    void aTimedOutRebuildIsNotAnImprovement() {
        BuildOutcome timedOut = new BuildOutcome(List.of(), false, true, Set.of(BuildOutcome.Phase.DEPENDENCIES));

        assertThat(PatchVerifier.judge(before, timedOut).outcome()).isEqualTo(Outcome.NOT_IMPROVED);
    }

    /**
     * jag-scss in the 2026-12-07 bench: raising the log4j pin got past the logging failure, and the next build failed
     * to load the Spring context. Only the Surefire report says why (two primary ObjectMapper beans), so the
     * rejection sent back to the model carries it; the two failing classes share one report's cause, given once.
     */
    @Test
    void aRejectedPatchCarriesTheRootCausesOfItsFailedTests(@TempDir Path rebuilt) throws IOException {
        Path reports = Files.createDirectories(rebuilt.resolve("target/surefire-reports"));
        for (String report : List.of("ca.bc.gov.open.scss.HealthControllerTests.txt",
                "ca.bc.gov.open.scss.CourtControllerTests.txt")) {
            Files.copy(Path.of("src/test/resources/surefire-reports/jag-scss").resolve(report), reports.resolve(report));
        }
        Set<BuildOutcome.Phase> all = Set.of(BuildOutcome.Phase.DEPENDENCIES, BuildOutcome.Phase.COMPILE,
                BuildOutcome.Phase.TEST);
        Set<String> classes = Set.of("ca.bc.gov.open.scss.HealthControllerTests",
                "ca.bc.gov.open.scss.CourtControllerTests");
        BuildOutcome logging = new BuildOutcome(List.of(test("ca.bc.gov.open.scss.CommonTests#initializationError",
                "java.lang.ExceptionInInitializerError")), false, false, all, Optional.empty(), Set.of(), classes);
        BuildOutcome context = new BuildOutcome(List.of(
                test("ca.bc.gov.open.scss.HealthControllerTests#getHealthTest", "Failed to load ApplicationContext"),
                test("ca.bc.gov.open.scss.CourtControllerTests#getCourtTest",
                        "ApplicationContext failure threshold (1) exceeded")),
                false, false, all, Optional.empty(), Set.of(), classes).withReports(TestReports.read(rebuilt));

        Verification verdict = PatchVerifier.judge(logging, context);

        assertThat(verdict.outcome()).isEqualTo(Outcome.NEW_ERRORS);
        assertThat(verdict.detail())
                .contains("TEST Failed to load ApplicationContext (ca.bc.gov.open.scss.HealthControllerTests#getHealthTest)\n")
                .contains("Root cause, from target/surefire-reports/ca.bc.gov.open.scss.HealthControllerTests.txt:\n"
                        + "Caused by: org.springframework.beans.factory.UnsatisfiedDependencyException")
                .contains("NoUniqueBeanDefinitionException: No qualifying bean of type "
                        + "'tools.jackson.databind.ObjectMapper' available: more than one 'primary' bean");
        assertThat(verdict.detail().split("Root cause, from", -1)).hasSize(2);
    }

    @Test
    void aRejectedPatchWithoutTestReportsListsOnlyItsErrors() {
        BuildError error = test("a.FooTest#bar", "expected: <1> but was: <2>");

        assertThat(PatchVerifier.describe(List.of(error), TestReports.none()))
                .isEqualTo("TEST expected: <1> but was: <2> (a.FooTest#bar)");
    }

    private static BuildError test(String symbol, String message) {
        return new BuildError(BuildError.Kind.TEST, null, null, null, symbol, message, message);
    }

    @Test
    void buildsTheProjectInTheSandbox() throws IOException {
        nextBuild("jackson3-after-recipe.txt", 1);

        BuildOutcome outcome = verifier.build(target, Duration.ofMinutes(1));

        assertThat(outcome.errors()).hasSize(2);
        assertThat(outcome.green()).isFalse();
        assertThat(docker.calls()).anySatisfy(call -> assertThat(call)
                .endsWith(" mvn -B -ntp -Dmaven.compiler.fork=true clean verify"));
    }
}
