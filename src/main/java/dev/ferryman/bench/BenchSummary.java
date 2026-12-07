package dev.ferryman.bench;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.json.JsonMapper;
import dev.ferryman.bench.BenchResult.Mode;
import dev.ferryman.bench.BenchResult.Outcome;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.function.Predicate;

/**
 * {@code bench/results/<date>/summary.json}: every result, and totals per mode for the tuning apps, the heldout
 * apps and all apps. Tuning and heldout totals are never mixed, so heldout numbers stay an honest check.
 *
 * @param date    the results folder name
 * @param results one per app and mode
 * @param totals  per mode ({@code recipe-only}, {@code full}), then per group ({@code tuning}, {@code heldout},
 *                {@code all})
 */
public record BenchSummary(String date, List<BenchResult> results, Map<String, Map<String, Totals>> totals) {

    public static final String FILE = "summary.json";

    private static final ObjectMapper JSON = JsonMapper.builder().enable(SerializationFeature.INDENT_OUTPUT).build();

    public BenchSummary {
        Objects.requireNonNull(date, "date");
        results = List.copyOf(results);
        // In the order given (modes, then groups), so summary.json comes out the same on every run.
        Map<String, Map<String, Totals>> ordered = new LinkedHashMap<>();
        totals.forEach((mode, groups) -> ordered.put(mode, Collections.unmodifiableMap(new LinkedHashMap<>(groups))));
        totals = Collections.unmodifiableMap(ordered);
    }

    /**
     * Totals of one group of results.
     *
     * @param upgraded    apps whose baseline was green and that got to the upgrade
     * @param greenRate   GREEN / upgraded, or null when nothing was upgraded
     * @param compileRate compiling / upgraded, or null
     */
    public record Totals(
            int apps,
            Map<Outcome, Integer> outcomes,
            int upgraded,
            Double greenRate,
            Double compileRate,
            int testGuardRejections,
            Map<String, Integer> keptByClass,
            Map<String, Integer> classifiedByClass,
            int modelCalls,
            long inputTokens,
            long outputTokens,
            BigDecimal costUsd,
            long wallClockSeconds) {

        static Totals of(List<BenchResult> results) {
            Map<Outcome, Integer> outcomes = new EnumMap<>(Outcome.class);
            for (Outcome outcome : Outcome.values()) {
                outcomes.put(outcome, 0);
            }
            Map<String, Integer> kept = new TreeMap<>();
            Map<String, Integer> classified = new TreeMap<>();
            results.forEach(result -> {
                outcomes.merge(result.outcome(), 1, Integer::sum);
                result.keptByClass().forEach((failureClass, count) -> kept.merge(failureClass, count, Integer::sum));
                result.classifiedByClass().forEach((failureClass, count) ->
                        classified.merge(failureClass, count, Integer::sum));
            });
            List<BenchResult> upgraded = results.stream()
                    .filter(result -> result.outcome() != Outcome.BASELINE_RED)
                    .filter(result -> result.compiles() != null)
                    .toList();
            long green = upgraded.stream().filter(result -> result.outcome() == Outcome.GREEN).count();
            long compiling = upgraded.stream().filter(result -> Boolean.TRUE.equals(result.compiles())).count();
            return new Totals(
                    results.size(),
                    outcomes,
                    upgraded.size(),
                    upgraded.isEmpty() ? null : (double) green / upgraded.size(),
                    upgraded.isEmpty() ? null : (double) compiling / upgraded.size(),
                    results.stream().mapToInt(BenchResult::testGuardRejections).sum(),
                    kept,
                    classified,
                    results.stream().mapToInt(BenchResult::modelCalls).sum(),
                    results.stream().mapToLong(BenchResult::inputTokens).sum(),
                    results.stream().mapToLong(BenchResult::outputTokens).sum(),
                    results.stream().map(BenchResult::costUsd).reduce(BigDecimal.ZERO, BigDecimal::add),
                    results.stream().mapToLong(BenchResult::wallClockSeconds).sum());
        }
    }

    public static BenchSummary of(String date, List<BenchResult> results) {
        Map<String, Map<String, Totals>> totals = new TreeMap<>();
        for (Mode mode : Mode.values()) {
            List<BenchResult> inMode = results.stream().filter(result -> result.mode() == mode).toList();
            if (inMode.isEmpty()) {
                continue;
            }
            Map<String, Totals> groups = new TreeMap<>();
            groups.put("tuning", Totals.of(filter(inMode, result -> !result.heldout())));
            groups.put("heldout", Totals.of(filter(inMode, BenchResult::heldout)));
            groups.put("all", Totals.of(inMode));
            totals.put(mode.folder(), groups);
        }
        List<BenchResult> sorted = new ArrayList<>(results);
        sorted.sort((a, b) -> a.app().equals(b.app()) ? a.mode().compareTo(b.mode()) : a.app().compareTo(b.app()));
        return new BenchSummary(date, sorted, totals);
    }

    private static List<BenchResult> filter(List<BenchResult> results, Predicate<BenchResult> keep) {
        return results.stream().filter(keep).toList();
    }

    public Path write(Path dir) {
        try {
            Files.createDirectories(dir);
            return Files.writeString(dir.resolve(FILE), JSON.writeValueAsString(this) + "\n");
        } catch (IOException e) {
            throw new UncheckedIOException("Could not write " + dir.resolve(FILE), e);
        }
    }

    public static BenchSummary read(Path dir) {
        try {
            return JSON.readValue(Files.readString(dir.resolve(FILE)), BenchSummary.class);
        } catch (IOException e) {
            throw new UncheckedIOException("Could not read " + dir.resolve(FILE), e);
        }
    }
}
