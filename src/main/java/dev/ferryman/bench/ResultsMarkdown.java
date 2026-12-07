package dev.ferryman.bench;

import dev.ferryman.bench.BenchResult.Mode;
import dev.ferryman.bench.BenchResult.Outcome;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/**
 * {@code RESULTS.md} of a benchmark run, from its {@code summary.json} and the app list. Every number comes from the
 * results; nothing is written by a model.
 */
public final class ResultsMarkdown {

    public static final String FILE = "RESULTS.md";

    /** Longest blocked or environment item shown in the notes; the full text is in the app's run.json. */
    static final int NOTE_LIMIT = 300;

    private ResultsMarkdown() {}

    public static String render(BenchSummary summary, List<BenchApp> apps) {
        return render(summary, apps, "");
    }

    /**
     * @param notesFile the text of a notes file such as {@code bench/notes/v0.2.md}, or "": its bullet items open the
     *                  Notes section word for word (anything else in the file is left out)
     */
    public static String render(BenchSummary summary, List<BenchApp> apps, String notesFile) {
        return render(summary, apps, notesFile, Optional.empty());
    }

    /**
     * @param earlier an earlier run of the same apps (e.g. the previous version's results), compared app by app
     */
    public static String render(BenchSummary summary, List<BenchApp> apps, String notesFile,
            Optional<BenchSummary> earlier) {
        Map<String, BenchApp> byId = new LinkedHashMap<>();
        apps.forEach(app -> byId.put(app.id(), app));
        List<String> ids = summary.results().stream().map(BenchResult::app).distinct().toList();
        StringBuilder md = new StringBuilder();

        md.append("# UpgradeBench results, ").append(summary.date()).append("\n\n");
        md.append(ids.size()).append(" Spring Boot 3.5 Maven apps, each upgraded at a pinned commit to Spring Boot 4 in ")
                .append("two modes: **recipe only** (OpenRewrite recipe and the project's formatter, no AI) and ")
                .append("**recipe + Ferryman** (plus the fix loop with Claude). ")
                .append(sizes(ids, byId)).append(" ")
                .append(heldout(count(ids, id -> byId.containsKey(id) && byId.get(id).heldout())))
                .append(" Generated from `")
                .append(BenchSummary.FILE).append("`.");
        List<String> versions = summary.results().stream().map(BenchResult::ferrymanVersion)
                .filter(java.util.Objects::nonNull).distinct().sorted().toList();
        if (!versions.isEmpty()) {
            md.append(" Ferryman ").append(String.join(", ", versions)).append(".");
        }
        md.append("\n\n");

        headline(md, summary);
        earlier.ifPresent(before -> comparison(md, before, summary));
        perApp(md, summary, ids, byId);
        failureClasses(md, summary);
        notes(md, summary, byId, bullets(notesFile));
        return md.toString();
    }

    /** The bullet items of a notes file, with their indented continuation lines. */
    static List<String> bullets(String notesFile) {
        List<String> lines = new ArrayList<>();
        boolean inItem = false;
        for (String line : notesFile.lines().toList()) {
            if (line.startsWith("- ")) {
                inItem = true;
                lines.add(line.stripTrailing());
            } else if (inItem && line.startsWith("  ") && !line.isBlank()) {
                lines.add(line.stripTrailing());
            } else {
                inItem = false;
            }
        }
        return lines;
    }

    private static void headline(StringBuilder md, BenchSummary summary) {
        md.append("## Headline\n\n");
        md.append("Each row compares the same apps in both modes: the apps of that group with a green baseline and ")
                .append("both modes run.\n\n");
        md.append("| Apps | Recipe only: compiling | Recipe only: green | Ferryman: compiling | Ferryman: green ")
                .append("| Test-weakening patches refused | Median cost per app | Median time per app |\n");
        md.append("|---|---|---|---|---|---|---|---|\n");
        List<String> missing = new ArrayList<>();
        group(md, summary, "Tuning", r -> !r.heldout(), missing);
        group(md, summary, "Heldout", BenchResult::heldout, missing);
        // An "all" row only adds something when there are both tuning and heldout apps, and only once every app
        // has run in both modes. Like the group rows, it is labelled with the apps it counts.
        List<String> all = apps(summary, r -> true);
        boolean bothGroups = !apps(summary, r -> !r.heldout()).isEmpty() && !apps(summary, BenchResult::heldout).isEmpty();
        if (bothGroups && all.stream().allMatch(app -> bothModes(summary, app))) {
            List<String> upgraded = upgradedInBoth(summary, all);
            if (!upgraded.isEmpty()) {
                row(md, "All (" + upgraded.size() + ")", summary, upgraded);
            }
        }
        md.append("\n");
        if (!missing.isEmpty()) {
            md.append(String.join(" ", missing)).append("\n\n");
        }
        md.append("Cost and time are for recipe + Ferryman, the upgrade only (without the baseline build). Apps whose ")
                .append("baseline was red, or that failed before the upgrade, are left out of both columns.\n\n");
    }

