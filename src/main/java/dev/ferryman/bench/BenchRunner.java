package dev.ferryman.bench;

import dev.ferryman.baseline.BaselineResult;
import dev.ferryman.bench.BenchResult.Mode;
import dev.ferryman.bench.BenchResult.Outcome;
import dev.ferryman.fix.FixLoopResult;
import dev.ferryman.fix.FixOptions;
import dev.ferryman.git.GitRepository;
import dev.ferryman.process.HomeFolder;
import dev.ferryman.report.ReportGenerator;
import dev.ferryman.report.RunFacts;
import dev.ferryman.rewrite.RecipeStagePlan;
import dev.ferryman.rewrite.RecipeStageResult;
import dev.ferryman.runstore.Attempt;
import dev.ferryman.runstore.RunStore;
import dev.ferryman.upgrade.UpgradePipeline;
import dev.ferryman.upgrade.UpgradeResult;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.function.Consumer;

/**
 * Runs the benchmark: for each app, a clone at the pinned commit, one baseline, then each mode in its own fresh
 * clone, exactly like {@code ferryman run} (a clone under {@code ~/.ferryman/work}, branch {@code ferryman/boot4}, nothing pushed). Apps run in
 * parallel, modes of one app one after the other.
 *
 * <p>Results go to {@code <results>/<app>/<mode>/}: {@code run.json} ({@link BenchResult}), the report files,
 * {@code attempts.jsonl}, {@code run-facts.json} and {@code logs/}; the baseline log is in
 * {@code <results>/<app>/logs/}. {@code <results>/summary.json} is rewritten as each mode finishes, so a stopped
 * run still has one. An app's folder appears when its baseline is done; its entries follow as its modes finish.
 */
public final class BenchRunner {

    /**
     * Builds the pipeline for one app and mode (its sandbox leaves out the app's {@code exclude_tests}); the fix loop
     * writes its run store under {@code runStoreRoot}.
     */
    @FunctionalInterface
    public interface Pipelines {
        UpgradePipeline create(BenchApp app, Path runStoreRoot);
    }

    /**
     * @param modes    the modes to run after the baseline; empty for the baseline only
     * @param maxCost  per app, for the full mode
     * @param parallel apps at a time
     */
    public record Options(Set<Mode> modes, BigDecimal maxCost, Duration timeout, int parallel) {

        public Options {
            // No modes: only the baselines run (e.g. to check a new heldout set without upgrading it).
            modes = Set.copyOf(modes);
            Objects.requireNonNull(maxCost, "maxCost");
            Objects.requireNonNull(timeout, "timeout");
            if (parallel < 1) {
                throw new IllegalArgumentException("parallel must be at least 1");
            }
        }
    }

    private static final List<String> REPORT_FILES = List.of(
            ReportGenerator.MARKDOWN, ReportGenerator.HTML, ReportGenerator.PR_BODY, "attempts.jsonl");

    private final Pipelines pipelines;
    private final GitClones clones;
    private final Path workRoot;

    /**
     * @param workRoot where the clones go ({@code <workRoot>/<results folder>-<random>/<app>/...}, new for every run);
     *                 never the results folder
     */
    public BenchRunner(Pipelines pipelines, GitClones clones, Path workRoot) {
        this.pipelines = Objects.requireNonNull(pipelines, "pipelines");
        this.clones = Objects.requireNonNull(clones, "clones");
        this.workRoot = Objects.requireNonNull(workRoot, "workRoot");
    }

    /** {@code ~/.ferryman/bench-work} */
    public static Path defaultWorkRoot() {
        return Path.of(System.getProperty("user.home"), ".ferryman", "bench-work");
    }

