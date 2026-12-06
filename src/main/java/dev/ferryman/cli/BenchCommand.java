package dev.ferryman.cli;

import dev.ferryman.bench.AppList;
import dev.ferryman.bench.BenchApp;
import dev.ferryman.bench.BenchResult;
import dev.ferryman.bench.BenchResult.Mode;
import dev.ferryman.bench.BenchRunner;
import dev.ferryman.bench.BenchSummary;
import dev.ferryman.bench.ResultsMarkdown;
import dev.ferryman.process.HomeFolder;
import java.io.PrintWriter;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.function.Consumer;
import picocli.CommandLine.Command;
import picocli.CommandLine.Model.CommandSpec;
import picocli.CommandLine.Option;
import picocli.CommandLine.ParameterException;
import picocli.CommandLine.Spec;

/**
 * {@code ferryman bench [--only <id>] [--mode recipe-only|full|both|baseline] [--skip-heldout] [--unlock-heldout <set>]
 * [--parallel 2]}.
 */
@Command(
        name = "bench",
        mixinStandardHelpOptions = true,
        description = {
            "UpgradeBench: upgrades every app in bench/apps.yaml, each at its pinned commit, in two modes:",
            "recipe-only (OpenRewrite recipe and project formatter, no AI) and full (plus the fix loop, billed,",
            "see --max-cost). Clones go to ~/.ferryman/bench-work; nothing is pushed. Results go to",
            "bench/results/<date>/<app>/<mode>/ and bench/results/<date>/summary.json."
        },
        exitCodeListHeading = "%nExit codes:%n",
        exitCodeList = {"0:The benchmark ran (whatever the apps' outcomes)", "2:Invalid arguments or app list"})
public final class BenchCommand implements Callable<Integer> {

    /** What runs the benchmark; {@link BenchRunner#run} in the real command. */
    @FunctionalInterface
    public interface Runner {
        BenchSummary run(List<BenchApp> apps, BenchRunner.Options options, Path results, Consumer<String> progress);
    }

    /** {@code --mode} values. */
    public enum ModeChoice {
        RECIPE_ONLY("recipe-only"),
        FULL("full"),
        BOTH("both"),
        /** Only the baseline build: no upgrade, so it may run on a locked heldout set. */
        BASELINE("baseline");

        private final String text;

        ModeChoice(String text) {
            this.text = text;
        }

        @Override
        public String toString() {
            return text;
        }

        Set<Mode> modes() {
            return switch (this) {
                case RECIPE_ONLY -> EnumSet.of(Mode.RECIPE_ONLY);
                case FULL -> EnumSet.of(Mode.FULL);
                case BOTH -> EnumSet.allOf(Mode.class);
                case BASELINE -> EnumSet.noneOf(Mode.class);
            };
        }

        static ModeChoice parse(String value) {
            for (ModeChoice choice : values()) {
                if (choice.text.equals(value)) {
                    return choice;
                }
            }
            throw new IllegalArgumentException("must be recipe-only, full, both or baseline");
        }
    }

    @Spec
    CommandSpec spec;

    @Option(names = "--apps", paramLabel = "<file>", defaultValue = "bench/apps.yaml",
            description = "The app list (default: ${DEFAULT-VALUE}).")
    Path appsFile;

    @Option(names = "--only", paramLabel = "<id>", split = ",",
            description = "Run only these apps (repeat or comma-separate).")
    List<String> only = new ArrayList<>();

    @Option(names = "--mode", paramLabel = "<mode>", defaultValue = "both", converter = ModeConverter.class,
            description = "recipe-only, full, both or baseline (only the baseline build; default: ${DEFAULT-VALUE}).")
    ModeChoice mode;

    @Option(names = "--skip-heldout", description = "Leave out heldout apps (use while tuning prompts or guidance).")
    boolean skipHeldout;

    @Option(names = "--unlock-heldout", paramLabel = "<set>", split = ",",
            description = {"Upgrade the heldout apps of these locked sets (see locked_sets in the app list) in this",
                "run. Only once, when the version they were chosen for is finished."})
    Set<String> unlockHeldout = new java.util.HashSet<>();

    @Option(names = "--parallel", paramLabel = "<n>", defaultValue = "2",
            description = "Apps at a time (default: ${DEFAULT-VALUE}).")
    int parallel;

