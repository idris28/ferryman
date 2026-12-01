package dev.ferryman.baseline;

/** Test counts from Surefire/Failsafe {@code Tests run:} summaries, added up over all modules. */
public record TestSummary(int testsRun, int failures, int errors, int skipped) {

    public static final TestSummary EMPTY = new TestSummary(0, 0, 0, 0);

    public TestSummary {
        if (testsRun < 0 || failures < 0 || errors < 0 || skipped < 0) {
            throw new IllegalArgumentException("counts must not be negative");
        }
    }

    public TestSummary plus(TestSummary other) {
        return new TestSummary(
                testsRun + other.testsRun,
                failures + other.failures,
                errors + other.errors,
                skipped + other.skipped);
    }

    /** Tests that ran and neither failed, errored nor were skipped. */
    public int passed() {
        return testsRun - failures - errors - skipped;
    }
}