    /** One headline row for a group, over its apps that have both modes. */
    private static void group(StringBuilder md, BenchSummary summary, String name, Predicate<BenchResult> inGroup,
            List<String> missing) {
        List<String> apps = apps(summary, inGroup);
        List<String> both = apps.stream().filter(app -> bothModes(summary, app)).toList();
        if (both.size() < apps.size()) {
            missing.add(name + ": " + (apps.size() - both.size()) + " of " + apps.size()
                    + " app(s) haven't run in both modes yet.");
        }
        List<String> upgraded = upgradedInBoth(summary, both);
        if (!upgraded.isEmpty()) {
            row(md, name + " (" + upgraded.size() + ")", summary, upgraded);
        }
    }

    private static void row(StringBuilder md, String label, BenchSummary summary, List<String> apps) {
        List<BenchResult> recipe = apps.stream().map(app -> find(summary, app, Mode.RECIPE_ONLY).orElseThrow()).toList();
        List<BenchResult> full = apps.stream().map(app -> find(summary, app, Mode.FULL).orElseThrow()).toList();
        md.append("| ").append(label)
                .append(" | ").append(rate(recipe, r -> Boolean.TRUE.equals(r.compiles())))
                .append(" | ").append(rate(recipe, r -> r.outcome() == Outcome.GREEN))
                .append(" | ").append(rate(full, r -> Boolean.TRUE.equals(r.compiles())))
                .append(" | ").append(rate(full, r -> r.outcome() == Outcome.GREEN))
                .append(" | ").append(full.stream().mapToInt(BenchResult::testGuardRejections).sum())
                .append(" | ").append(money(median(full.stream().map(BenchResult::costUsd).toList())))
                .append(" | ").append(time(median(full.stream().map(r -> BigDecimal.valueOf(r.wallClockSeconds()))
                        .toList()).longValue()))
                .append(" |\n");
    }

    private static List<String> apps(BenchSummary summary, Predicate<BenchResult> inGroup) {
        return summary.results().stream().filter(inGroup).map(BenchResult::app).distinct().toList();
    }

    private static boolean bothModes(BenchSummary summary, String app) {
        return find(summary, app, Mode.RECIPE_ONLY).isPresent() && find(summary, app, Mode.FULL).isPresent();
    }

    /** Of these apps, the ones that got to the upgrade in both modes (green baseline, no failure before it). */
    private static List<String> upgradedInBoth(BenchSummary summary, List<String> apps) {
        return apps.stream()
                .filter(app -> find(summary, app, Mode.RECIPE_ONLY).map(r -> r.compiles() != null).orElse(false))
                .filter(app -> find(summary, app, Mode.FULL).map(r -> r.compiles() != null).orElse(false))
                .toList();
    }

