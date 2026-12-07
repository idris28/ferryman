package dev.ferryman.upgrade;

import dev.ferryman.baseline.BaselineResult;
import dev.ferryman.baseline.BaselineRunner;
import dev.ferryman.fix.FixLoopResult;
import dev.ferryman.fix.FixOptions;
import dev.ferryman.fix.FixStage;
import dev.ferryman.fix.FixTarget;
import dev.ferryman.git.BranchReturn;
import dev.ferryman.git.GitRepository;
import dev.ferryman.report.ReportGenerator;
import dev.ferryman.report.RunFacts;
import dev.ferryman.rewrite.RecipeStage;
import dev.ferryman.rewrite.RecipeStagePlan;
import dev.ferryman.rewrite.RecipeStageResult;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * The upgrade of one project, shared by {@code ferryman run} and {@code ferryman bench}: baseline, stage 1 (recipe
 * and formatter), stage 2 (the fix loop, or a recipe-only build), then the run facts and the report. It returns what
 * happened instead of printing; {@link Events} lets the caller show progress.
 *
 * <p>Model, sandbox and git failures are thrown, as before ({@code ModelException}, {@code SandboxException},
 * {@code GitException}). Problems writing the run facts or the report are passed to {@link Events#problem} and
 * never fail the run.
 */
public final class UpgradePipeline {

    /** Progress callbacks, all optional. */
    public interface Events {

        default void stage1Done(RecipeStageResult stage) {}

        default void fixLoopStarting(FixOptions options) {}

        default void fixLoopProgress(String line) {}

        default void fixLoopDone(FixLoopResult result) {}

        default void reportStarting() {}

        default void reportDone(ReportGenerator.Report report) {}

        /** Something went wrong that doesn't change the outcome, e.g. the report couldn't be written. */
        default void problem(String message) {}
    }

    /** Why a recipe-only report has no summary. */
    public static final String RECIPE_ONLY = "recipe-only run, no model calls";

    private final BaselineRunner baselineRunner;
    private final RecipeStage recipeStage;
    private final FixStage fixStage;
    private final ReportGenerator reports;

    public UpgradePipeline(BaselineRunner baselineRunner, RecipeStage recipeStage, FixStage fixStage,
            ReportGenerator reports) {
        this.baselineRunner = Objects.requireNonNull(baselineRunner, "baselineRunner");
        this.recipeStage = Objects.requireNonNull(recipeStage, "recipeStage");
        this.fixStage = Objects.requireNonNull(fixStage, "fixStage");
        this.reports = Objects.requireNonNull(reports, "reports");
    }

    /** Refuses unsuitable projects before anything is built (see {@link RecipeStage#prepare}). */
    public RecipeStagePlan prepare(Path project) {
        return recipeStage.prepare(project);
    }

    public BaselineResult baseline(Path project, Duration timeout) {
        return baselineRunner.run(project, timeout);
    }

    /**
     * Stage 1 and 2 on a project whose baseline is green.
     *
     * @param options {@link FixOptions#recipeOnly} for a run without model calls; the report then has no summary
     */
    public UpgradeResult upgrade(RecipeStagePlan plan, BaselineResult baseline, FixOptions options, Events events) {
        if (!baseline.green()) {
            throw new IllegalArgumentException("The baseline must be green");
        }
        RecipeStageResult stage = recipeStage.run(plan, options.timeout());
        events.stage1Done(stage);
        if (!stage.succeeded()) {
            return new UpgradeResult(baseline, stage, Optional.empty(), Optional.empty());
        }

        events.fixLoopStarting(options);
        FixTarget target = new FixTarget(GitRepository.open(stage.workFolder()), plan.projectPath().toString(),
                List.of(), BranchReturn.of(plan.repository(), stage.workFolder(), plan.branch()));
        FixLoopResult result = fixStage.run(target, options, events::fixLoopProgress);
        events.fixLoopDone(result);

        try {
            RunFacts.of(plan, baseline, stage, result).write(result.runDir());
        } catch (RuntimeException e) {
            // A report problem must not turn a finished upgrade into a failed run.
            events.problem("Could not save the run facts: " + e.getMessage());
        }
        events.reportStarting();
        Optional<ReportGenerator.Report> report;
        try {
            report = Optional.of(options.useModel()
                    ? reports.generate(result.runDir(), options.maxCost().subtract(result.costUsd()))
                    : reports.generateWithoutModel(result.runDir(), RECIPE_ONLY));
            events.reportDone(report.get());
        } catch (RuntimeException e) {
            report = Optional.empty();
            events.problem("Could not write the report: " + e.getMessage());
        }
        return new UpgradeResult(baseline, stage, Optional.of(result), report);
    }
}