    public BenchSummary run(List<BenchApp> apps, Options options, Path results, Consumer<String> progress) {
        Consumer<String> out = line -> {
            synchronized (progress) {
                progress.accept(line);
            }
        };
        String date = results.getFileName().toString();
        // Adding to an earlier run's folder: keep its results, except the app/mode pairs run again now.
        List<BenchResult> all = Collections.synchronizedList(new ArrayList<>(earlier(results, apps, options)));
        Path work;
        try {
            Files.createDirectories(workRoot);
            work = Files.createTempDirectory(workRoot, date + "-");
        } catch (IOException e) {
            throw new UncheckedIOException("Could not create a work folder in " + workRoot, e);
        }
        ExecutorService pool = Executors.newFixedThreadPool(options.parallel());
        try {
            List<Future<?>> running = new ArrayList<>();
            for (BenchApp app : apps) {
                // summary.json is rewritten as each mode finishes, so it always matches the result folders.
                Consumer<BenchResult> done = result -> {
                    synchronized (all) {
                        all.add(result);
                        BenchSummary.of(date, all).write(results);
                    }
                };
                running.add(pool.submit(() -> runApp(app, options, results, work, out, done)));
            }
            for (Future<?> future : running) {
                future.get();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Benchmark interrupted", e);
        } catch (ExecutionException e) {
            throw new IllegalStateException("Benchmark failed: " + e.getCause().getMessage(), e.getCause());
        } finally {
            pool.shutdownNow();
        }
        BenchSummary summary = BenchSummary.of(date, all);
        summary.write(results);
        return summary;
    }

    private void runApp(BenchApp app, Options options, Path results, Path runWork, Consumer<String> out,
            Consumer<BenchResult> done) {
        Path work = runWork.resolve(app.id());
        Path appResults = results.resolve(app.id());
        List<Mode> modes = List.of(Mode.values()).stream().filter(options.modes()::contains).toList();
        out.accept("[" + app.id() + "] baseline" + (app.excludeTests().isEmpty() ? ""
                : " (leaving out " + String.join(", ", app.excludeTests()) + ")"));

        long start = System.nanoTime();
        BaselineResult baseline;
        try {
            Path project = clones.checkout(app, work.resolve("baseline"));
            baseline = pipelines.create(app, work.resolve("baseline-runs")).baseline(project, options.timeout());
            writeLog(appResults.resolve("logs/baseline.log"), baseline.build().stdout());
        } catch (RuntimeException e) {
            String detail = "clone or baseline failed: " + message(e);
            out.accept("[" + app.id() + "] ENV_FAILURE: " + detail);
            modes.forEach(mode -> done.accept(write(appResults, BenchResult.failed(app, mode, Outcome.ENV_FAILURE,
                    null, detail, since(start)))));
            return;
        }
        Integer testsBefore = baseline.tests().map(BenchResult::executed).orElse(null);
        if (!baseline.green()) {
            Outcome outcome = baseline.build().timedOut() ? Outcome.ENV_FAILURE : Outcome.BASELINE_RED;
            String detail = baseline.build().timedOut() ? "the baseline build timed out"
                    : "baseline red: mvn exit code " + baseline.build().exitCode()
                            + baseline.tests().map(t -> ", " + t.failures() + " failure(s), " + t.errors() + " error(s)")
                                    .orElse(", no test results");
            out.accept("[" + app.id() + "] " + outcome + ": " + detail);
            modes.forEach(mode -> done.accept(write(appResults,
                    BenchResult.failed(app, mode, outcome, testsBefore, detail, since(start)))));
            return;
        }
        out.accept("[" + app.id() + "] baseline green, " + testsBefore + " test(s) executed");

        for (Mode mode : modes) {
            done.accept(write(appResults, runMode(app, mode, baseline, options, work, appResults, out)));
        }
    }

    /** Results already in {@code results}/summary.json that this run doesn't redo. */
    static List<BenchResult> earlier(Path results, List<BenchApp> apps, Options options) {
        if (!Files.exists(results.resolve(BenchSummary.FILE))) {
            return List.of();
        }
        Set<String> rerun = new java.util.HashSet<>();
        apps.forEach(app -> options.modes().forEach(mode -> rerun.add(app.id() + "/" + mode)));
        return BenchSummary.read(results).results().stream()
                .filter(result -> !rerun.contains(result.app() + "/" + result.mode()))
                .toList();
    }

    private BenchResult runMode(BenchApp app, Mode mode, BaselineResult baseline, Options options, Path work,
            Path appResults, Consumer<String> out) {
        String label = "[" + app.id() + "/" + mode.folder() + "] ";
        Path modeResults = appResults.resolve(mode.folder());
        List<String> stage1Log = new ArrayList<>();
        List<String> progressLog = new ArrayList<>();
        Integer testsBefore = baseline.tests().map(BenchResult::executed).orElse(null);
        long start = System.nanoTime();
        Path runStores = work.resolve(mode.folder() + "-runs");
        // A rerun replaces everything of the earlier run in this folder, even if it fails partway.
        deleteFolder(modeResults);
        out.accept(label + "starting");
        try {
            Path project = clones.checkout(app, work.resolve(mode.folder()));
            UpgradePipeline pipeline = pipelines.create(app, runStores);
            RecipeStagePlan plan = pipeline.prepare(project);
            FixOptions fixOptions = mode == Mode.FULL
                    ? new FixOptions(options.timeout(), options.maxCost(), false)
                    : FixOptions.recipeOnly(options.timeout());
            UpgradeResult upgrade = pipeline.upgrade(plan, baseline, fixOptions, new UpgradePipeline.Events() {
                @Override
                public void stage1Done(RecipeStageResult stage) {
                    stage1Log.addAll(stage.log());
                    if (!stage.succeeded()) {
                        stage1Log.add("--- " + stage.failedStep() + " output ---");
                        stage1Log.add(stage.failedOutput());
                    }
                }

                @Override
                public void fixLoopProgress(String line) {
                    progressLog.add(line);
                    out.accept(label + line);
                }

                @Override
                public void problem(String message) {
                    progressLog.add(message);
                    out.accept(label + message);
                }
            });
            List<Attempt> attempts = upgrade.fix().map(fix -> RunStore.open(fix.runDir()).attempts()).orElse(List.of());
            UpstreamComparison upstream = upstream(app, upgrade, progressLog);
            BenchResult result = BenchResult.of(app, mode, upgrade, attempts, since(start), upstream);
            upgrade.fix().map(FixLoopResult::runDir).ifPresent(runDir -> copyRunFiles(runDir, modeResults));
            out.accept(label + result.outcome() + " (" + result.detail() + ")");
            return result;
        } catch (RuntimeException e) {
            String detail = message(e);
            progressLog.add("ENV_FAILURE: " + detail);
            out.accept(label + "ENV_FAILURE: " + detail);
            // Model calls made before the failure were paid for: count them and keep their attempts.
            Optional<Path> runDir = runDir(runStores);
            runDir.ifPresent(dir -> copyRunFiles(dir, modeResults));
            List<Attempt> attempts = runDir.map(dir -> RunStore.open(dir).attempts()).orElse(List.of());
            return BenchResult.failed(app, mode, Outcome.ENV_FAILURE, testsBefore, detail, since(start))
                    .withCalls(attempts);
        } finally {
            writeLog(modeResults.resolve("logs/stage1.log"), String.join("\n", stage1Log));
            writeLog(modeResults.resolve("logs/progress.log"), String.join("\n", progressLog));
        }
    }

    /** Ferryman's branch next to the maintainers' upgrade, when the app has one and stage 1 ran. */
    private static UpstreamComparison upstream(BenchApp app, UpgradeResult upgrade, List<String> log) {
        if (app.upstream().isEmpty() || !upgrade.stage().succeeded()) {
            return null;
        }
        try {
            GitRepository clone = GitRepository.open(upgrade.stage().workFolder());
            return UpstreamComparison.of(clone, app.commit(), clone.head(), app.upstream().get());
        } catch (RuntimeException e) {
            log.add("Could not compare with upstream: " + message(e));
            return null;
        }
    }

    /** The fix loop's run folder for a mode, if it got that far. */
    private static Optional<Path> runDir(Path runStores) {
        if (!Files.isDirectory(runStores)) {
            return Optional.empty();
        }
        try (var dirs = Files.list(runStores)) {
            return dirs.filter(Files::isDirectory).findFirst();
        } catch (IOException e) {
            return Optional.empty();
        }
    }

    private static void deleteFolder(Path folder) {
        if (!Files.exists(folder)) {
            return;
        }
        try (var paths = Files.walk(folder)) {
            for (Path path : paths.sorted(java.util.Comparator.reverseOrder()).toList()) {
                Files.delete(path);
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Could not clear " + folder, e);
        }
    }

    private static void copyRunFiles(Path runDir, Path modeResults) {
        try {
            Files.createDirectories(modeResults);
            for (String file : REPORT_FILES) {
                if (Files.exists(runDir.resolve(file))) {
                    Files.copy(runDir.resolve(file), modeResults.resolve(file), StandardCopyOption.REPLACE_EXISTING);
                }
            }
            if (Files.exists(runDir.resolve(RunFacts.FILE))) {
                Files.copy(runDir.resolve(RunFacts.FILE), modeResults.resolve("run-facts.json"),
                        StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Could not copy the run files to " + modeResults, e);
        }
    }

    private static BenchResult write(Path appResults, BenchResult result) {
        result.write(appResults.resolve(result.mode().folder()));
        return result;
    }

    /** Results are meant to be published: the home folder (and so the user name) becomes {@code ~}. */
    static String withoutHome(String text) {
        return HomeFolder.shorten(text);
    }

    private static void writeLog(Path file, String raw) {
        String text = withoutHome(raw);
        try {
            Files.createDirectories(file.getParent());
            Files.writeString(file, text.endsWith("\n") || text.isEmpty() ? text : text + "\n");
        } catch (IOException e) {
            throw new UncheckedIOException("Could not write " + file, e);
        }
    }

    private static Duration since(long startNanos) {
        return Duration.ofNanos(System.nanoTime() - startNanos);
    }

    private static String message(RuntimeException e) {
        return e.getClass().getSimpleName() + ": " + (e.getMessage() == null ? "" : withoutHome(e.getMessage().strip()));
    }
}
