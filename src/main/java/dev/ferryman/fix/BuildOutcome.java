package dev.ferryman.fix;

import dev.ferryman.baseline.SurefireSummaryParser;
import dev.ferryman.baseline.TestSummary;
import dev.ferryman.errors.BuildError;
import dev.ferryman.errors.MavenErrorParser;
import dev.ferryman.sandbox.SandboxResult;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * One {@code mvn verify} in the sandbox, as the fix loop sees it: the errors, whether it was green, and how far
 * the build got.
 *
 * @param reached build phases that ran, so an error in a later phase isn't "new" when the earlier build
 *                never got that far
 * @param tests   Surefire/Failsafe test counts, or empty when no tests reported
 */
public record BuildOutcome(
        List<BuildError> errors, boolean green, boolean timedOut, Set<Phase> reached, Optional<TestSummary> tests) {

    /** The parts of a Maven build that errors come from, in the order they run. */
    public enum Phase {
        DEPENDENCIES,
        COMPILE,
        TEST,
        /** Plugin checks after the tests (coverage, packaging, ...). */
        LATER
    }

    public BuildOutcome {
        errors = List.copyOf(errors);
        reached = Set.copyOf(reached);
        Objects.requireNonNull(reached, "reached");
        Objects.requireNonNull(tests, "tests");
    }

    /** A build without test counts. */
    public BuildOutcome(List<BuildError> errors, boolean green, boolean timedOut, Set<Phase> reached) {
        this(errors, green, timedOut, reached, Optional.empty());
    }

    public static BuildOutcome of(SandboxResult build, MavenErrorParser parser) {
        String output = build.stdout();
        Set<Phase> reached = EnumSet.of(Phase.DEPENDENCIES);
        if (output.contains("--- compiler:") || output.contains("maven-compiler-plugin")) {
            reached.add(Phase.COMPILE);
        }
        if (output.contains(" T E S T S")) {
            reached.add(Phase.TEST);
        }
        if (build.succeeded()) {
            reached.addAll(EnumSet.allOf(Phase.class));
        }
        return new BuildOutcome(parser.parse(output), build.succeeded(), build.timedOut(), reached,
                new SurefireSummaryParser().parse(output));
    }

    /** Which phase an error belongs to. */
    public static Phase phaseOf(BuildError error) {
        return switch (error.kind()) {
            case DEPENDENCY -> Phase.DEPENDENCIES;
            case COMPILE -> Phase.COMPILE;
            case TEST -> Phase.TEST;
            case OTHER -> Phase.LATER;
        };
    }

    /**
     * Whether this build got as far as {@code phase}. {@code LATER} counts as reached once the tests ran,
     * since plugin checks after them only show up then.
     */
    public boolean reachedPhase(Phase phase) {
        return phase == Phase.LATER ? reached.contains(Phase.TEST) : reached.contains(phase);
    }
}
