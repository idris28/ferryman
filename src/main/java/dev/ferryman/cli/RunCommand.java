package dev.ferryman.cli;

import dev.ferryman.baseline.BaselineResult;
import dev.ferryman.baseline.BaselineRunner;
import dev.ferryman.baseline.MavenBaselineRunner;
import dev.ferryman.fix.FixLoopResult;
import dev.ferryman.fix.FixOptions;
import dev.ferryman.fix.FixStage;
import dev.ferryman.fix.FixTarget;
import dev.ferryman.git.DiffStats;
import dev.ferryman.git.GitException;
import dev.ferryman.git.GitRepository;
import dev.ferryman.llm.ModelException;
import dev.ferryman.report.ReportGenerator;
import dev.ferryman.report.RunFacts;
import java.math.BigDecimal;
import java.math.RoundingMode;
import dev.ferryman.rewrite.RecipeStage;
import dev.ferryman.rewrite.RecipeStagePlan;
import dev.ferryman.rewrite.RecipeStageResult;
import dev.ferryman.rewrite.StageRefusedException;
import dev.ferryman.sandbox.SandboxException;
import java.io.PrintWriter;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.Callable;
import java.util.function.Supplier;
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
            "Builds the project in the sandbox to get a baseline, then upgrades it on a new branch",
            "(ferryman/boot4) in a separate worktree folder next to the repository: first the",
            "OpenRewrite recipe, then a fix loop that asks Claude for patches (billed, see --max-cost).",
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

    @Option(names = "--baseline-only", description = "Only run the baseline build; do not upgrade.")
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

    private final BaselineRunner baselineRunner;
    private final RecipeStage recipeStage;
    private final FixStage fixStage;
    private final ReportGenerator reports;

    public RunCommand(BaselineRunner baselineRunner, RecipeStage recipeStage, FixStage fixStage,
            ReportGenerator reports) {
        this.baselineRunner = Objects.requireNonNull(baselineRunner, "baselineRunner");
        this.recipeStage = Objects.requireNonNull(recipeStage, "recipeStage");
        this.fixStage = Objects.requireNonNull(fixStage, "fixStage");
        this.reports = Objects.requireNonNull(reports, "reports");
    }

    @Override
    public Integer call() {
        Path project = validatedProject();
        if (maxCost.signum() <= 0) {
            throw new ParameterException(spec.commandLine(), "--max-cost must be greater than zero");
        }
        PrintWriter out = spec.commandLine().getOut();
        PrintWriter err = spec.commandLine().getErr();
        out.printf("Project: %s%n", project);

        // Refuse before spending minutes on the baseline.
        RecipeStagePlan plan = null;
        if (!baselineOnly) {
            try {
                plan = recipeStage.prepare(project);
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
            BaselineResult baseline = baselineRunner.run(project, timeout);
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
            RecipeStageResult stage = recipeStage.run(plan, timeout);
            stage.log().forEach(line -> out.println("  " + line));
            if (!stage.succeeded()) {
                out.printf("--- last %d lines of %s output ---%n", OUTPUT_TAIL_LINES, stage.failedStep());
                out.println(tail(stage.failedOutput(), OUTPUT_TAIL_LINES));
                out.flush();
                return EXIT_STAGE_FAILED;
            }
            printDiff(out, stage.diff());

            out.printf("Stage 2: fix loop (budget US$%s, model calls are billed)%n", maxCost.toPlainString());
            out.flush();
            FixTarget target = new FixTarget(
                    GitRepository.open(stage.worktree()),
                    plan.projectPath().toString(),
                    List.of(plan.repository().commonGitDir()));
            FixLoopResult result = fixStage.run(target, new FixOptions(timeout, maxCost, allowBuildEdits), line -> {
                out.println("  " + line);
                out.flush();
            });
            printFixResult(out, result);
            RecipeStagePlan stagePlan = plan;
            saveFacts(out, () -> RunFacts.of(stagePlan, baseline, stage, result), result.runDir());
            writeReport(out, result.runDir(), maxCost.subtract(result.costUsd()));
            out.flush();
            return result.outcome() == FixLoopResult.Outcome.GREEN ? EXIT_GREEN : EXIT_ERRORS_LEFT;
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

    private static void saveFacts(PrintWriter out, Supplier<RunFacts> facts, Path runDir) {
        // A report problem must not turn a finished upgrade into a failed run.
        try {
            facts.get().write(runDir);
        } catch (UncheckedIOException e) {
            out.println("  Could not save the run facts: " + e.getMessage());
        }
    }

    /** The report goes into the run folder, never into the project. A report problem doesn't fail the run. */
    private void writeReport(PrintWriter out, Path runDir, BigDecimal budgetLeft) {
        out.println("Report: writing it (one model call for the summary, billed, within --max-cost)");
        out.flush();
        try {
            ReportGenerator.Report report = reports.generate(runDir, budgetLeft);
            if (report.summary().unavailable() != null) {
                out.println("  Written without the summary: " + report.summary().unavailable());
            }
            out.println("  Report: " + report.markdown());
            out.println("  Report (HTML): " + report.html());
            out.println("  Pull-request description: " + report.prBody());
        } catch (RuntimeException e) {
            out.println("  Could not write the report: " + e.getMessage());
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