    /**
     * The tuning apps of this run that also ran in recipe + Ferryman mode in {@code before}: both runs side by side.
     * Groups follow this run, so an app that was heldout before and is a tuning app now counts as tuning in both.
     */
    private static void comparison(StringBuilder md, BenchSummary before, BenchSummary now) {
        String was = label(before);
        String is = label(now);
        List<String> apps = now.results().stream()
                .filter(r -> r.mode() == Mode.FULL && !r.heldout())
                .map(BenchResult::app)
                .filter(app -> find(before, app, Mode.FULL).isPresent())
                .distinct().toList();
        md.append("## ").append(was).append(" → ").append(is).append(" on the same apps\n\n");
        if (apps.isEmpty()) {
            md.append("No tuning app ran in recipe + Ferryman mode in both runs.\n\n");
            return;
        }
        List<String> upgraded = apps.stream()
                .filter(app -> find(before, app, Mode.FULL).orElseThrow().compiles() != null)
                .filter(app -> find(now, app, Mode.FULL).orElseThrow().compiles() != null)
                .toList();
        md.append("Recipe + Ferryman on the tuning apps that ran in both: ")
                .append(was.equals(before.date()) ? "the run of `" + was + "`" : was + " (`" + before.date() + "`)")
                .append(" and this run. Apps whose baseline was red, or that failed before the upgrade, in either run ")
                .append("are left out of the counts.\n\n");
        List<String> wereHeldout = apps.stream()
                .filter(app -> find(before, app, Mode.FULL).orElseThrow().heldout()).toList();
        if (!wereHeldout.isEmpty()) {
            md.append(String.join(", ", wereHeldout)).append(wereHeldout.size() == 1 ? " was" : " were")
                    .append(" heldout in ").append(was).append(" and ")
                    .append(wereHeldout.size() == 1 ? "is a tuning app" : "are tuning apps")
                    .append(" now, so ").append(wereHeldout.size() == 1 ? "it counts" : "they count")
                    .append(" as tuning in both columns.\n\n");
        }
        List<BenchResult> old = upgraded.stream().map(app -> find(before, app, Mode.FULL).orElseThrow()).toList();
        List<BenchResult> neu = upgraded.stream().map(app -> find(now, app, Mode.FULL).orElseThrow()).toList();
        md.append("| Apps | Green: ").append(was).append(" | Green: ").append(is).append(" | Compiling: ").append(was)
                .append(" | Compiling: ").append(is).append(" | Median cost: ").append(was).append(" | Median cost: ")
                .append(is).append(" | Median time: ").append(was).append(" | Median time: ").append(is).append(" |\n");
        md.append("|---|---|---|---|---|---|---|---|---|\n");
        if (!upgraded.isEmpty()) {
            md.append("| Tuning (").append(upgraded.size()).append(")")
                    .append(" | ").append(rate(old, r -> r.outcome() == Outcome.GREEN))
                    .append(" | ").append(rate(neu, r -> r.outcome() == Outcome.GREEN))
                    .append(" | ").append(rate(old, r -> Boolean.TRUE.equals(r.compiles())))
                    .append(" | ").append(rate(neu, r -> Boolean.TRUE.equals(r.compiles())))
                    .append(" | ").append(money(median(old.stream().map(BenchResult::costUsd).toList())))
                    .append(" | ").append(money(median(neu.stream().map(BenchResult::costUsd).toList())))
                    .append(" | ").append(time(medianSeconds(old)))
                    .append(" | ").append(time(medianSeconds(neu)))
                    .append(" |\n");
        }
        md.append("\n| App | ").append(was).append(" | ").append(is).append(" | Change | Kept patches: ").append(was)
                .append(" | Kept patches: ").append(is).append(" | Cost: ").append(was).append(" | Cost: ").append(is)
                .append(" |\n|---|---|---|---|---|---|---|---|\n");
        for (String app : apps) {
            BenchResult a = find(before, app, Mode.FULL).orElseThrow();
            BenchResult b = find(now, app, Mode.FULL).orElseThrow();
            int change = Integer.compare(rank(b), rank(a));
            md.append("| ").append(app).append(" | ").append(outcome(a)).append(" | ").append(outcome(b))
                    .append(" | ").append(change > 0 ? "better" : change < 0 ? "worse" : "same")
                    .append(" | ").append(classes(a.keptByClass())).append(" | ").append(classes(b.keptByClass()))
                    .append(" | ").append(money(a.costUsd())).append(" | ").append(money(b.costUsd())).append(" |\n");
        }
        md.append("\nChange compares the end state: green, then compiling, then upgraded but not compiling, then not ")
                .append("upgraded. Two runs that end the same way can still differ in what they fixed.\n\n");
    }

    /** Green, compiling, upgraded but not compiling, not upgraded. */
    private static int rank(BenchResult result) {
        if (result.outcome() == Outcome.GREEN) {
            return 3;
        }
        if (result.compiles() == null) {
            return 0;
        }
        return result.compiles() ? 2 : 1;
    }

    /** One Ferryman version for the whole run, or the results folder name. */
    private static String label(BenchSummary summary) {
        List<String> versions = summary.results().stream().map(BenchResult::ferrymanVersion).distinct().toList();
        return versions.size() == 1 && versions.get(0) != null ? "Ferryman " + versions.get(0) : summary.date();
    }

