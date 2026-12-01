package dev.ferryman.baseline;

import dev.ferryman.sandbox.SandboxResult;
import java.util.Objects;
import java.util.Optional;

/**
 * Result of building the untouched project.
 *
 * @param status green when {@code mvn verify} exited 0 within the timeout
 * @param tests  test counts, or empty when Maven never reported any (e.g. compilation failed)
 * @param build  the raw sandbox run, for reporting
 */
public record BaselineResult(Status status, Optional<TestSummary> tests, SandboxResult build) {

    public enum Status {
        GREEN,
        RED
    }

    public BaselineResult {
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(tests, "tests");
        Objects.requireNonNull(build, "build");
    }

    public static BaselineResult from(SandboxResult build, SurefireSummaryParser parser) {
        Status status = build.succeeded() ? Status.GREEN : Status.RED;
        return new BaselineResult(status, parser.parse(build.stdout()), build);
    }

    public boolean green() {
        return status == Status.GREEN;
    }

    public int testsRun() {
        return tests.map(TestSummary::testsRun).orElse(0);
    }
}
