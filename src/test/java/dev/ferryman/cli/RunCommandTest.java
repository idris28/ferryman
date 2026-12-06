package dev.ferryman.cli;

import static dev.ferryman.git.TestRepos.git;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.ferryman.baseline.BaselineResult;
import dev.ferryman.baseline.BaselineRunner;
import dev.ferryman.baseline.TestSummary;
import dev.ferryman.fix.FixLoopResult;
import dev.ferryman.fix.FixStage;
import dev.ferryman.fix.FixTarget;
import dev.ferryman.git.DiffStats;
import java.math.BigDecimal;
import dev.ferryman.git.GitException;
import dev.ferryman.git.GitRepository;
import dev.ferryman.git.TestRepos;
import dev.ferryman.llm.ModelException;
import dev.ferryman.llm.ModelReply;
import dev.ferryman.llm.TokenUsage;
import dev.ferryman.report.ReportGenerator;
import dev.ferryman.report.RunFacts;
import dev.ferryman.report.SummaryWriter;
import dev.ferryman.rewrite.RecipeStage;
import dev.ferryman.rewrite.RecipeStagePlan;
import dev.ferryman.rewrite.RecipeStageResult;
import dev.ferryman.rewrite.StageRefusedException;
import dev.ferryman.sandbox.SandboxException;
import dev.ferryman.sandbox.SandboxResult;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import picocli.CommandLine;

class RunCommandTest {

    private static final BaselineRunner NOT_CALLED = (project, timeout) -> {
        throw new AssertionError("baseline should not run");
    };

    @TempDir
    Path tempDir;

    private Path project;
    private RecipeStagePlan plan;
    private final StringWriter out = new StringWriter();
    private final StringWriter err = new StringWriter();
    private final List<String> calls = new ArrayList<>();

    /** What the fake stage's run() does; defaults to a successful stage 1. */
    private Supplier<RecipeStageResult> stageRun;
    private RuntimeException prepareFailure;

    @BeforeEach
    void createProject() throws IOException {
        project = TestRepos.create(tempDir.resolve("My Drive/petclinic"));
        plan = new RecipeStagePlan(
                GitRepository.open(project), Path.of(""), project.resolveSibling("petclinic-ferryman"), "ferryman/boot4");
        // The test repo stands in for the worktree, so stage 2 can open it.
        stageRun = () -> RecipeStageResult.success(
                project,
                plan.branch(),
                "abc1234",
                Optional.of("def5678"),
                new DiffStats(List.of(
                        new DiffStats.FileChange("pom.xml", 3, 3, false),
                        new DiffStats.FileChange("src/main/resources/logo.png", 0, 0, true))),
                List.of("Recipe applied", "Parent spring-boot-starter-parent 4.0.10 -> 4.2.0"));
    }

    private final RecipeStage stage = new RecipeStage() {
        @Override
        public RecipeStagePlan prepare(Path path) {
            calls.add("prepare");
            if (prepareFailure != null) {
                throw prepareFailure;
            }
            return plan;
        }

        @Override
        public RecipeStageResult run(RecipeStagePlan given, Duration timeout) {
            calls.add("stage " + timeout);
            assertThat(given).isSameAs(plan);
            return stageRun.get();
        }
    };

    /** What the fake fix stage returns; defaults to green after one kept patch. */
    private Supplier<FixLoopResult> fixRun = () -> fixResult(FixLoopResult.Outcome.GREEN, "build is green");
    private final List<FixTarget> fixTargets = new ArrayList<>();

