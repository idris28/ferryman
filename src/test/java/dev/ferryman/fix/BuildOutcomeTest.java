package dev.ferryman.fix;

import static org.assertj.core.api.Assertions.assertThat;

import dev.ferryman.baseline.TestSummary;
import dev.ferryman.errors.BuildError;
import dev.ferryman.errors.MavenErrorParser;
import dev.ferryman.fix.BuildOutcome.Phase;
import dev.ferryman.sandbox.SandboxResult;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import org.junit.jupiter.api.Test;

/** Reads the recorded jackson3 builds. */
class BuildOutcomeTest {

    private static BuildOutcome outcome(String sample, int exitCode) throws IOException {
        try (InputStream in = BuildOutcomeTest.class.getResourceAsStream("/maven-output/" + sample)) {
            String output = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            return BuildOutcome.of(new SandboxResult(exitCode, output, "", false, Duration.ZERO), new MavenErrorParser());
        }
    }

    @Test
    void aCompileFailureNeverReachedTheTests() throws IOException {
        BuildOutcome outcome = outcome("jackson3-after-recipe.txt", 1);

        assertThat(outcome.green()).isFalse();
        assertThat(outcome.errors()).hasSize(2);
        assertThat(outcome.reached()).containsExactlyInAnyOrder(Phase.DEPENDENCIES, Phase.COMPILE);
        assertThat(outcome.reachedPhase(Phase.TEST)).isFalse();
        assertThat(outcome.reachedPhase(Phase.LATER)).isFalse();
        assertThat(outcome.tests()).isEmpty();
    }

    @Test
    void aTestFailureReachedTheTests() throws IOException {
        BuildOutcome outcome = outcome("jackson3-tests-fail.txt", 1);

        assertThat(outcome.reached()).containsExactlyInAnyOrder(Phase.DEPENDENCIES, Phase.COMPILE, Phase.TEST);
        assertThat(outcome.reachedPhase(Phase.LATER)).isTrue();
    }

    @Test
    void aGreenBuildReachedEverything() throws IOException {
        BuildOutcome outcome = outcome("jackson3-fixed.txt", 0);

        assertThat(outcome.green()).isTrue();
        assertThat(outcome.errors()).isEmpty();
        assertThat(outcome.reached()).containsExactlyInAnyOrder(Phase.values());
        assertThat(outcome.tests()).contains(new TestSummary(2, 0, 0, 0));
    }

    @Test
    void aPomProblemStopsBeforeCompiling() throws IOException {
        assertThat(outcome("dependency-unmanaged-version.txt", 1).reached()).containsExactly(Phase.DEPENDENCIES);
    }

    @Test
    void mapsErrorKindsToPhases() {
        assertThat(BuildOutcome.phaseOf(error(BuildError.Kind.DEPENDENCY))).isEqualTo(Phase.DEPENDENCIES);
        assertThat(BuildOutcome.phaseOf(error(BuildError.Kind.COMPILE))).isEqualTo(Phase.COMPILE);
        assertThat(BuildOutcome.phaseOf(error(BuildError.Kind.TEST))).isEqualTo(Phase.TEST);
        assertThat(BuildOutcome.phaseOf(error(BuildError.Kind.OTHER))).isEqualTo(Phase.LATER);
    }

    private static BuildError error(BuildError.Kind kind) {
        return new BuildError(kind, null, null, null, null, "x", "x");
    }
}
