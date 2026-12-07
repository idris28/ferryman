package dev.ferryman.fix;

import static org.assertj.core.api.Assertions.assertThat;

import dev.ferryman.errors.ErrorIdentity;
import dev.ferryman.errors.MavenErrorParser;
import dev.ferryman.runstore.Attempt.Outcome;
import dev.ferryman.sandbox.SandboxResult;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Optional;
import java.util.function.Function;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * The oebs-fullmakt case from the first UpgradeBench run: fixing JacksonConfig let javac reach HttpLoggingFilter,
 * whose two errors were there all along. Both builds were recorded in the sandbox, after the recipe and after the
 * model's patch (attempt 2), which was wrongly rejected as NEW_ERRORS.
 */
class RevealedErrorsTest {

    private static final Function<String, Optional<String>> ONE_MODULE =
            file -> Optional.of("oebs-fullmakt-godkjenning-api");

    @TempDir
    Path tempDir;

    private static BuildOutcome outcome(String sample, int exitCode) throws IOException {
        try (InputStream in = RevealedErrorsTest.class.getResourceAsStream("/maven-output/" + sample)) {
            String output = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            return BuildOutcome.of(new SandboxResult(exitCode, output, "", false, Duration.ZERO), new MavenErrorParser());
        }
    }

    @Test
    void errorsInFilesJavacHadNotReachedAreRevealedAndThePatchIsKept() throws IOException {
        BuildOutcome before = outcome("oebs-fullmakt-after-recipe.txt", 1);
        BuildOutcome after = outcome("oebs-fullmakt-attempt-2.txt", 1);
        String target = ErrorIdentity.of(before.errors().get(0));

        Verification verdict = PatchVerifier.judge(before, after, target, ONE_MODULE);

        assertThat(before.compiled()).isEmpty();
        assertThat(after.errors()).allSatisfy(e -> assertThat(e.file()).endsWith("HttpLoggingFilter.java"));
        assertThat(verdict.outcome()).isEqualTo(Outcome.KEPT);
        assertThat(verdict.detail()).isEqualTo("2 error(s) fixed, 2 revealed (the earlier build hadn't reached them), 2 left");
    }

    @Test
    void theSameErrorsAreNewWhenTheModuleHadCompiledBefore() throws IOException {
        BuildOutcome recorded = outcome("oebs-fullmakt-after-recipe.txt", 1);
        BuildOutcome before = new BuildOutcome(recorded.errors(), false, false, recorded.reached(), recorded.tests(),
                java.util.Set.of("oebs-fullmakt-godkjenning-api"));

        Verification verdict = PatchVerifier.judge(before, outcome("oebs-fullmakt-attempt-2.txt", 1), null, ONE_MODULE);

        assertThat(verdict.outcome()).isEqualTo(Outcome.NEW_ERRORS);
    }

    @Test
    void newErrorsInAFileThatAlreadyHadErrorsAreNew() throws IOException {
        BuildOutcome before = outcome("oebs-fullmakt-attempt-2.txt", 1);
        BuildOutcome after = outcome("oebs-fullmakt-after-recipe.txt", 1);

        // Unknown module: no error can be "revealed".
        assertThat(PatchVerifier.judge(before, after, null, file -> Optional.empty()).outcome())
                .isEqualTo(Outcome.NEW_ERRORS);
    }

    @Test
    void theTargetedErrorMustBeGone() throws IOException {
        BuildOutcome before = outcome("oebs-fullmakt-after-recipe.txt", 1);
        BuildOutcome partly = new BuildOutcome(before.errors().subList(0, 1), false, false, before.reached());
        String stillThere = ErrorIdentity.of(before.errors().get(0));
        String gone = ErrorIdentity.of(before.errors().get(1));

        assertThat(PatchVerifier.judge(before, partly, stillThere, ONE_MODULE).outcome())
                .isEqualTo(Outcome.NOT_IMPROVED);
        assertThat(PatchVerifier.judge(before, partly, gone, ONE_MODULE).outcome()).isEqualTo(Outcome.KEPT);
    }

    @Test
    void aForkedJavacWithMaxerrsReportsMoreThanOneHundredErrors() throws IOException {
        // petclinic-rest after the recipe, built with -Dmaven.compiler.fork=true and JDK_JAVAC_OPTIONS=-Xmaxerrs 10000:
        // javac reported 270 errors (without it, 100).
        BuildOutcome outcome = outcome("petclinic-rest-maxerrs.txt", 1);

        assertThat(outcome.errors()).hasSizeGreaterThan(100);
    }

    @Test
    void recordsWhichModulesCompiled() throws IOException {
        assertThat(outcome("multi-module.txt", 1).compiled()).contains("core", "core:test");
        assertThat(outcome("jackson3-fixed.txt", 0).compiled()).contains("jackson3", "jackson3:test");
        assertThat(BuildOutcome.compiled("""
                [INFO] --- compiler:3.16.0:compile (default-compile) @ api ---
                [INFO] --- resources:3.3.1:testResources (default-testResources) @ api ---
                [INFO] --- compiler:3.16.0:testCompile (default-testCompile) @ api ---
                [ERROR] COMPILATION ERROR :
                """, false)).containsExactly("api");
    }

