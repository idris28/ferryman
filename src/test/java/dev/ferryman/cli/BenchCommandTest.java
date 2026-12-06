package dev.ferryman.cli;

import static org.assertj.core.api.Assertions.assertThat;

import dev.ferryman.bench.BenchApp;
import dev.ferryman.bench.BenchResult;
import dev.ferryman.bench.BenchResult.Mode;
import dev.ferryman.bench.BenchRunner;
import dev.ferryman.bench.BenchSummary;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import picocli.CommandLine;

class BenchCommandTest {

    private static final String SHA = "0123456789abcdef0123456789abcdef01234567";
    private static final Clock DEC_2 = Clock.fixed(Instant.parse("2026-12-02T10:00:00Z"), ZoneOffset.UTC);

    @TempDir
    Path tempDir;

    private Path apps;
    private final StringWriter out = new StringWriter();
    private final StringWriter err = new StringWriter();
    private final List<String> runs = new ArrayList<>();
    private BenchRunner.Options options;
    private Path results;

    @BeforeEach
    void writeApps() throws IOException {
        StringBuilder yaml = new StringBuilder("apps:\n");
        for (String id : List.of("alpha", "beta", "gamma")) {
            yaml.append("  - id: ").append(id).append("\n    repo: https://github.com/example/").append(id)
                    .append("\n    commit: ").append(SHA).append("\n    size: small\n    heldout: ")
                    .append(id.equals("gamma")).append("\n");
        }
        apps = Files.writeString(tempDir.resolve("apps.yaml"), yaml.toString());
    }

    private int execute(String... args) {
        BenchCommand.Runner runner = (list, given, folder, progress) -> {
            runs.addAll(list.stream().map(BenchApp::id).toList());
            options = given;
            results = folder;
            progress.accept("[alpha] baseline");
            BenchSummary summary = BenchSummary.of(folder.getFileName().toString(), List.of());
            summary.write(folder);
            return summary;
        };
        CommandLine cli = new CommandLine(new BenchCommand(runner, DEC_2));
        cli.setOut(new PrintWriter(out));
        cli.setErr(new PrintWriter(err));
        List<String> all = new ArrayList<>(List.of("--apps", apps.toString(), "--results", tempDir.resolve("r").toString()));
        all.addAll(List.of(args));
        return cli.execute(all.toArray(String[]::new));
    }

    @Test
    void runsEveryAppInBothModesByDefault() {
        assertThat(execute()).isZero();

        assertThat(runs).containsExactly("alpha", "beta", "gamma");
        assertThat(options.modes()).containsExactlyInAnyOrder(Mode.RECIPE_ONLY, Mode.FULL);
        assertThat(options.parallel()).isEqualTo(2);
        assertThat(options.maxCost()).isEqualByComparingTo("3.00");
        assertThat(options.timeout()).isEqualTo(Duration.ofMinutes(15));
        assertThat(results).isEqualTo(tempDir.resolve("r/2026-12-02"));
        assertThat(out.toString())
                .contains("UpgradeBench: 3 app(s) (alpha, beta, gamma), mode both, 2 at a time")
                .contains("Full mode calls the model (billed): at most US$3.00 per app, US$9.00 in all")
                .contains("[alpha] baseline")
                .contains("Summary: " + tempDir.resolve("r/2026-12-02/summary.json"));
    }

    @Test
    void baselineModeRunsOnlyTheBaselines() {
        assertThat(execute("--mode", "baseline")).isZero();

        assertThat(options.modes()).isEmpty();
        assertThat(out.toString()).contains("mode baseline").doesNotContain("calls the model")
                .contains("Baselines only: no upgrade ran.").doesNotContain("RESULTS.md");
    }

    @Test
    void aLockedHeldoutSetIsNeverUpgradedByAccident() throws IOException {
        Files.writeString(apps, "locked_sets: [v0.2]\n" + Files.readString(apps).replace(
                "heldout: true\n", "heldout: true\n    set: v0.2\n"));

        assertThat(execute("--mode", "full")).isEqualTo(CommandLine.ExitCode.USAGE);
        assertThat(err.toString()).contains("Heldout set v0.2 is locked: only the baseline of gamma may run");
        assertThat(runs).isEmpty();

        assertThat(execute("--mode", "baseline")).isZero();
        assertThat(runs).containsExactly("alpha", "beta", "gamma");
        runs.clear();
        assertThat(execute("--mode", "full", "--skip-heldout")).isZero();
        assertThat(runs).containsExactly("alpha", "beta");
        runs.clear();
        assertThat(execute("--mode", "full", "--unlock-heldout", "v0.2")).isZero();
        assertThat(runs).containsExactly("alpha", "beta", "gamma");
    }