    private static long medianSeconds(List<BenchResult> results) {
        return median(results.stream().map(r -> BigDecimal.valueOf(r.wallClockSeconds())).toList()).longValue();
    }

    private static void perApp(StringBuilder md, BenchSummary summary, List<String> ids, Map<String, BenchApp> byId) {
        md.append("## Per app\n\n");
        md.append("| App | Size | Features | Recipe only | Recipe + Ferryman | Kept patches | Cost |\n");
        md.append("|---|---|---|---|---|---|---|\n");
        for (String id : ids) {
            Optional<BenchApp> app = Optional.ofNullable(byId.get(id));
            Optional<BenchResult> recipe = find(summary, id, Mode.RECIPE_ONLY);
            Optional<BenchResult> full = find(summary, id, Mode.FULL);
            md.append("| ").append(id).append(app.filter(BenchApp::heldout).map(a -> " (heldout)").orElse(""))
                    .append(" | ").append(app.map(a -> a.size().name().toLowerCase()).orElse("?"))
                    .append(" | ").append(app.map(a -> String.join(", ", a.features())).orElse(""))
                    .append(" | ").append(recipe.map(ResultsMarkdown::outcome).orElse("not run"))
                    .append(" | ").append(full.map(ResultsMarkdown::outcome).orElse("not run"))
                    .append(" | ").append(full.map(r -> classes(r.keptByClass())).orElse(""))
                    .append(" | ").append(full.filter(r -> r.compiles() != null).map(r -> money(r.costUsd())).orElse(""))
                    .append(" |\n");
        }
        md.append("\n");
    }

    private static void failureClasses(StringBuilder md, BenchSummary summary) {
        List<BenchResult> full = results(summary, Mode.FULL);
        md.append("## Failure classes seen\n\n");
        if (full.stream().allMatch(r -> r.classifiedByClass().isEmpty())) {
            md.append("None yet: the full mode hasn't classified any error.\n\n");
            return;
        }
        Map<String, int[]> classes = new TreeMap<>();
        for (BenchResult result : full) {
            result.classifiedByClass().forEach((name, count) -> {
                int[] totals = classes.computeIfAbsent(name, n -> new int[3]);
                totals[0] += count;
                totals[1]++;
            });
            result.keptByClass().forEach((name, count) -> classes.computeIfAbsent(name, n -> new int[3])[2] += count);
        }
        md.append("Error groups the fix loop classified in recipe + Ferryman mode, across all apps.\n\n");
        md.append("| Class | Error groups | Apps | Kept patches |\n|---|---|---|---|\n");
        classes.entrySet().stream()
                .sorted(Comparator.comparing((Map.Entry<String, int[]> e) -> -e.getValue()[0]).thenComparing(Map.Entry::getKey))
                .forEach(e -> md.append("| ").append(e.getKey()).append(" | ").append(e.getValue()[0]).append(" | ")
                        .append(e.getValue()[1]).append(" | ").append(e.getValue()[2]).append(" |\n"));
        md.append("\n");
    }

    private static void notes(StringBuilder md, BenchSummary summary, Map<String, BenchApp> byId, List<String> given) {
        md.append("## Notes\n\n");
        if (!given.isEmpty()) {
            given.forEach(line -> md.append(line).append("\n"));
            md.append("\n");
        }
        List<BenchResult> notable = new ArrayList<>();
        for (BenchResult result : summary.results()) {
            boolean beforeUpgrade = result.outcome() == Outcome.BASELINE_RED || result.outcome() == Outcome.ENV_FAILURE;
            boolean fullNotGreen = result.mode() == Mode.FULL && result.outcome() != Outcome.GREEN;
            if (beforeUpgrade || fullNotGreen) {
                notable.add(result);
            }
        }
        if (notable.isEmpty()) {
            md.append("Every app that ran in recipe + Ferryman mode is green.\n\n");
        }
        for (BenchResult result : notable) {
            md.append("- **").append(result.app()).append("** (").append(label(result.mode())).append("): ")
                    .append(result.outcome()).append(", ").append(result.detail().isEmpty() ? "no reason recorded"
                            : clip(result.detail())).append("\n");
            result.blocked().forEach(item -> md.append("  - Blocked: ").append(clip(item)).append("\n"));
            result.environment().forEach(item -> md.append("  - Environment: ").append(clip(item)).append("\n"));
        }
        if (!notable.isEmpty()) {
            md.append("\n");
        }
        List<BenchApp> excluding = summary.results().stream().map(BenchResult::app).distinct()
                .map(byId::get).filter(app -> app != null && !app.excludeTests().isEmpty()).toList();
        if (!excluding.isEmpty()) {
            md.append("Tests left out because the sandbox can't run them (they need Docker or a database):\n\n");
            excluding.forEach(app -> md.append("- ").append(app.id()).append(": ")
                    .append(app.excludeTests().stream().map(t -> "`" + t + "`").collect(Collectors.joining(", ")))
                    .append("\n"));
            md.append("\n");
        }
        md.append("Recipe-only runs end RED whenever the upgraded app doesn't compile or tests fail: that is what the ")
                .append("fix loop is for, so they aren't listed one by one. Each app's `run.json`, report and logs are ")
                .append("in its results folder.\n");
    }

