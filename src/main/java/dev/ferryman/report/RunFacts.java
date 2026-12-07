package dev.ferryman.report;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.json.JsonMapper;
import dev.ferryman.baseline.BaselineResult;
import dev.ferryman.baseline.TestSummary;
import dev.ferryman.fix.FixLoopResult;
import dev.ferryman.git.DiffStats.FileChange;
import dev.ferryman.git.GitRepository;
import dev.ferryman.rewrite.RecipeStagePlan;
import dev.ferryman.rewrite.RecipeStageResult;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;

/**
 * What a run did outside the model calls, saved as {@value #FILE} next to {@code attempts.jsonl} so the report can
 * be built (and rebuilt) from the run folder alone. Model calls and their cost are not here: they are the attempts.
 *
 * <p>Paths of changed files are relative to the repository root; {@code projectPath} is the Maven project inside it
 * ({@code ""} for the root), which is what the fix loop's patches are relative to.
 *
 * @param fromVersion      Spring Boot parent version before stage 1, or null when the parent isn't Spring Boot's
 * @param toVersion        Spring Boot parent version after stage 1, or null
 * @param testsBefore      the baseline's test counts, or null
 * @param testsAfter       the last build's test counts, or null when it never got to the tests
 * @param recipeChanges    files changed by the stage 1 recipe commit
 * @param formatterChanges files changed by the Stage 1b formatter commit
 * @param securityFiles    Java files in the upgraded project that use Spring Security, relative to the repository
 * @param blocked          errors a person must decide on, with the reason (and the model's options, if it gave any)
 * @param environment      environment problems: reported, never patched
 * @param recipeTestChecks TestGuard on each test source the recipe changed (empty in run.json files from before
 *                         this was recorded)
 */
public record RunFacts(
        String runId,
        String projectPath,
        String branch,
        String fromVersion,
        String toVersion,
        TestSummary testsBefore,
        TestSummary testsAfter,
        List<FileChange> recipeChanges,
        List<FileChange> formatterChanges,
        List<String> securityFiles,
        String outcome,
        String stopReason,
        List<String> blocked,
        List<String> environment,
        int errorsLeft,
        List<RecipeTestChecks.Check> recipeTestChecks) {

    public static final String FILE = "run.json";

    private static final ObjectMapper JSON = JsonMapper.builder()
            .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
            .enable(SerializationFeature.INDENT_OUTPUT)
            .build();

    public RunFacts {
        Objects.requireNonNull(runId, "runId");
        Objects.requireNonNull(projectPath, "projectPath");
        Objects.requireNonNull(branch, "branch");
        recipeChanges = List.copyOf(recipeChanges);
        formatterChanges = List.copyOf(formatterChanges);
        securityFiles = List.copyOf(securityFiles);
        Objects.requireNonNull(outcome, "outcome");
        Objects.requireNonNull(stopReason, "stopReason");
        blocked = List.copyOf(blocked);
        environment = List.copyOf(environment);
        recipeTestChecks = recipeTestChecks == null ? List.of() : List.copyOf(recipeTestChecks);
    }

    /** Facts without recipe test checks. */
    public RunFacts(String runId, String projectPath, String branch, String fromVersion, String toVersion,
            TestSummary testsBefore, TestSummary testsAfter, List<FileChange> recipeChanges,
            List<FileChange> formatterChanges, List<String> securityFiles, String outcome, String stopReason,
            List<String> blocked, List<String> environment, int errorsLeft) {
        this(runId, projectPath, branch, fromVersion, toVersion, testsBefore, testsAfter, recipeChanges,
                formatterChanges, securityFiles, outcome, stopReason, blocked, environment, errorsLeft, List.of());
    }

    /** Everything the report needs from a finished run that isn't in {@code attempts.jsonl}. */
    public static RunFacts of(
            RecipeStagePlan plan, BaselineResult baseline, RecipeStageResult stage, FixLoopResult result) {
        return new RunFacts(
                result.runDir().getFileName().toString(),
                plan.projectPath().toString().replace('\\', '/'),
                stage.branch(),
                stage.fromVersion().orElse(null),
                stage.toVersion().orElse(null),
                baseline.tests().orElse(null),
                result.tests().orElse(null),
                stage.diff().files(),
                stage.formatterDiff().files(),
                SecurityFiles.in(stage.workFolder()),
                result.outcome().name(),
                result.stopReason(),
                result.blocked(),
                result.reported(),
                result.remaining().size(),
                RecipeTestChecks.of(GitRepository.open(stage.workFolder()), stage.baseCommit(), stage.commit(),
                        stage.diff().files()));
    }

    /** Writes {@value #FILE} into the run folder. */
    public Path write(Path runDir) {
        Path file = runDir.resolve(FILE);
        try {
            Files.writeString(file, JSON.writeValueAsString(this) + "\n", StandardCharsets.UTF_8);
            return file;
        } catch (IOException e) {
            throw new UncheckedIOException("Could not write " + file, e);
        }
    }

    public static RunFacts read(Path runDir) {
        Path file = runDir.resolve(FILE);
        try {
            return JSON.readValue(Files.readString(file, StandardCharsets.UTF_8), RunFacts.class);
        } catch (IOException e) {
            throw new UncheckedIOException("Could not read " + file, e);
        }
    }

    /** A file path from a fix-loop patch (relative to the project), made relative to the repository. */
    public String inRepository(String projectFile) {
        return projectPath.isEmpty() ? projectFile : projectPath + "/" + projectFile;
    }
}