    @Test
    void parsesEveryOption() {
        assertThat(execute("--only", "beta,gamma", "--mode", "recipe-only", "--skip-heldout", "--parallel", "4",
                "--max-cost", "1.50", "--timeout", "20m")).isZero();

        assertThat(runs).containsExactly("beta");
        assertThat(options.modes()).containsExactly(Mode.RECIPE_ONLY);
        assertThat(options.parallel()).isEqualTo(4);
        assertThat(options.maxCost()).isEqualByComparingTo("1.50");
        assertThat(options.timeout()).isEqualTo(Duration.ofMinutes(20));
        assertThat(out.toString()).doesNotContain("calls the model");
    }

    @Test
    void repeatedOnlyOptionsAddUp() {
        execute("--only", "alpha", "--only", "gamma", "--mode", "full");

        assertThat(runs).containsExactly("alpha", "gamma");
        assertThat(out.toString()).contains("at most US$3.00 per app, US$6.00 in all");
    }

    @Test
    void rejectsBadOptionsAndUnknownApps() {
        assertThat(execute("--mode", "fast")).isEqualTo(CommandLine.ExitCode.USAGE);
        assertThat(err.toString()).contains("must be recipe-only, full, both or baseline");
        assertThat(execute("--parallel", "0")).isEqualTo(CommandLine.ExitCode.USAGE);
        assertThat(execute("--max-cost", "0")).isEqualTo(CommandLine.ExitCode.USAGE);
        assertThat(execute("--only", "delta")).isEqualTo(CommandLine.ExitCode.USAGE);
        assertThat(err.toString()).contains("No app 'delta' in the app list");
        assertThat(runs).isEmpty();
    }

    @Test
    void aBrokenAppListIsAUsageError() throws IOException {
        Files.writeString(apps, "apps:\n  - id: x\n");

        assertThat(execute()).isEqualTo(CommandLine.ExitCode.USAGE);
        assertThat(err.toString()).contains("apps.yaml, app 1 (x)");
    }

    @Test
    void nothingToRunIsFine() {
        assertThat(execute("--only", "gamma", "--skip-heldout")).isZero();
        assertThat(out.toString()).contains("No apps to run.");
        assertThat(runs).isEmpty();
    }

    @Test
    void printsTotalsPerMode() {
        BenchCommand.Runner runner = (list, given, folder, progress) -> BenchSummary.of("d", List.of(
                BenchResult.failed(list.get(0), Mode.FULL, BenchResult.Outcome.BASELINE_RED, 3, "red", Duration.ZERO)));
        CommandLine cli = new CommandLine(new BenchCommand(runner, DEC_2));
        cli.setOut(new PrintWriter(out));

        cli.execute("--apps", apps.toString(), "--results", tempDir.resolve("r").toString(), "--only", "alpha");

        assertThat(out.toString()).contains("full: 1 app(s), {GREEN=0, RED=0, PARTIAL=0, BLOCKED=0, BASELINE_RED=1, "
                + "ENV_FAILURE=0}; green n/a, compiles n/a; US$0.00, 0 model call(s)");
    }

    @Test
    void addsToAnEarlierResultsFolderWithInto() throws IOException {
        Path earlier = Files.createDirectories(tempDir.resolve("r/2026-12-01"));
        BenchSummary.of("2026-12-01", List.of()).write(earlier);

        assertThat(execute("--into", earlier.toString(), "--mode", "full")).isZero();
        assertThat(results).isEqualTo(earlier);

        assertThat(execute("--into", tempDir.resolve("r/nothing-here").toString())).isEqualTo(CommandLine.ExitCode.USAGE);
        assertThat(err.toString()).contains("--into: no summary.json in");
    }

    @Test
    void printsTheHomeFolderAsTilde() {
        String home = System.getProperty("user.home");
        System.setProperty("user.home", tempDir.toString());
        try {
            assertThat(execute("--only", "alpha")).isZero();

            assertThat(out.toString()).contains("Results: ~/r/2026-12-02").contains("Summary: ~/r/2026-12-02/summary.json")
                    .doesNotContain(tempDir.toString());
        } finally {
            System.setProperty("user.home", home);
        }
    }

