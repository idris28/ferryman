package dev.ferryman.report;

import dev.ferryman.baseline.TestSummary;
import dev.ferryman.report.ReportFacts.Blocked;
import dev.ferryman.report.ReportFacts.Concern;
import dev.ferryman.report.ReportFacts.KeptPatch;
import dev.ferryman.report.ReportFacts.LookClosely;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * {@code report.md}: the migration report for the engineer who reviews and merges the upgrade branch. Everything
 * except the summary comes from {@link ReportFacts}; the HTML report is rendered from this Markdown.
 */
public final class MarkdownReport {

    private MarkdownReport() {}

    public static String render(ReportFacts facts, Summary summary) {
        StringBuilder md = new StringBuilder();
        md.append("# Ferryman migration report\n\n");
        md.append("**Outcome: ").append(facts.outcome()).append("**: ").append(upgrade(facts))
                .append(" on branch `").append(facts.branch()).append("` (").append(facts.stopReason()).append(").\n\n");

        md.append("## Summary\n\n");
        md.append(summary.textIfWritten().orElse("_Summary not available: " + summary.unavailable() + "_")).append("\n\n");

        lookClosely(md, facts.lookClosely());
        decisions(md, facts.blocked());
        tests(md, facts.tests());
        changes(md, facts);
        environment(md, facts);
        model(md, facts.model());

        md.append("---\n\nRun `").append(facts.runId()).append("`. Every model call, with its prompt files and diff, is in ")
                .append("`attempts.jsonl` next to this report.\n");
        return md.toString();
    }

    /** {@code Spring Boot 3.5.6 to 4.2.0}, or what is known of it. */
    static String upgrade(ReportFacts facts) {
        if (facts.fromVersion() == null && facts.toVersion() == null) {
            return "Spring Boot upgrade (versions unknown: the parent isn't spring-boot-starter-parent)";
        }
        return "Spring Boot " + orUnknown(facts.fromVersion()) + " to " + orUnknown(facts.toVersion());
    }

    private static void lookClosely(StringBuilder md, List<LookClosely> items) {
        md.append("## Look closely\n\n");
        if (items.isEmpty()) {
            md.append("Nothing: no security-related, pom.xml or test-file change, and no main-code change made to "
                    + "fix a test.\n\n");
            return;
        }
        md.append("Read these changes line by line before merging.\n\n");
        Map<Concern, List<LookClosely>> byConcern = new LinkedHashMap<>();
        items.forEach(item -> byConcern.computeIfAbsent(item.concern(), c -> new java.util.ArrayList<>()).add(item));
        byConcern.forEach((concern, list) -> {
            md.append("### ").append(concern.title()).append("\n\n");
            md.append(switch (concern) {
                case SECURITY -> "These files use Spring Security. Check that no rule got more open.\n\n";
                case POM -> "Dependency and build changes.\n\n";
                case TEST_FILE -> "Check that every test still checks what it did before.\n\n";
                case TEST_FIXED_IN_MAIN_CODE ->
                        "A test failed and main code was changed to make it pass. Check the test was wrong to fail.\n\n";
            });
            list.forEach(item -> md.append("- `").append(item.file()).append("`: ")
                    .append(String.join(", ", item.changedBy())).append("\n"));
            md.append("\n");
        });
    }

    private static void decisions(StringBuilder md, List<Blocked> blocked) {
        md.append("## Decisions for you\n\n");
        if (blocked.isEmpty()) {
            md.append("None.\n\n");
            return;
        }
        for (Blocked item : blocked) {
            md.append("- [ ] **").append(item.error()).append("**: ").append(item.reason()).append("\n");
            for (int i = 0; i < item.options().size(); i++) {
                md.append("  ").append(i + 1).append(". ").append(item.options().get(i)).append("\n");
            }
        }
        md.append("\n");
    }

    private static void tests(StringBuilder md, ReportFacts.Tests tests) {
        md.append("## Tests\n\n");
        md.append("| | Before (Boot 3) | After (Boot 4) |\n|---|---|---|\n");
        md.append("| Executed (run minus skipped) | ").append(orNone(tests.executedBefore())).append(" | ")
                .append(orNone(tests.executedAfter())).append(" |\n");
        md.append("| Run / failures / errors / skipped | ").append(counts(tests.before())).append(" | ")
                .append(counts(tests.after())).append(" |\n\n");
        if (tests.after() == null) {
            md.append("The last build stopped before the tests ran.\n\n");
            return;
        }
        int failing = tests.after().failures() + tests.after().errors();
        if (failing > 0) {
            md.append("**").append(failing).append(failing == 1 ? " test fails" : " tests fail")
                    .append(" after the upgrade.**\n\n");
        }
        if (tests.executedBefore() != null && tests.executedAfter() < tests.executedBefore()) {
            md.append("**Fewer tests ran after the upgrade than before.**\n\n");
        }
    }