    // --- helpers

    private static List<BenchResult> results(BenchSummary summary, Mode mode) {
        return summary.results().stream().filter(r -> r.mode() == mode).toList();
    }

    private static String rate(List<BenchResult> results, Predicate<BenchResult> counts) {
        long hits = results.stream().filter(counts).count();
        return Math.round(100.0 * hits / results.size()) + "% (" + hits + "/" + results.size() + ")";
    }

    private static Optional<BenchResult> find(BenchSummary summary, String id, Mode mode) {
        return summary.results().stream().filter(r -> r.app().equals(id) && r.mode() == mode).findFirst();
    }

    private static String outcome(BenchResult result) {
        String tests = result.testsAfter() == null ? ""
                : ", " + result.testsAfter() + "/" + (result.testsBefore() == null ? "?" : result.testsBefore())
                        + " tests" + (result.failuresAfter() != null && result.failuresAfter() > 0
                                ? ", " + result.failuresAfter() + " failing" : "");
        String compiles = result.compiles() == null || result.compiles() || result.outcome() == Outcome.GREEN ? ""
                : ", doesn't compile";
        return result.outcome() + compiles + tests;
    }

    private static String classes(Map<String, Integer> kept) {
        return kept.entrySet().stream().map(e -> e.getKey() + " " + e.getValue()).collect(Collectors.joining(", "));
    }

    private static String sizes(List<String> ids, Map<String, BenchApp> byId) {
        Map<BenchApp.Size, Long> sizes = new TreeMap<>();
        ids.stream().map(byId::get).filter(app -> app != null)
                .forEach(app -> sizes.merge(app.size(), 1L, Long::sum));
        return "By size: " + sizes.entrySet().stream()
                .map(e -> e.getValue() + " " + e.getKey().name().toLowerCase())
                .collect(Collectors.joining(", ")) + ".";
    }

    private static long count(List<String> ids, Predicate<String> test) {
        return ids.stream().filter(test).count();
    }

    private static String heldout(long count) {
        if (count == 0) {
            return "No app in this run is heldout.";
        }
        return (count == 1 ? "1 app is heldout" : count + " apps are heldout")
                + ": never used while tuning prompts or guidance.";
    }

    private static String label(Mode mode) {
        return mode == Mode.FULL ? "recipe + Ferryman" : "recipe only";
    }

    private static BigDecimal median(List<BigDecimal> values) {
        if (values.isEmpty()) {
            return BigDecimal.ZERO;
        }
        List<BigDecimal> sorted = values.stream().sorted().toList();
        int middle = sorted.size() / 2;
        return sorted.size() % 2 == 1 ? sorted.get(middle)
                : sorted.get(middle - 1).add(sorted.get(middle)).divide(BigDecimal.valueOf(2), 6, RoundingMode.HALF_UP);
    }

    static String money(BigDecimal amount) {
        return "US$" + amount.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }

    static String time(long seconds) {
        return seconds < 60 ? seconds + "s" : seconds / 60 + "m " + seconds % 60 + "s";
    }

    private static String clip(String text) {
        String flat = text.replaceAll("\\s+", " ").strip();
        return flat.length() <= NOTE_LIMIT ? flat : flat.substring(0, NOTE_LIMIT - 3) + "...";
    }
}
