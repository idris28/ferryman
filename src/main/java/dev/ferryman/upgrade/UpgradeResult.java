package dev.ferryman.upgrade;

import dev.ferryman.baseline.BaselineResult;
import dev.ferryman.fix.FixLoopResult;
import dev.ferryman.report.ReportGenerator;
import dev.ferryman.rewrite.RecipeStageResult;
import java.util.Objects;
import java.util.Optional;

/**
 * What {@link UpgradePipeline#upgrade} did.
 *
 * @param fix    empty when stage 1 failed
 * @param report empty when stage 1 failed or the report couldn't be written
 */
public record UpgradeResult(
        BaselineResult baseline,
        RecipeStageResult stage,
        Optional<FixLoopResult> fix,
        Optional<ReportGenerator.Report> report) {

    public UpgradeResult {
        Objects.requireNonNull(baseline, "baseline");
        Objects.requireNonNull(stage, "stage");
        Objects.requireNonNull(fix, "fix");
        Objects.requireNonNull(report, "report");
    }

    public boolean green() {
        return fix.map(result -> result.outcome() == FixLoopResult.Outcome.GREEN).orElse(false);
    }
}
