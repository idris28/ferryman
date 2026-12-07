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
 * @param testClassesRun test classes Surefire or Failsafe ran, by class name; null when not known
 * @param reports  the {@code Caused by} lines of this build's test reports, read right after it
 */
public record BuildOutcome(
        List<BuildError> errors,
        boolean green,
        boolean timedOut,
        Set<Phase> reached,
        Optional<TestSummary> tests,
        Set<String> compiled,
        Set<String> testClassesRun,
        TestReports reports) {

    /** {@code [INFO] --- compiler:3.16.0:compile (default-compile) @ my-app ---} */
    /** {@code [INFO] Running a.b.FooTest} and {@code Tests run: 3, ... -- in a.b.FooTest}. */
    private static final Pattern TEST_CLASS = Pattern.compile(
            "^\\[(?:INFO|WARNING|ERROR)\\] (?:Running (\\S+)|Tests run: .* -- in (\\S+))\\s*$");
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
        testClassesRun = testClassesRun == null ? null : Set.copyOf(testClassesRun);
        reports = reports == null ? TestReports.none() : reports;
    }

    /** A build without its test reports. */
    public BuildOutcome(List<BuildError> errors, boolean green, boolean timedOut, Set<Phase> reached,
            Optional<TestSummary> tests, Set<String> compiled, Set<String> testClassesRun) {
        this(errors, green, timedOut, reached, tests, compiled, testClassesRun, null);
    }

    /** The same build with the test reports found in {@code project} after it. */
    public BuildOutcome withReports(TestReports found) {
        return new BuildOutcome(errors, green, timedOut, reached, tests, compiled, testClassesRun, found);
    }

    /** A build without the test classes it ran (not known). */
    public BuildOutcome(List<BuildError> errors, boolean green, boolean timedOut, Set<Phase> reached,
            Optional<TestSummary> tests, Set<String> compiled) {
        this(errors, green, timedOut, reached, tests, compiled, null);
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
                new SurefireSummaryParser().parse(output), compiled(output, build.succeeded()), testClassesRun(output));
    }

    /** The test classes Surefire and Failsafe ran in this output. */
    static Set<String> testClassesRun(String output) {
        Set<String> classes = new LinkedHashSet<>();
        for (String line : output.split("\\R")) {
            Matcher matcher = TEST_CLASS.matcher(line);
            if (matcher.matches()) {
                classes.add(matcher.group(1) != null ? matcher.group(1) : matcher.group(2));
            }
        }
        return classes;
    }

    /**
     * Modules whose compile or testCompile step succeeded: Maven only moves on to the module's next step when it
     * did. In a green build every compile step succeeded. javac and kotlinc are both compile steps: with Kotlin,
     * {@code compiler:compile} and {@code kotlin:compile} run one after the other (in either order), and the main
     * sources only compiled when the last of them finished.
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
            String step = compileStep(mojo.group(1), mojo.group(2), artifact);
            String done = pending.remove(artifact);
            if (done != null && !done.equals(step)) {
                compiled.add(done);
            }
            if (step != null) {
                pending.put(artifact, step);
            }
        }
        if (green) {
            compiled.addAll(pending.values());
        }
        return compiled;
    }

    /** Which phase an error belongs to. */
    /** {@code app} for a main compile step (javac or kotlinc), {@code app:test} for a test one, else null. */
    private static String compileStep(String plugin, String goal, String artifact) {
        boolean compiler = plugin.equals("compiler") || plugin.equals("kotlin");
        if (compiler && goal.equals("compile")) {
            return artifact;
        }
        if (compiler && (goal.equals("testCompile") || goal.equals("test-compile"))) {
            return artifact + ":test";
        }
        return null;
    }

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
