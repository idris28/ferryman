package dev.ferryman.fix;

import dev.ferryman.baseline.SurefireSummaryParser;
import dev.ferryman.baseline.TestSummary;
import dev.ferryman.errors.BuildError;
import dev.ferryman.errors.MavenErrorParser;
import dev.ferryman.sandbox.SandboxResult;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * One {@code mvn verify} in the sandbox, as the fix loop sees it: the errors, whether it was green, and how far
 * the build got.
 *
 * @param reached build phases that ran, so an error in a later phase isn't "new" when the earlier build
 *                never got that far
 * @param tests   Surefire/Failsafe test counts, or empty when no tests reported
 * @param compiled modules whose compile step succeeded, by artifactId: {@code app} for main sources,
 *                 {@code app:test} for test sources
 */
public record BuildOutcome(
        List<BuildError> errors,
        boolean green,
        boolean timedOut,
        Set<Phase> reached,
        Optional<TestSummary> tests,
        Set<String> compiled) {

    /** {@code [INFO] --- compiler:3.16.0:compile (default-compile) @ my-app ---} */
    private static final Pattern MOJO = Pattern.compile("^\\[INFO\\] --- ([\\w.-]+):[^:\\s]+:([\\w-]+) \\([^)]*\\) @ (\\S+) ---");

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
        compiled = compiled == null ? Set.of() : Set.copyOf(compiled);
    }

    /** A build without test counts. */
    public BuildOutcome(List<BuildError> errors, boolean green, boolean timedOut, Set<Phase> reached) {
        this(errors, green, timedOut, reached, Optional.empty(), Set.of());
    }

    /** A build without module information. */
    public BuildOutcome(List<BuildError> errors, boolean green, boolean timedOut, Set<Phase> reached,
            Optional<TestSummary> tests) {
        this(errors, green, timedOut, reached, tests, Set.of());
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
                new SurefireSummaryParser().parse(output), compiled(output, build.succeeded()));
    }

    /**
     * Modules whose compile or testCompile step succeeded: Maven only moves on to the module's next step when it
     * did. In a green build every compile step succeeded.
     */
    static Set<String> compiled(String output, boolean green) {
        Set<String> compiled = new LinkedHashSet<>();
        Map<String, String> pending = new HashMap<>();
        for (String line : output.split("\\R")) {
            Matcher mojo = MOJO.matcher(line);
            if (!mojo.find()) {
                continue;
            }
            String artifact = mojo.group(3);
            String done = pending.remove(artifact);
            if (done != null) {
                compiled.add(done);
            }
            if (mojo.group(1).equals("compiler") && mojo.group(2).equals("compile")) {
                pending.put(artifact, artifact);
            } else if (mojo.group(1).equals("compiler") && mojo.group(2).equals("testCompile")) {
                pending.put(artifact, artifact + ":test");
            }
        }
        if (green) {
            compiled.addAll(pending.values());
        }
        return compiled;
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