    @Option(names = "--max-cost", paramLabel = "<usd>", defaultValue = "3.00",
            description = "Maximum US$ of model calls per app in full mode (default: ${DEFAULT-VALUE}).")
    BigDecimal maxCost;

    @Option(names = "--timeout", paramLabel = "<duration>", defaultValue = "15m", converter = DurationConverter.class,
            description = "Maximum time for one sandbox build (default: ${DEFAULT-VALUE}).")
    Duration timeout;

    @Option(names = "--results", paramLabel = "<folder>", defaultValue = "bench/results",
            description = "Where the dated results folder goes (default: ${DEFAULT-VALUE}).")
    Path resultsRoot;

    @Option(names = "--into", paramLabel = "<folder>",
            description = {"Add to an earlier run's results folder instead of a new dated one: its other results are",
                "kept, the apps and modes run now are replaced (e.g. full mode after a recipe-only run)."})
    Path into;

    @Option(names = "--results-only", paramLabel = "<folder>",
            description = {"Don't run anything: rewrite summary.json (totals recomputed), each app's run.json and",
                "RESULTS.md in this results folder, e.g. after a change to how results are counted."})
    Path resultsOnly;

    @Option(names = "--compare", paramLabel = "<folder>",
            description = {"An earlier results folder (e.g. bench/results/2026-12-03): RESULTS.md compares the tuning",
                "apps that ran in recipe + Ferryman mode in both."})
    Path compareFolder;

    @Option(names = "--notes", paramLabel = "<file>",
            description = "A notes file (e.g. bench/notes/v0.2.md) whose bullet items open RESULTS.md's Notes section.")
    Path notesFile;

    /** For the Docker test, which uses fixture repositories. */
    @Option(names = "--allow-local-repos", hidden = true)
    boolean allowLocalRepos;

    private final Runner runner;
    private final Clock clock;