    /**
     * The kotlin-app fixture (real builds): javac ran first with nothing to compile, then kotlinc failed on the
     * combined argument, so the module had not compiled. Splitting the argument lets kotlinc reach the Kotlin source,
     * and its errors there are revealed, not new.
     */
    @Test
    void kotlincErrorsAfterAFixedKotlinStepAreRevealed() throws IOException {
        BuildOutcome before = outcome("kotlin-app-after-recipe.txt", 1);
        BuildOutcome after = outcome("kotlin-app-args-split.txt", 1);

        Verification verdict = PatchVerifier.judge(before, after, ErrorIdentity.of(before.errors().get(0)),
                file -> Optional.of("kotlin-app"));

        assertThat(before.compiled()).isEmpty();
        assertThat(verdict.outcome()).isEqualTo(Outcome.KEPT);
        assertThat(verdict.detail()).isEqualTo("2 error(s) fixed, 4 revealed (the earlier build hadn't reached them), 4 left");
    }

    @Test
    void javacAndKotlincAreBothCompileSteps() {
        String javacThenKotlinc = """
                [INFO] --- compiler:3.16.0:compile (default-compile) @ app ---
                [INFO] --- kotlin:2.4.21:compile (compile) @ app ---
                [ERROR] Unknown -Xjsr305 mode
                """;
        String kotlincThenJavac = """
                [INFO] --- kotlin:2.4.21:compile (compile) @ app ---
                [INFO] --- compiler:3.16.0:compile (java-compile) @ app ---
                [ERROR] COMPILATION ERROR :
                """;
        String bothThenTests = """
                [INFO] --- kotlin:2.4.21:compile (compile) @ app ---
                [INFO] --- compiler:3.16.0:compile (java-compile) @ app ---
                [INFO] --- kotlin:2.4.21:test-compile (test-compile) @ app ---
                [INFO] --- compiler:3.16.0:testCompile (java-test-compile) @ app ---
                [INFO] --- surefire:3.5.4:test (default-test) @ app ---
                """;

        assertThat(BuildOutcome.compiled(javacThenKotlinc, false)).isEmpty();
        assertThat(BuildOutcome.compiled(kotlincThenJavac, false)).isEmpty();
        assertThat(BuildOutcome.compiled(bothThenTests, false)).containsExactly("app", "app:test");
    }

    /**
     * efm-kosmos (real builds, 2026-12-07 bench): with Netty pinned to 4.1 the unit tests fail and the build stops
     * before Failsafe. Removing the pin fixes them, and Failsafe runs RunCucumberIT for the first time; its failures
     * are revealed, not new, because the earlier build never ran that class.
     */
    @Test
    void failuresInTestClassesTheEarlierBuildNeverRanAreRevealed() throws IOException {
        BuildOutcome before = outcome("efm-kosmos-netty-pinned.txt", 1);
        BuildOutcome after = outcome("efm-kosmos-netty-unpinned.txt", 1);
        String target = before.errors().stream().filter(e -> e.kind() == dev.ferryman.errors.BuildError.Kind.TEST)
                .map(ErrorIdentity::of).findFirst().orElseThrow();

        Verification verdict = PatchVerifier.judge(before, after, target, file -> Optional.of("kosmos"));

        assertThat(before.testClassesRun()).contains("no.difi.move.kosmos.repo.WebClientJavaArchiveRepositoryTest")
                .doesNotContain("no.difi.move.kosmos.cucumber.RunCucumberIT");
        assertThat(after.testClassesRun()).contains("no.difi.move.kosmos.cucumber.RunCucumberIT");
        assertThat(verdict.outcome()).isEqualTo(Outcome.KEPT);
        assertThat(verdict.detail()).contains("12 revealed (the earlier build hadn't reached them)");
    }

    @Test
    void aTestClassThatRanBeforeStillCountsItsNewFailures() throws IOException {
        BuildOutcome after = outcome("efm-kosmos-netty-unpinned.txt", 1);
        BuildOutcome ranEverything = outcome("efm-kosmos-netty-pinned.txt", 1);
        BuildOutcome before = new BuildOutcome(ranEverything.errors(), false, false, ranEverything.reached(),
                ranEverything.tests(), ranEverything.compiled(),
                java.util.Set.of("no.difi.move.kosmos.cucumber.RunCucumberIT"));

        Verification verdict = PatchVerifier.judge(before, after, null, file -> Optional.of("kosmos"));

        assertThat(verdict.outcome()).isEqualTo(Outcome.NEW_ERRORS);
        assertThat(BuildOutcome.testClassesRun("[INFO] Running a.BTest\n[ERROR] Tests run: 1, Failures: 1, Errors: 0, "
                + "Skipped: 0, Time elapsed: 0.1 s <<< FAILURE! -- in a.CTest\n")).containsExactly("a.BTest", "a.CTest");
    }

    @Test
    void readsEachModulesArtifactIdFromItsPom() throws IOException {
        Path project = tempDir.resolve("p");
        Files.createDirectories(project.resolve("api"));
        Files.writeString(project.resolve("pom.xml"), """
                <project><parent><artifactId>spring-boot-starter-parent</artifactId></parent>
                  <!-- <artifactId>commented</artifactId> -->
                  <artifactId>root-app</artifactId></project>""");
        Files.writeString(project.resolve("api/pom.xml"), "<project><artifactId>api-module</artifactId></project>");

        Function<String, Optional<String>> modules = PatchVerifier.modules(project);

        assertThat(modules.apply("src/main/java/a/A.java")).contains("root-app");
        assertThat(modules.apply("api/src/test/java/a/ATest.java")).contains("api-module");
        assertThat(modules.apply("nowhere/src/main/java/A.java")).isEmpty();
        assertThat(modules.apply("pom.xml")).isEmpty();
    }
}
