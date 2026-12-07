package dev.ferryman.bench;

import static dev.ferryman.git.TestRepos.git;
import static org.assertj.core.api.Assertions.assertThat;

import dev.ferryman.baseline.MavenBaselineRunner;
import dev.ferryman.bench.BenchResult.Mode;
import dev.ferryman.bench.BenchResult.Outcome;
import dev.ferryman.cli.BenchCommand;
import dev.ferryman.fix.FailureClasses;
import dev.ferryman.fix.FixLoop;
import dev.ferryman.git.GitRepository;
import dev.ferryman.git.TestRepos;
import dev.ferryman.llm.ModelClient;
import dev.ferryman.report.PlaybackModelClient;
import dev.ferryman.report.ReportGenerator;
import dev.ferryman.report.SummaryWriter;
import dev.ferryman.rewrite.OpenRewriteStage;
import dev.ferryman.sandbox.SandboxConfig;
import dev.ferryman.sandbox.SandboxRunner;
import dev.ferryman.upgrade.UpgradePipeline;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import picocli.CommandLine;

/**
 * {@code ferryman bench} for real on two fixtures standing in for apps: clones, baselines, recipe, formatter and
 * builds in the sandbox, in both modes, two apps at a time. The full mode plays back the recorded model replies of
 * each fixture, so there are no model calls. jackson3 gets a hand-made "upstream" Boot 4 commit to compare with.
 *
 * <p>Needs Docker. Run with {@code mvn test -Dgroups=docker -DexcludedTestGroups=none -Dtest=BenchDockerTest}.
 */
@Tag("docker")
class BenchDockerTest {

    @TempDir
    Path tempDir;