    public BenchCommand(Runner runner, Clock clock) {
        this.runner = Objects.requireNonNull(runner, "runner");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    static final class ModeConverter implements picocli.CommandLine.ITypeConverter<ModeChoice> {
        @Override
        public ModeChoice convert(String value) {
            return ModeChoice.parse(value);
        }
    }

    @Override
    public Integer call() {
        if (parallel < 1) {
            throw new ParameterException(spec.commandLine(), "--parallel must be at least 1");
        }
        if (maxCost.signum() <= 0) {
            throw new ParameterException(spec.commandLine(), "--max-cost must be greater than zero");
        }
        AppList appList;
        List<BenchApp> apps;
        try {
            appList = AppList.read(appsFile, allowLocalRepos);
            apps = appList.select(only, skipHeldout);
            if (resultsOnly == null) {
                appList.checkUnlocked(apps, !mode.modes().isEmpty(), unlockHeldout);
            }
        } catch (IllegalArgumentException e) {
            throw new ParameterException(spec.commandLine(), e.getMessage());
        }
        // The home folder (and so the user name) is printed as ~, as in run output and bench logs.
        PrintWriter out = HomeFolder.shortening(spec.commandLine().getOut());
        notes();
        earlier();
        if (resultsOnly != null) {
            if (!Files.isRegularFile(resultsOnly.resolve(BenchSummary.FILE))) {
                throw new ParameterException(spec.commandLine(), "--results-only: no " + BenchSummary.FILE + " in "
                        + resultsOnly);
            }
            BenchSummary summary = rewrite(resultsOnly);
            out.println("Summary: " + resultsOnly.resolve(BenchSummary.FILE));
            out.println("Results: " + writeResults(summary, appList, resultsOnly, notes(), earlier()));
            out.flush();
            return 0;
        }
        if (apps.isEmpty()) {
            out.println("No apps to run.");
            out.flush();
            return 0;
        }
        Set<Mode> modes = mode.modes();
        Path results = into != null ? into : resultsFolder(resultsRoot, LocalDate.now(clock));
        if (into != null && !Files.isRegularFile(into.resolve(BenchSummary.FILE))) {
            throw new ParameterException(spec.commandLine(), "--into: no " + BenchSummary.FILE + " in " + into);
        }
        out.printf("UpgradeBench: %d app(s) (%s), mode %s, %d at a time%n", apps.size(),
                String.join(", ", apps.stream().map(BenchApp::id).toList()), mode, parallel);
        if (modes.contains(Mode.FULL)) {
            out.printf("Full mode calls the model (billed): at most US$%s per app, US$%s in all%n",
                    maxCost.toPlainString(), maxCost.multiply(BigDecimal.valueOf(apps.size())).toPlainString());
        }
        out.println("Results: " + results);
        out.flush();

        BenchSummary summary = runner.run(apps, new BenchRunner.Options(modes, maxCost, timeout, parallel), results,
                line -> {
                    out.println(line);
                    out.flush();
                });

        if (modes.isEmpty()) {
            out.println("Baselines only: no upgrade ran. Build logs: " + results.resolve("<app>/logs/baseline.log"));
            out.flush();
            return 0;
        }
        summary.totals().forEach((modeName, groups) -> {
            BenchSummary.Totals all = groups.get("all");
            out.printf("%s: %d app(s), %s; green %s, compiles %s; US$%s, %d model call(s)%n", modeName, all.apps(),
                    all.outcomes(), percent(all.greenRate()), percent(all.compileRate()),
                    all.costUsd().setScale(2, RoundingMode.HALF_UP).toPlainString(), all.modelCalls());
        });
        out.println("Summary: " + results.resolve(BenchSummary.FILE));
        out.println("Results: " + writeResults(summary, appList, results, notes(), earlier()));
        out.flush();
        return 0;
    }

    /** Reads the folder's results with today's rules and writes them back, totals and per-app files included. */
    static BenchSummary rewrite(Path folder) {
        BenchSummary read = BenchSummary.read(folder);
        BenchSummary fresh = BenchSummary.of(read.date(), read.results());
        fresh.write(folder);
        for (BenchResult result : fresh.results()) {
            Path modeFolder = folder.resolve(result.app()).resolve(result.mode().folder());
            if (Files.isRegularFile(modeFolder.resolve(BenchResult.FILE))) {
                result.write(modeFolder);
            }
        }
        return fresh;
    }

    /** The --notes file's text, or "" without one. Read before anything runs, so a wrong path fails early. */
    private String notes() {
        if (notesFile == null) {
            return "";
        }
        try {
            return Files.readString(notesFile);
        } catch (java.io.IOException e) {
            throw new ParameterException(spec.commandLine(), "--notes: can't read " + notesFile);
        }
    }

    /** The --compare folder's summary, if given. Read before anything runs, so a wrong path fails early. */
    private Optional<BenchSummary> earlier() {
        if (compareFolder == null) {
            return Optional.empty();
        }
        if (!Files.isRegularFile(compareFolder.resolve(BenchSummary.FILE))) {
            throw new ParameterException(spec.commandLine(), "--compare: no " + BenchSummary.FILE + " in " + compareFolder);
        }
        return Optional.of(BenchSummary.read(compareFolder));
    }

    private static Path writeResults(BenchSummary summary, AppList apps, Path folder, String notes,
            Optional<BenchSummary> earlier) {
        try {
            Files.createDirectories(folder);
            return Files.writeString(folder.resolve(ResultsMarkdown.FILE),
                    ResultsMarkdown.render(summary, apps.apps(), notes, earlier));
        } catch (java.io.IOException e) {
            throw new java.io.UncheckedIOException("Could not write " + folder.resolve(ResultsMarkdown.FILE), e);
        }
    }

    /** {@code <root>/<date>}, or {@code <date>-2}, {@code -3}, ... when that already exists. */
    static Path resultsFolder(Path root, LocalDate date) {
        Path folder = root.resolve(date.toString());
        for (int n = 2; Files.exists(folder); n++) {
            folder = root.resolve(date + "-" + n);
        }
        return folder;
    }

    private static String percent(Double rate) {
        return rate == null ? "n/a" : Math.round(rate * 100) + "%";
    }

    public List<String> only() {
        return only;
    }

    public ModeChoice mode() {
        return mode;
    }

    public boolean skipHeldout() {
        return skipHeldout;
    }

    public int parallel() {
        return parallel;
    }

    public BigDecimal maxCost() {
        return maxCost;
    }
}
