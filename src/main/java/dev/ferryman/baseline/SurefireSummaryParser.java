package dev.ferryman.baseline;

import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Reads the {@code Tests run: N, Failures: F, Errors: E, Skipped: S} summaries that Surefire and Failsafe
 * print after {@code Results:}, once per module, and adds them up.
 *
 * <p>Per-class lines ({@code ..., Time elapsed: 0.1 s -- in com.example.FooTest}) are ignored so tests are
 * not counted twice.
 */
public final class SurefireSummaryParser {

    private static final Pattern ANSI = Pattern.compile("\u001B\\[[;\\d]*m");

    private static final Pattern SUMMARY = Pattern.compile(
            "^(?:\\[(?:INFO|WARNING|ERROR)\\]\\s+)?"
                    + "Tests run: (\\d+), Failures: (\\d+), Errors: (\\d+), Skipped: (\\d+)"
                    + "(?:, Flakes: \\d+)?\\s*$");

    /** Returns the total over all summaries, or empty when the build never got to report on tests. */
    public Optional<TestSummary> parse(String mavenOutput) {
        TestSummary total = null;
        for (String line : mavenOutput.split("\\R")) {
            Matcher matcher = SUMMARY.matcher(ANSI.matcher(line).replaceAll(""));
            if (matcher.matches()) {
                TestSummary summary = new TestSummary(
                        Integer.parseInt(matcher.group(1)),
                        Integer.parseInt(matcher.group(2)),
                        Integer.parseInt(matcher.group(3)),
                        Integer.parseInt(matcher.group(4)));
                total = total == null ? summary : total.plus(summary);
            }
        }
        return Optional.ofNullable(total);
    }
}