    private final FixStage fixStage = (target, options, progress) -> {
        calls.add("fix " + options.timeout() + " $" + options.maxCost().toPlainString()
                + (options.allowBuildEdits() ? " build-edits" : ""));
        fixTargets.add(target);
        try {
            Files.createDirectories(tempDir.resolve("runs/20261202-120000-abcd"));
        } catch (IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
        progress.accept("[1] classify COMPILE JacksonConfig.java:5 -> JACKSON_3 (US$0.01)");
        return fixRun.get();
    };

    private FixLoopResult fixResult(FixLoopResult.Outcome outcome, String stopReason) {
        boolean green = outcome == FixLoopResult.Outcome.GREEN;
        return new FixLoopResult(outcome, stopReason,
                outcome == FixLoopResult.Outcome.BLOCKED ? List.of() : List.of("JACKSON_3 COMPILE JacksonConfig.java:5: renamed customizer"),
                green ? List.of() : List.of("TEST OrderJsonServiceTest.java:26: no kept fix after 4 attempts"),
                List.of(),
                green ? List.of() : List.of(new dev.ferryman.errors.BuildError(dev.ferryman.errors.BuildError.Kind.TEST,
                        "demo/OrderJsonServiceTest.java", 26, null, "demo.OrderJsonServiceTest#x", "boom", "x")),
                6, new BigDecimal("0.4321"), tempDir.resolve("runs/20261202-120000-abcd"));
    }

    /** What the fake model answers for the report summary; null makes the call fail. */
    private String summaryReply = "GREEN: Spring Boot 4.0.10 to 4.2.0.";

    private ReportGenerator reports() {
        return new ReportGenerator(new SummaryWriter(request -> {
            calls.add("summary");
            if (summaryReply == null) {
                throw new ModelException("no ANTHROPIC_API_KEY", null);
            }
            return new ModelReply(summaryReply, "claude-opus-5-5", "end_turn", new TokenUsage(3000, 0, 0, 100),
                    new BigDecimal("0.014"));
        }));
    }

    private RunCommand parse(String... args) {
        RunCommand command = new RunCommand(NOT_CALLED, stage, fixStage, reports());
        new CommandLine(command).parseArgs(args);
        return command;
    }

    private int execute(BaselineRunner baseline, String... args) {
        RunCommand command = new RunCommand(baseline, stage, fixStage, reports());
        command.cloneParent = clones();
        CommandLine cli = new CommandLine(command);
        cli.setOut(new PrintWriter(out));
        cli.setErr(new PrintWriter(err));
        return cli.execute(args);
    }

    private BaselineRunner returning(BaselineResult result) {
        return (path, timeout) -> {
            calls.add("baseline " + (path.startsWith(clones()) ? "<clone>/" + path.getFileName() : path) + " " + timeout);
            // Like Maven: the build writes into the folder it builds.
            try {
                Files.createDirectories(path.resolve("target"));
                Files.writeString(path.resolve("target/build.log"), "built");
            } catch (IOException e) {
                throw new java.io.UncheckedIOException(e);
            }
            return result;
        };
    }

    private Path clones() {
        return tempDir.resolve("clones");
    }

    private static BaselineResult green(int tests) {
        SandboxResult build = new SandboxResult(0, "[INFO] BUILD SUCCESS\n", "", false, Duration.ofSeconds(83));
        return new BaselineResult(BaselineResult.Status.GREEN, Optional.of(new TestSummary(tests, 0, 0, 0)), build);
    }

    private static BaselineResult red(String stdout, boolean timedOut, Optional<TestSummary> tests) {
        SandboxResult build = new SandboxResult(timedOut ? 137 : 1, stdout, "", timedOut, Duration.ofSeconds(5));
        return new BaselineResult(BaselineResult.Status.RED, tests, build);
    }

    private static String lines(int from, int to) {
        return IntStream.rangeClosed(from, to).mapToObj(i -> "line " + i).collect(Collectors.joining("\n"));
    }

    // --- argument parsing

    @Test
    void usesDefaultsWhenOnlyThePathIsGiven() {
        RunCommand command = parse(project.toString());

        assertThat(command.projectPath()).isEqualTo(project);
        assertThat(command.baselineOnly()).isFalse();
        assertThat(command.timeout()).isEqualTo(Duration.ofMinutes(15));
    }

    @Test
    void parsesAllOptions() {
        RunCommand command = parse("--baseline-only", "--timeout", "90s", project.toString());

        assertThat(command.baselineOnly()).isTrue();
        assertThat(command.timeout()).isEqualTo(Duration.ofSeconds(90));
        assertThat(command.projectPath()).isEqualTo(project);
    }

    @Test
    void acceptsTimeoutWithEqualsSign() {
        assertThat(parse(project.toString(), "--timeout=1h").timeout()).isEqualTo(Duration.ofHours(1));
    }

    @Test
    void keepsSpacesInThePath() {
        assertThat(parse(project.toString()).projectPath().toString()).contains("My Drive");
    }

    @Test
    void requiresAProjectPath() {
        assertThatThrownBy(() -> parse("--baseline-only"))
                .isInstanceOf(CommandLine.MissingParameterException.class)
                .hasMessageContaining("<projectPath>");
    }

    @Test
    void rejectsAnInvalidTimeout() {
        assertThat(execute(NOT_CALLED, "--timeout", "soon", project.toString())).isEqualTo(CommandLine.ExitCode.USAGE);
        assertThat(err.toString()).contains("not a valid duration");
    }

    @Test
    void rejectsUnknownOptions() {
        assertThat(execute(NOT_CALLED, "--fast", project.toString())).isEqualTo(CommandLine.ExitCode.USAGE);
    }

    @Test
    void rejectsAMissingFolder() {
        assertThat(execute(NOT_CALLED, tempDir.resolve("nope").toString())).isEqualTo(CommandLine.ExitCode.USAGE);
        assertThat(err.toString()).contains("Project folder does not exist");
    }

    @Test
    void rejectsAFolderWithoutPom() throws IOException {
        Path empty = Files.createDirectory(tempDir.resolve("empty"));

        assertThat(execute(NOT_CALLED, empty.toString())).isEqualTo(CommandLine.ExitCode.USAGE);
        assertThat(err.toString()).contains("No pom.xml found");
    }

    // --- baseline

    @Test
    void baselineOnlyRunsJustTheBaseline() {
        int exit = execute(returning(green(58)), "--baseline-only", "--timeout", "2m", project.toString());

        assertThat(exit).isEqualTo(RunCommand.EXIT_GREEN);
        assertThat(calls).containsExactly("baseline <clone>/petclinic PT2M");
        assertThat(out.toString())
                .contains("mvn -B -ntp verify (timeout 2m)")
                .contains("Baseline: GREEN - 58 tests run, 0 failures, 0 errors, 0 skipped in 1m 23s")
                .doesNotContain("Stage 1");
    }

    @Test
    void theBaselineBuildsATemporaryCloneAndLeavesTheProjectFolderAlone() throws IOException {
        int exit = execute(returning(green(3)), "--baseline-only", project.toString());

        assertThat(exit).isEqualTo(RunCommand.EXIT_GREEN);
        assertThat(project.resolve("target")).doesNotExist();
        assertThat(git(project, "status", "--porcelain")).isEmpty();
        assertThat(clones()).isEmptyDirectory();
        assertThat(out.toString()).contains("In a temporary clone of the last commit; your folder is not touched.")
                .doesNotContain("uncommitted");
    }

    @Test
    void theFullRunsBaselineAlsoBuildsAClone() {
        execute(returning(green(3)), project.toString());

        assertThat(calls).contains("baseline <clone>/petclinic PT15M");
        assertThat(project.resolve("target")).doesNotExist();
        assertThat(clones()).isEmptyDirectory();
    }

    @Test
    void baselineOnlySaysWhenUncommittedChangesAreLeftOut() throws IOException {
        Files.writeString(project.resolve("NOTES.md"), "draft");

        execute(returning(green(3)), "--baseline-only", project.toString());

        assertThat(out.toString())
                .contains("Note: 1 uncommitted change(s) are not part of this build; it builds the last commit.");
        assertThat(project.resolve("NOTES.md")).hasContent("draft");
    }

    @Test
    void baselineOnlyWorksOnADirtyTree() {
        prepareFailure = new StageRefusedException("The working tree has uncommitted changes.");

        assertThat(execute(returning(green(3)), "--baseline-only", project.toString())).isEqualTo(RunCommand.EXIT_GREEN);
        assertThat(calls).doesNotContain("prepare");
    }

    @Test
    void redBaselineExitsWithOneAndDoesNotRunTheStage() {
        int exit = execute(
                returning(red(lines(1, 100), false, Optional.of(new TestSummary(4, 1, 1, 1)))), project.toString());

        assertThat(exit).isEqualTo(RunCommand.EXIT_RED);
        assertThat(out.toString())
                .contains("Baseline: RED - 4 tests run, 1 failures, 1 errors, 1 skipped in 5s - mvn exit code 1")
                .contains("line 61\n")
                .contains("line 100")
                .doesNotContain("line 60\n")
                .contains("needs a green baseline");
        assertThat(calls).noneMatch(call -> call.startsWith("stage"));
    }

    @Test
    void timedOutBaselineIsRed() {
        int exit = execute(returning(red("", true, Optional.empty())), project.toString());

        assertThat(exit).isEqualTo(RunCommand.EXIT_RED);
        assertThat(out.toString())
                .contains("no test results")
                .contains("timed out, build was stopped");
    }

    @Test
    void sandboxProblemsExitWithThree() {
        BaselineRunner broken = (path, timeout) -> {
            throw new SandboxException("Could not start 'docker'. Is Docker installed and on the PATH?");
        };

        assertThat(execute(broken, project.toString())).isEqualTo(RunCommand.EXIT_SANDBOX_ERROR);
        assertThat(err.toString()).contains("Sandbox error: Could not start 'docker'");
    }

    // --- stage 1

    @Test
    void refusesBeforeRunningTheBaseline() {
        prepareFailure = new StageRefusedException("Branch ferryman/boot4 already exists. Delete or rename it to run again.");

        int exit = execute(NOT_CALLED, project.toString());

        assertThat(exit).isEqualTo(RunCommand.EXIT_REFUSED);
        assertThat(err.toString()).contains("Refusing to run: Branch ferryman/boot4 already exists");
        assertThat(calls).containsExactly("prepare");
    }

    @Test
    void runsStage1ThenTheFixLoopAndEndsGreen() {
        int exit = execute(returning(green(3)), "--timeout", "5m", project.toString());

        assertThat(exit).isEqualTo(RunCommand.EXIT_GREEN);
        assertThat(calls).containsExactly(
                "prepare", "baseline <clone>/petclinic PT5M", "stage PT5M", "fix PT5M $3.00", "summary");
        assertThat(out.toString())
                .contains("Stage 1: OpenRewrite recipe (new branch ferryman/boot4, your checkout is not touched)")
                .contains("  Parent spring-boot-starter-parent 4.0.10 -> 4.2.0")
                .contains("  Diff: 2 files changed, +3 -3")
                .contains("    pom.xml +3 -3")
                .contains("    src/main/resources/logo.png (binary)")
                .contains("Stage 2: fix loop (budget US$3.00, model calls are billed)")
                .contains("  [1] classify COMPILE JacksonConfig.java:5 -> JACKSON_3 (US$0.01)")
                .contains("Result: GREEN - build is green; 1 patch(es) kept, 0 blocked; 6 model call(s), US$0.43")
                .contains("  Kept: JACKSON_3 COMPILE JacksonConfig.java:5: renamed customizer")
                .contains("  Every attempt: " + tempDir.resolve("runs/20261202-120000-abcd/attempts.jsonl"));
    }

    @Test
    void printsTheHomeFolderAsTilde() {
        String home = System.getProperty("user.home");
        System.setProperty("user.home", tempDir.toString());
        try {
            int exit = execute(returning(green(3)), project.toString());

            assertThat(exit).isEqualTo(RunCommand.EXIT_GREEN);
            assertThat(out.toString())
                    .contains("Project: ~/My Drive/petclinic")
                    .contains("  Every attempt: ~/runs/20261202-120000-abcd/attempts.jsonl")
                    .contains("  Report: ~/runs/20261202-120000-abcd/report.md")
                    .contains("  Report (HTML): ~/runs/20261202-120000-abcd/report.html")
                    .contains("  Pull-request description: ~/runs/20261202-120000-abcd/pr-body.md")
                    .doesNotContain(tempDir.toString());
        } finally {
            System.setProperty("user.home", home);
        }
    }

    @Test
    void printsTheHomeFolderAsTildeInErrors() {
        String home = System.getProperty("user.home");
        System.setProperty("user.home", tempDir.toString());
        prepareFailure = new StageRefusedException("Branch ferryman/boot4 already exists in " + project);
        try {
            execute(NOT_CALLED, project.toString());

            assertThat(err.toString())
                    .contains("Refusing to run: Branch ferryman/boot4 already exists in ~/My Drive/petclinic")
                    .doesNotContain(tempDir.toString());
        } finally {
            System.setProperty("user.home", home);
        }
    }

    @Test
    void savesTheRunFactsNextToTheAttempts() {
        stageRun = () -> RecipeStageResult.success(project, plan.branch(), "abc1234", Optional.of("def5678"),
                        new DiffStats(List.of(new DiffStats.FileChange("pom.xml", 3, 3, false))), List.of())
                .withVersions(Optional.of("3.5.6"), Optional.of("4.2.0"));

        execute(returning(green(3)), project.toString());

        RunFacts facts = RunFacts.read(tempDir.resolve("runs/20261202-120000-abcd"));
        assertThat(facts.runId()).isEqualTo("20261202-120000-abcd");
        assertThat(facts.projectPath()).isEmpty();
        assertThat(facts.branch()).isEqualTo("ferryman/boot4");
        assertThat(facts.fromVersion()).isEqualTo("3.5.6");
        assertThat(facts.toVersion()).isEqualTo("4.2.0");
        assertThat(facts.testsBefore()).isEqualTo(new TestSummary(3, 0, 0, 0));
        assertThat(facts.testsAfter()).isNull();
        assertThat(facts.recipeChanges()).containsExactly(new DiffStats.FileChange("pom.xml", 3, 3, false));
        assertThat(facts.outcome()).isEqualTo("GREEN");
        assertThat(facts.stopReason()).isEqualTo("build is green");
        assertThat(out.toString()).doesNotContain("Could not save");
    }

    @Test
    void writesTheReportIntoTheRunFolderAndPrintsWhereItIs() throws IOException {
        int exit = execute(returning(green(3)), project.toString());

        Path runDir = tempDir.resolve("runs/20261202-120000-abcd");
        assertThat(exit).isEqualTo(RunCommand.EXIT_GREEN);
        assertThat(calls).endsWith("fix PT15M $3.00", "summary");
        assertThat(out.toString())
                .contains("Report: writing it (one model call for the summary, billed, within --max-cost)")
                .contains("  Report: " + runDir.resolve("report.md"))
                .contains("  Report (HTML): " + runDir.resolve("report.html"))
                .contains("  Pull-request description: " + runDir.resolve("pr-body.md"))
                .doesNotContain("without the summary");
        assertThat(Files.readString(runDir.resolve("report.md"))).contains("GREEN: Spring Boot 4.0.10 to 4.2.0.");
        assertThat(runDir.resolve("report.html")).exists();
        assertThat(runDir.resolve("pr-body.md")).exists();
        assertThat(git(project, "status", "--porcelain")).isEmpty();
    }

    @Test
    void writesTheReportWithoutSummaryWhenTheModelFails() {
        summaryReply = null;
        fixRun = () -> fixResult(FixLoopResult.Outcome.PARTIAL, "every remaining error is blocked or reported");

        assertThat(execute(returning(green(3)), project.toString())).isEqualTo(RunCommand.EXIT_ERRORS_LEFT);
        assertThat(out.toString())
                .contains("  Written without the summary: the model call failed: no ANTHROPIC_API_KEY")
                .contains("  Report: ");
    }

    @Test
    void aRunFactsProblemDoesNotFailTheRun() throws IOException {
        fixRun = () -> {
            FixLoopResult result = fixResult(FixLoopResult.Outcome.GREEN, "build is green");
            return new FixLoopResult(result.outcome(), result.stopReason(), result.kept(), result.blocked(),
                    result.reported(), result.remaining(), result.modelCalls(), result.costUsd(),
                    tempDir.resolve("no-such-run"));
        };

        assertThat(execute(returning(green(3)), project.toString())).isEqualTo(RunCommand.EXIT_GREEN);
        assertThat(out.toString()).contains("Could not save the run facts").contains("Could not write the report");
    }

    @Test
    void fixesInTheWorktreeWithTheMainGitFolderMounted() throws IOException {
        execute(returning(green(3)), project.toString());
        Path realProject = project.toRealPath();

        assertThat(fixTargets).singleElement().satisfies(target -> {
            assertThat(target.repository().root()).isEqualTo(realProject);
            assertThat(target.projectDir()).isEmpty();
            assertThat(target.readOnlyMounts()).containsExactly(plan.repository().commonGitDir());
        });
    }

    @Test
    void errorsLeftAfterTheFixLoopExitWithSeven() {
        fixRun = () -> fixResult(FixLoopResult.Outcome.PARTIAL, "every remaining error is blocked or reported");

        int exit = execute(returning(green(3)), "--max-cost", "1.5", project.toString());

        assertThat(exit).isEqualTo(RunCommand.EXIT_ERRORS_LEFT);
        assertThat(calls).contains("fix PT15M $1.5");
        assertThat(out.toString())
                .contains("Result: PARTIAL - every remaining error is blocked or reported")
                .contains("  Blocked: TEST OrderJsonServiceTest.java:26: no kept fix after 4 attempts")
                .contains("  Still failing: 1 error(s)");
    }

    @Test
    void modelProblemsExitWithSix() {
        fixRun = () -> {
            throw new ModelException("No usable Anthropic credentials. Set ANTHROPIC_API_KEY or run 'ant auth login'.",
                    new RuntimeException());
        };

        assertThat(execute(returning(green(3)), project.toString())).isEqualTo(RunCommand.EXIT_MODEL_ERROR);
        assertThat(err.toString()).contains("Model error: No usable Anthropic credentials");
    }

    @Test
    void passesAllowBuildEditsToTheFixLoop() {
        assertThat(parse(project.toString()).allowBuildEdits()).isFalse();

        execute(returning(green(3)), "--allow-build-edits", project.toString());

        assertThat(calls).contains("fix PT15M $3.00 build-edits");
    }

    @Test
    void maxCostDefaultsToThreeDollarsAndMustBePositive() {
        assertThat(parse(project.toString()).maxCost()).isEqualByComparingTo("3.00");
        assertThat(parse("--max-cost=0.5", project.toString()).maxCost()).isEqualByComparingTo("0.5");

        assertThat(execute(NOT_CALLED, "--max-cost", "0", project.toString())).isEqualTo(CommandLine.ExitCode.USAGE);
        assertThat(err.toString()).contains("--max-cost must be greater than zero");
        assertThat(execute(NOT_CALLED, "--max-cost", "cheap", project.toString())).isEqualTo(CommandLine.ExitCode.USAGE);
    }

    @Test
    void failedStageExitsWithFiveAndShowsTheOutput() {
        stageRun = () -> RecipeStageResult.failure(
                plan.worktreeFolder(), plan.branch(), "abc1234",
                List.of("OpenRewrite recipe failed with exit code 1; the worktree is left as it is for inspection"),
                "OpenRewrite recipe", lines(1, 50));

        int exit = execute(returning(green(3)), project.toString());

        assertThat(exit).isEqualTo(RunCommand.EXIT_STAGE_FAILED);
        assertThat(out.toString())
                .contains("worktree is left as it is")
                .contains("--- last 40 lines of OpenRewrite recipe output ---")
                .contains("line 50")
                .doesNotContain("line 10\n");
    }

    @Test
    void gitProblemsDuringTheStageExitWithFive() {
        stageRun = () -> {
            throw new GitException("git worktree add failed:\nfatal: could not create directory");
        };

        assertThat(execute(returning(green(3)), project.toString())).isEqualTo(RunCommand.EXIT_STAGE_FAILED);
        assertThat(err.toString()).contains("Git error: git worktree add failed");
    }

    @Test
    void sandboxProblemsDuringTheStageExitWithThree() {
        stageRun = () -> {
            throw new SandboxException("docker run failed:\nno space left on device");
        };

        assertThat(execute(returning(green(3)), project.toString())).isEqualTo(RunCommand.EXIT_SANDBOX_ERROR);
    }

    @Test
    void formatsDurations() {
        assertThat(RunCommand.format(Duration.ofSeconds(45))).isEqualTo("45s");
        assertThat(RunCommand.format(Duration.ofMinutes(15))).isEqualTo("15m");
        assertThat(RunCommand.format(Duration.ofSeconds(83))).isEqualTo("1m 23s");
        assertThat(RunCommand.format(Duration.ofHours(1))).isEqualTo("1h");
        assertThat(RunCommand.format(Duration.ofMinutes(90))).isEqualTo("1h 30m");
    }
}