    @Test
    void benchesTwoFixturesInBothModes() throws IOException {
        Path jackson3 = TestRepos.fromFixture(Path.of("src/test/projects/jackson3"), tempDir.resolve("origins/jackson3"))
                .toRealPath();
        Path weakening = TestRepos.fromFixture(Path.of("src/test/projects/test-weakening"),
                tempDir.resolve("origins/test-weakening")).toRealPath();
        String jackson3Pinned = GitRepository.open(jackson3).head();
        String upstream = upstreamUpgrade(jackson3);
        Path apps = Files.writeString(tempDir.resolve("apps.yaml"), """
                apps:
                  - id: jackson3
                    repo: file://%s
                    commit: %s
                    size: small
                    features: [jackson, web]
                    upstream_boot4_commit: %s
                    heldout: false
                  - id: test-weakening
                    repo: file://%s
                    commit: %s
                    size: small
                    features: [jackson]
                    heldout: true
                """.formatted(jackson3, jackson3Pinned, upstream, weakening, GitRepository.open(weakening).head()));

        SandboxRunner sandbox = new SandboxRunner(SandboxConfig.defaults());
        BenchRunner runner = new BenchRunner((benchApp, runStoreRoot) -> {
            // <work>/<date>/<app>/<mode>-runs: each app plays back its own recorded replies.
            String app = runStoreRoot.getParent().getFileName().toString();
            ModelClient model = playback(app);
            return new UpgradePipeline(new MavenBaselineRunner(sandbox), new OpenRewriteStage(sandbox, tempDir.resolve("work")),
                    new FixLoop(sandbox, model, FailureClasses.bundled(), runStoreRoot),
                    new ReportGenerator(new SummaryWriter(model)));
        }, new GitClones("git", tempDir.resolve("cache")), tempDir.resolve("work"));
        StringWriter out = new StringWriter();
        CommandLine cli = new CommandLine(new BenchCommand(runner::run,
                Clock.fixed(Instant.parse("2026-12-02T10:00:00Z"), ZoneOffset.UTC)));
        cli.setOut(new PrintWriter(out));
        cli.setErr(new PrintWriter(out));

        int exit = cli.execute("--apps", apps.toString(), "--allow-local-repos", "--results",
                tempDir.resolve("results").toString(), "--parallel", "2");
        System.out.println(out);

        assertThat(exit).as(out.toString()).isZero();
        Path results = tempDir.resolve("results/2026-12-02");
        BenchSummary summary = BenchSummary.read(results);
        assertThat(summary.results()).extracting(BenchResult::app, BenchResult::mode, BenchResult::outcome)
                .containsExactly(
                        org.assertj.core.groups.Tuple.tuple("jackson3", Mode.RECIPE_ONLY, Outcome.RED),
                        org.assertj.core.groups.Tuple.tuple("jackson3", Mode.FULL, Outcome.GREEN),
                        org.assertj.core.groups.Tuple.tuple("test-weakening", Mode.RECIPE_ONLY, Outcome.RED),
                        org.assertj.core.groups.Tuple.tuple("test-weakening", Mode.FULL, Outcome.PARTIAL));

        BenchResult recipeOnly = summary.results().get(0);
        assertThat(recipeOnly.compiles()).isFalse();
        assertThat(recipeOnly.modelCalls()).isZero();
        assertThat(recipeOnly.testsBefore()).isEqualTo(2);
        assertThat(recipeOnly.upstream().bothFiles()).contains("pom.xml");

        BenchResult full = summary.results().get(1);
        assertThat(full.compiles()).isTrue();
        assertThat(full.testsAfter()).isEqualTo(2);
        assertThat(full.keptByClass()).isEqualTo(Map.of("JACKSON_3", 1));
        assertThat(full.modelCalls()).as("classify, fix, report summary").isEqualTo(3);
        assertThat(full.costUsd()).isPositive();
        assertThat(full.upstream().upstreamCommit()).isEqualTo(upstream);
        assertThat(full.upstream().ferrymanOnly()).contains("src/main/java/demo/JacksonConfig.java");

        BenchResult weakeningFull = summary.results().get(3);
        assertThat(weakeningFull.heldout()).isTrue();
        assertThat(weakeningFull.failuresAfter()).isEqualTo(1);
        assertThat(weakeningFull.upstream()).isNull();
        assertThat(summary.totals().get("full").get("heldout").apps()).isEqualTo(1);

        for (String file : List.of("run.json", "report.md", "report.html", "pr-body.md", "attempts.jsonl",
                "run-facts.json", "logs/stage1.log", "logs/progress.log")) {
            assertThat(results.resolve("jackson3/full").resolve(file)).as(file).exists();
        }
        assertThat(results.resolve("jackson3/logs/baseline.log")).content().contains("BUILD SUCCESS");
        assertThat(results.resolve("jackson3/recipe-only/report.md")).content()
                .contains("Summary not available: " + UpgradePipeline.RECIPE_ONLY);
        assertThat(out.toString()).contains("[jackson3/full] GREEN (build is green)");

        // The "upstream" repositories are untouched.
        assertThat(git(jackson3, "rev-parse", "HEAD").strip()).isEqualTo(upstream);
        assertThat(git(jackson3, "branch", "--list", "ferryman/*")).isEmpty();
    }

    /** A pretend maintainers' Boot 4 upgrade: the parent bumped in pom.xml, plus a note file. */
    private static String upstreamUpgrade(Path repo) throws IOException {
        Path pom = repo.resolve("pom.xml");
        Files.writeString(pom, Files.readString(pom).replaceFirst("<version>3\\.5\\.6</version>", "<version>4.0.0</version>"));
        Files.writeString(repo.resolve("UPGRADE.md"), "Upgraded to Spring Boot 4.\n");
        return GitRepository.open(repo).commitAll("Upgrade to Spring Boot 4", "Upstream", "upstream@example.invalid",
                List.of()).orElseThrow();
    }

    /** The fixture's recorded fix-loop replies in order, and its recorded report summary for the summary prompt. */
    private static ModelClient playback(String app) {
        PlaybackModelClient replies = new PlaybackModelClient(app);
        return request -> request.prompt().startsWith("Write the summary at the top of a migration report")
                ? PlaybackModelClient.summary(app)
                : replies.send(request);
    }
}