    private static void changes(StringBuilder md, ReportFacts facts) {
        md.append("## What changed\n\n");
        md.append("| Step | Files | Lines |\n|---|---|---|\n");
        md.append("| OpenRewrite recipe | ").append(facts.recipe().files()).append(" | ").append(lines(facts.recipe()))
                .append(" |\n");
        md.append("| Project formatter (Stage 1b) | ").append(facts.formatter().files()).append(" | ")
                .append(lines(facts.formatter())).append(" |\n");
        Map<String, List<KeptPatch>> byClass = facts.kept().stream()
                .collect(Collectors.groupingBy(KeptPatch::failureClass, LinkedHashMap::new, Collectors.toList()));
        byClass.forEach((failureClass, patches) -> {
            long files = patches.stream().flatMap(p -> p.files().stream()).distinct().count();
            int added = patches.stream().mapToInt(KeptPatch::added).sum();
            int deleted = patches.stream().mapToInt(KeptPatch::deleted).sum();
            md.append("| Fix loop: ").append(failureClass).append(" (").append(patches.size())
                    .append(patches.size() == 1 ? " patch" : " patches").append(") | ").append(files).append(" | ")
                    .append(added + deleted == 0 ? "-" : "+" + added + " -" + deleted).append(" |\n");
        });
        md.append("\n");

        if (!facts.recipe().paths().isEmpty()) {
            md.append("### Recipe\n\n");
            facts.recipe().paths().forEach(path -> md.append("- `").append(path).append("`\n"));
            md.append("\n");
        }
        if (!facts.formatter().paths().isEmpty()) {
            md.append("### Project formatter\n\n");
            facts.formatter().paths().forEach(path -> md.append("- `").append(path).append("`\n"));
            md.append("\n");
        }
        if (!facts.kept().isEmpty()) {
            md.append("### Kept patches\n\n");
            int n = 1;
            for (KeptPatch patch : facts.kept()) {
                md.append(n++).append(". **").append(patch.failureClass()).append("** for ").append(patch.error());
                if (patch.call() > 0) {
                    md.append(" (model call ").append(patch.call()).append(", attempt ").append(patch.attempts())
                            .append(", ").append(money(patch.costUsd())).append(")");
                } else {
                    md.append(" (no model call)");
                }
                md.append("\n");
                if (!patch.files().isEmpty()) {
                    md.append("   - Files: ").append(patch.files().stream().map(f -> "`" + f + "`")
                            .collect(Collectors.joining(", "))).append("\n");
                }
                md.append("   - Why: ").append(patch.why().isEmpty() ? "(no WHY line)" : patch.why()).append("\n");
                patch.flags().forEach(flag -> md.append("   - Note: ").append(flag).append("\n"));
            }
            md.append("\n");
        }
    }

    private static void environment(StringBuilder md, ReportFacts facts) {
        if (!facts.environment().isEmpty()) {
            md.append("## Environment issues\n\n");
            md.append("Problems with the build machine or services, not the code. Ferryman doesn't patch these.\n\n");
            facts.environment().forEach(issue -> md.append("- ").append(issue).append("\n"));
            md.append("\n");
        }
        if (facts.errorsLeft() > 0) {
            md.append("## Errors left\n\n").append(facts.errorsLeft())
                    .append(facts.errorsLeft() == 1 ? " error is" : " errors are")
                    .append(" still in the last build. See the decisions and environment issues above.\n\n");
        }
    }

    private static void model(StringBuilder md, ReportFacts.ModelUse model) {
        md.append("## Model calls\n\n");
        if (model.calls() == 0) {
            md.append("None: the recipe and the project formatter did everything.\n\n");
            return;
        }
        md.append("| Step | Calls | Cost |\n|---|---|---|\n");
        model.steps().forEach(step -> md.append("| ").append(step.step()).append(" | ").append(step.calls())
                .append(" | ").append(money(step.costUsd())).append(" |\n"));
        md.append("| **Total** | **").append(model.calls()).append("** | **").append(money(model.costUsd()))
                .append("** |\n\n");
        md.append(model.inputTokens()).append(" input and ").append(model.outputTokens()).append(" output tokens.\n\n");
    }

    static String money(BigDecimal amount) {
        return "US$" + amount.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }

    private static String lines(ReportFacts.Changes changes) {
        return changes.files() == 0 ? "-" : "+" + changes.added() + " -" + changes.deleted();
    }

    private static String counts(TestSummary tests) {
        return tests == null ? "none"
                : tests.testsRun() + " / " + tests.failures() + " / " + tests.errors() + " / " + tests.skipped();
    }

    private static String orNone(Integer value) {
        return value == null ? "none" : value.toString();
    }

    private static String orUnknown(String version) {
        return version == null ? "(unknown)" : version;
    }
}
