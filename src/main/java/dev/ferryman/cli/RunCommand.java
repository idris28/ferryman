package dev.ferryman.cli;

import dev.ferryman.baseline.BaselineResult;
import dev.ferryman.baseline.BaselineRunner;
import dev.ferryman.baseline.MavenBaselineRunner;
import dev.ferryman.fix.FixLoopResult;
import dev.ferryman.fix.FixOptions;
import dev.ferryman.fix.FixStage;
import dev.ferryman.git.DiffStats;
import dev.ferryman.git.GitException;
import dev.ferryman.git.GitRepository;
import dev.ferryman.git.TemporaryClone;
import dev.ferryman.llm.ModelException;
import dev.ferryman.process.HomeFolder;
import dev.ferryman.report.ReportGenerator;
import dev.ferryman.upgrade.UpgradePipeline;
import dev.ferryman.upgrade.UpgradeResult;
import java.math.BigDecimal;
import java.math.RoundingMode;
import dev.ferryman.rewrite.RecipeStage;
import dev.ferryman.rewrite.RecipeStagePlan;
import dev.ferryman.rewrite.RecipeStageResult;
import dev.ferryman.rewrite.StageRefusedException;
import dev.ferryman.sandbox.SandboxException;
import java.io.PrintWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.Callable;
import picocli.CommandLine.Command;
import picocli.CommandLine.Model.CommandSpec;
import picocli.CommandLine.Option;
import picocli.CommandLine.Parameters;
import picocli.CommandLine.ParameterException;
import picocli.CommandLine.Spec;

/**
 * {@code ferryman run <projectPath> [--baseline-only] [--timeout 15m] [--max-cost 3.00]}.
 */
@Command(
        name = "run",
        mixinStandardHelpOptions = true,
        description = {
            "Builds the last commit in the sandbox, in a temporary clone, to get a baseline; then upgrades it on a new branch",
            "(ferryman/boot4) in a local clone under ~/.ferryman/work, brought back into your repository (nothing is",
            "pushed): first the OpenRewrite recipe, then a fix loop that asks Claude for patches (billed, see --max-cost).",
            "The report (report.md, report.html, pr-body.md) goes to ~/.ferryman/runs/<run-id>/, not into the project."
        },
        exitCodeListHeading = "%nExit codes:%n",
        exitCodeList = {
            "0:Done: the upgraded build is green (or --baseline-only and the baseline is green)",
            "1:Baseline build is red",
            "2:Invalid arguments",
            "3:Sandbox (Docker) problem",
            "4:Refused: not a git repository, uncommitted changes, or branch ferryman/boot4 exists",
            "5:Stage 1 (OpenRewrite) failed",
            "6:Model problem: no Anthropic credentials or the API failed",
            "7:Fix loop ended with errors left (partial or blocked)"
        })
public final class RunCommand implements Callable<Integer> {

    public static final int EXIT_GREEN = 0;
    public static final int EXIT_RED = 1;
    public static final int EXIT_SANDBOX_ERROR = 3;
    public static final int EXIT_REFUSED = 4;
    public static final int EXIT_STAGE_FAILED = 5;
    public static final int EXIT_MODEL_ERROR = 6;
    public static final int EXIT_ERRORS_LEFT = 7;

    @Spec
    CommandSpec spec;

    @Parameters(index = "0", paramLabel = "<projectPath>", description = "Root folder of the Maven project to upgrade.")
    Path projectPath;

    @Option(names = "--baseline-only", description = "Only run the baseline build (in a temporary clone of the last commit); do not upgrade.")
    boolean baselineOnly;

    @Option(
            names = "--timeout",
            paramLabel = "<duration>",
            defaultValue = "15m",
            converter = DurationConverter.class,
            description = "Maximum time for one sandbox build, e.g. 90s, 15m, 1h (default: ${DEFAULT-VALUE}).")
    Duration timeout;

    @Option(
            names = "--max-cost",
            paramLabel = "<usd>",
            defaultValue = "3.00",
            description = "Maximum US$ to spend on model calls in the fix loop (default: ${DEFAULT-VALUE}).")
    BigDecimal maxCost;

    @Option(
            names = "--allow-build-edits",
            description = {
                "Let the fix loop make wider build changes: any pom.xml change (plugins, profiles, ...),",
                ".github/ and src/test/resources/. Without it, pom.xml changes are limited to adding a",
                "spring-boot-starter-*, removing spring-boot-jackson2 and dependency versions. Skipping or",
                "weakening tests, .mvn/ and .env files are refused either way."
            })
    boolean allowBuildEdits;

