package dev.ferryman.baseline;

import dev.ferryman.sandbox.SandboxResult;
import dev.ferryman.sandbox.SandboxRunner;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Objects;

/**
 * Runs {@code mvn -B -ntp verify} in the sandbox.
 *
 * <p>{@code -ntp} instead of {@code -q}: quiet mode would hide the Surefire summary we count tests from.
 */
public final class MavenBaselineRunner implements BaselineRunner {

    public static final List<String> COMMAND = List.of("mvn", "-B", "-ntp", "verify");

    private final SandboxRunner sandbox;
    private final SurefireSummaryParser parser;

    public MavenBaselineRunner(SandboxRunner sandbox) {
        this(sandbox, new SurefireSummaryParser());
    }

    MavenBaselineRunner(SandboxRunner sandbox, SurefireSummaryParser parser) {
        this.sandbox = Objects.requireNonNull(sandbox, "sandbox");
        this.parser = Objects.requireNonNull(parser, "parser");
    }

    @Override
    public BaselineResult run(Path project, Duration timeout) {
        SandboxResult build = sandbox.run(project, COMMAND, timeout);
        return BaselineResult.from(build, parser);
    }
}