    @Test
    void comparesWithAnEarlierResultsFolder() throws IOException {
        Path earlier = tempDir.resolve("earlier");
        dev.ferryman.bench.BenchSummary.of("2026-12-01", List.of()).write(earlier);

        assertThat(execute("--only", "alpha", "--compare", earlier.toString())).isZero();
        assertThat(tempDir.resolve("r/2026-12-02/RESULTS.md")).content().contains("## 2026-12-01 → ");

        runs.clear();
        assertThat(execute("--only", "alpha", "--compare", tempDir.resolve("nothing").toString()))
                .isEqualTo(CommandLine.ExitCode.USAGE);
        assertThat(err.toString()).contains("--compare: no summary.json in");
        assertThat(runs).isEmpty();
    }

    @Test
    void putsTheNotesFilesBulletsIntoResultsMd() throws IOException {
        Path notes = Files.writeString(tempDir.resolve("v0.2.md"), "# Notes\n\n- Written before the run.\n");

        assertThat(execute("--only", "alpha", "--notes", notes.toString())).isZero();
        assertThat(tempDir.resolve("r/2026-12-02/RESULTS.md")).content()
                .contains("## Notes\n\n- Written before the run.\n");

        runs.clear();
        assertThat(execute("--only", "alpha", "--notes", tempDir.resolve("missing.md").toString()))
                .isEqualTo(CommandLine.ExitCode.USAGE);
        assertThat(err.toString()).contains("--notes: can't read");
        assertThat(runs).isEmpty();
    }

    @Test
    void writesResultsMdAfterARunAndRewritesItWithResultsOnly() throws IOException {
        assertThat(execute("--only", "alpha")).isZero();
        Path written = tempDir.resolve("r/2026-12-02/RESULTS.md");
        assertThat(out.toString()).contains("Results: " + written);
        assertThat(written).content().startsWith("# UpgradeBench results, 2026-12-02");

        Files.delete(written);
        runs.clear();
        assertThat(execute("--results-only", tempDir.resolve("r/2026-12-02").toString())).isZero();
        assertThat(written).exists();
        assertThat(runs).isEmpty();

        assertThat(execute("--results-only", tempDir.toString())).isEqualTo(CommandLine.ExitCode.USAGE);
        assertThat(err.toString()).contains("--results-only: no summary.json in");
    }

    @Test
    void resultsOnlyRewritesOldBlockedRecipeOnlyResultsAsRed() throws IOException {
        Path folder = Files.createDirectories(tempDir.resolve("r/2026-12-03"));
        BenchApp alpha = new BenchApp("alpha", "https://github.com/example/alpha", SHA, "", BenchApp.Size.SMALL,
                List.of(), null, false, "");
        BenchResult red = BenchResult.failed(alpha, Mode.RECIPE_ONLY, BenchResult.Outcome.BASELINE_RED, 1, "x",
                Duration.ZERO);
        BenchSummary.of("2026-12-03", List.of(red)).write(folder);
        red.write(folder.resolve("alpha/recipe-only"));
        String json = Files.readString(folder.resolve("summary.json")).replace("BASELINE_RED", "BLOCKED");
        Files.writeString(folder.resolve("summary.json"), json);
        Files.writeString(folder.resolve("alpha/recipe-only/run.json"),
                Files.readString(folder.resolve("alpha/recipe-only/run.json")).replace("BASELINE_RED", "BLOCKED"));

        assertThat(execute("--results-only", folder.toString())).isZero();

        assertThat(Files.readString(folder.resolve("summary.json"))).doesNotContain("\"BLOCKED\" : 1")
                .contains("\"outcome\" : \"RED\"").contains("\"RED\" : 1");
        assertThat(BenchResult.read(folder.resolve("alpha/recipe-only")).outcome()).isEqualTo(BenchResult.Outcome.RED);
        assertThat(Files.readString(folder.resolve("alpha/recipe-only/run.json"))).doesNotContain("BLOCKED");
    }

    @Test
    void neverOverwritesAnEarlierResultsFolder() throws IOException {
        Files.createDirectories(tempDir.resolve("2026-12-02"));
        Files.createDirectories(tempDir.resolve("2026-12-02-2"));

        assertThat(BenchCommand.resultsFolder(tempDir, LocalDate.of(2026, 12, 2)))
                .isEqualTo(tempDir.resolve("2026-12-02-3"));
        assertThat(BenchCommand.resultsFolder(tempDir, LocalDate.of(2026, 12, 3))).isEqualTo(tempDir.resolve("2026-12-03"));
    }

    @Test
    void theRealCommandLineHasBench() {
        assertThat(dev.ferryman.Ferryman.newCommandLine().getSubcommands()).containsKeys("run", "bench");
    }
}