    public BigDecimal maxCost() {
        return maxCost;
    }

    public boolean allowBuildEdits() {
        return allowBuildEdits;
    }

    public Path projectPath() {
        return projectPath;
    }

    public boolean baselineOnly() {
        return baselineOnly;
    }

    public Duration timeout() {
        return timeout;
    }

    /** Lines of build output shown when the baseline is red. */
    static final int OUTPUT_TAIL_LINES = 40;

    private final UpgradePipeline pipeline;

    /** Where temporary baseline clones go; tests point it at their own folder. */
    Path cloneParent = Path.of(System.getProperty("java.io.tmpdir"));

    public RunCommand(BaselineRunner baselineRunner, RecipeStage recipeStage, FixStage fixStage,
            ReportGenerator reports) {
        this.pipeline = new UpgradePipeline(baselineRunner, recipeStage, fixStage, reports);
    }

    @Override
    public Integer call() {
        Path project = validatedProject();
        if (maxCost.signum() <= 0) {
            throw new ParameterException(spec.commandLine(), "--max-cost must be greater than zero");
        }
        // The home folder (and so the user name) is printed as ~, the same as in bench logs.
        PrintWriter out = HomeFolder.shortening(spec.commandLine().getOut());
        PrintWriter err = HomeFolder.shortening(spec.commandLine().getErr());
        out.printf("Project: %s%n", project);

        // Refuse before spending minutes on the baseline.
        RecipeStagePlan plan = null;
        if (!baselineOnly) {
            try {
                plan = pipeline.prepare(project);
            } catch (StageRefusedException e) {
                err.println("Refusing to run: " + e.getMessage());
                err.flush();
                return EXIT_REFUSED;
            }
        }

        out.printf("Running baseline build in the sandbox: %s (timeout %s)%n",
                String.join(" ", MavenBaselineRunner.COMMAND), format(timeout));
        out.flush();

        try {
            BaselineResult baseline = baselineInClone(project, out);
            out.println(describe(baseline));
            if (!baseline.green()) {
                out.printf("--- last %d lines of build output ---%n", OUTPUT_TAIL_LINES);
                out.println(tail(baseline.build().stdout(), OUTPUT_TAIL_LINES));
                out.println("Ferryman needs a green baseline before it can upgrade the project.");
                out.flush();
                return EXIT_RED;
            }
            if (baselineOnly) {
                out.flush();
                return EXIT_GREEN;
            }

            out.printf("Stage 1: OpenRewrite recipe (new branch %s, your checkout is not touched)%n", plan.branch());
            out.flush();
            UpgradeResult result = pipeline.upgrade(plan, baseline,
                    new FixOptions(timeout, maxCost, allowBuildEdits), new ConsoleEvents(out));
            if (!result.stage().succeeded()) {
                return EXIT_STAGE_FAILED;
            }
            out.flush();
            return result.green() ? EXIT_GREEN : EXIT_ERRORS_LEFT;
        } catch (ModelException e) {
            err.println("Model error: " + e.getMessage());
            err.flush();
            return EXIT_MODEL_ERROR;
        } catch (SandboxException e) {
            err.println("Sandbox error: " + e.getMessage());
            err.flush();
            return EXIT_SANDBOX_ERROR;
        } catch (GitException e) {
            err.println("Git error: " + e.getMessage());
            err.flush();
            return EXIT_STAGE_FAILED;
        }
    }

    /**
     * The baseline build runs in a temporary clone of the last commit, never in the user's folder: Maven
     * writes {@code target/} into the folder it builds.
     */
    private BaselineResult baselineInClone(Path project, PrintWriter out) {
        List<String> uncommitted = GitRepository.open(project).uncommittedChanges();
        if (!uncommitted.isEmpty()) {
            out.printf("  Note: %d uncommitted change(s) are not part of this build; it builds the last commit.%n",
                    uncommitted.size());
        }
        try (TemporaryClone clone = TemporaryClone.of(project, cloneParent)) {
            out.println("  In a temporary clone of the last commit; your folder is not touched.");
            out.flush();
            BaselineResult baseline = pipeline.baseline(clone.project(), timeout);
            clone.close();
            clone.leftOver().ifPresent(folder -> out.println("  Could not delete the temporary clone: " + folder));
            return baseline;
        }
    }

    /** The console output of {@code ferryman run}. */
    private record ConsoleEvents(PrintWriter out) implements UpgradePipeline.Events {

        @Override
        public void stage1Done(RecipeStageResult stage) {
            stage.log().forEach(line -> out.println("  " + line));
            if (!stage.succeeded()) {
                out.printf("--- last %d lines of %s output ---%n", OUTPUT_TAIL_LINES, stage.failedStep());
                out.println(tail(stage.failedOutput(), OUTPUT_TAIL_LINES));
                out.flush();
                return;
            }
            printDiff(out, stage.diff());
        }

        @Override
        public void fixLoopStarting(FixOptions options) {
            out.printf("Stage 2: fix loop (budget US$%s, model calls are billed)%n", options.maxCost().toPlainString());
            out.flush();
        }

        @Override
        public void fixLoopProgress(String line) {
            out.println("  " + line);
            out.flush();
        }

        @Override
        public void fixLoopDone(FixLoopResult result) {
            printFixResult(out, result);
        }

        @Override
        public void reportStarting() {
            out.println("Report: writing it (one model call for the summary, billed, within --max-cost)");
            out.flush();
        }

        @Override
        public void reportDone(ReportGenerator.Report report) {
            if (report.summary().unavailable() != null) {
                out.println("  Written without the summary: " + report.summary().unavailable());
            }
            out.println("  Report: " + report.markdown());
            out.println("  Report (HTML): " + report.html());
            out.println("  Pull-request description: " + report.prBody());
        }

        @Override
        public void problem(String message) {
            out.println("  " + message);
        }
    }

    static void printFixResult(PrintWriter out, FixLoopResult result) {
        out.printf("Result: %s - %s; %d patch(es) kept, %d blocked; %d model call(s), US$%s%n",
                result.outcome(), result.stopReason(), result.kept().size(), result.blocked().size(),
                result.modelCalls(), result.costUsd().setScale(2, RoundingMode.HALF_UP).toPlainString());
        result.kept().forEach(line -> out.println("  Kept: " + line));
        result.blocked().forEach(line -> out.println("  Blocked: " + line));
        result.reported().forEach(line -> out.println("  Environment (not patched): " + line));
        if (!result.remaining().isEmpty()) {
            out.printf("  Still failing: %d error(s)%n", result.remaining().size());
        }
        out.println("  Every attempt: " + result.runDir().resolve("attempts.jsonl"));
    }

    private static void printDiff(PrintWriter out, DiffStats diff) {
        if (diff.isEmpty()) {
            return;
        }
        out.println("  Diff: " + diff.summary());
        for (DiffStats.FileChange file : diff.files()) {
            out.println(file.binary()
                    ? "    " + file.path() + " (binary)"
                    : "    " + file.path() + " +" + file.added() + " -" + file.deleted());
        }
    }

    static String describe(BaselineResult baseline) {
        StringBuilder line = new StringBuilder("Baseline: ").append(baseline.status());
        baseline.tests().ifPresentOrElse(
                t -> line.append(String.format(" - %d tests run, %d failures, %d errors, %d skipped",
                        t.testsRun(), t.failures(), t.errors(), t.skipped())),
                () -> line.append(" - no test results (the build stopped before tests ran)"));
        line.append(" in ").append(format(baseline.build().duration()));
        if (baseline.build().timedOut()) {
            line.append(" - timed out, build was stopped");
        } else if (!baseline.green()) {
            line.append(" - mvn exit code ").append(baseline.build().exitCode());
        }
        return line.toString();
    }

    static String format(Duration duration) {
        long seconds = duration.toSeconds();
        if (seconds < 60) {
            return seconds + "s";
        }
        long minutes = seconds / 60;
        if (minutes < 60) {
            return seconds % 60 == 0 ? minutes + "m" : minutes + "m " + seconds % 60 + "s";
        }
        long hours = minutes / 60;
        return minutes % 60 == 0 ? hours + "h" : hours + "h " + minutes % 60 + "m";
    }

    static String tail(String text, int lines) {
        List<String> all = text.lines().toList();
        return String.join("\n", all.subList(Math.max(0, all.size() - lines), all.size()));
    }

    /** Resolves the project path and checks that it is a Maven project root. */
    Path validatedProject() {
        Path project = projectPath.toAbsolutePath().normalize();
        if (!Files.isDirectory(project)) {
            throw new ParameterException(spec.commandLine(), "Project folder does not exist: " + project);
        }
        if (!Files.isRegularFile(project.resolve("pom.xml"))) {
            throw new ParameterException(spec.commandLine(), "No pom.xml found in " + project);
        }
        return project;
    }
}
