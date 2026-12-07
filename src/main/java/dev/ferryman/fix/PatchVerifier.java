package dev.ferryman.fix;

import dev.ferryman.errors.BuildError;
import dev.ferryman.errors.ErrorIdentity;
import dev.ferryman.errors.MavenErrorParser;
import dev.ferryman.format.ProjectFormatter;
import dev.ferryman.rewrite.OpenRewriteStage;
import dev.ferryman.runstore.Attempt.Outcome;
import dev.ferryman.sandbox.SandboxResult;
import dev.ferryman.sandbox.SandboxRunner;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Decides whether a model's patch stays.
 *
 * <ol>
 *   <li>Only files that were offered and that the {@link EditPolicy} allows; no new, deleted, renamed or binary
 *       files, no paths outside the project.</li>
 *   <li>{@code git apply --check}, then apply.</li>
 *   <li>Every changed test source must pass {@link TestGuard}.</li>
 *   <li>Rebuild in the sandbox. Keep (commit) only if at least one error went away and no new error appeared.
 *       An error only counts as new if the earlier build already reached its phase: once compile errors are
 *       fixed, test failures can show up for the first time without the patch having caused them.</li>
 * </ol>
 *
 * A patch that is not kept is undone with {@code git reset --hard}.
 */
public final class PatchVerifier {

    private final SandboxRunner sandbox;
    private final MavenErrorParser parser;
    private final Optional<ProjectFormatter> formatter;
    /** At most this many test reports' root causes go with the errors of a rejected patch. */
    static final int ROOT_CAUSES = 3;
    private static final Pattern ARTIFACT_ID = Pattern.compile("<artifactId>([^<]+)</artifactId>");

    private final TestGuard testGuard = new TestGuard();
    private final PomGuard pomGuard = new PomGuard();

    public PatchVerifier(SandboxRunner sandbox, MavenErrorParser parser) {
        this(sandbox, parser, Optional.empty());
    }

    /** @param formatter the project's formatter, run on every patch that passes the guards, before the rebuild */
    public PatchVerifier(SandboxRunner sandbox, MavenErrorParser parser, Optional<ProjectFormatter> formatter) {
        this.sandbox = Objects.requireNonNull(sandbox, "sandbox");
        this.parser = Objects.requireNonNull(parser, "parser");
        this.formatter = Objects.requireNonNull(formatter, "formatter");
    }

    public Optional<ProjectFormatter> formatter() {
        return formatter;
    }

    /**
     * {@code clean} first: the recipe step compiles the project against the old Spring Boot and leaves
     * target/classes behind, and an incremental build would then run those stale classes on the new Boot.
     * javac is forked so it picks up {@code JDK_JAVAC_OPTIONS=-Xmaxerrs 10000} from the sandbox image and reports
     * every error, not just the first 100.
     */
    public static final List<String> BUILD_COMMAND =
            List.of("mvn", "-B", "-ntp", "-Dmaven.compiler.fork=true", "clean", "verify");

    /** Builds the project in the sandbox from scratch: {@code mvn -B -ntp clean verify}. */
    public BuildOutcome build(FixTarget target, Duration timeout) {
        return BuildOutcome.of(
                sandbox.run(target.project(), target.readOnlyMounts(), BUILD_COMMAND, timeout), parser)
                .withReports(TestReports.read(target.project()));
    }

    /**
     * What a patch may touch.
     *
     * @param allowedFiles paths relative to the project that were offered as editable
     * @param edits        the edit policy of this run
     * @param failureClass the class of the error being fixed (decides e.g. whether versions may change)
     * @param targetError  identity of the error the patch is for ({@code ErrorIdentity}); it must go away. Null when
     *                     any error going away is enough.
     */
    public record Scope(Set<String> allowedFiles, EditPolicy edits, FailureClasses.FailureClass failureClass,
            String targetError, Set<String> newFiles) {

        public Scope {
            allowedFiles = Set.copyOf(allowedFiles);
            Objects.requireNonNull(edits, "edits");
            Objects.requireNonNull(failureClass, "failureClass");
            newFiles = newFiles == null ? Set.of() : Set.copyOf(newFiles);
        }

        /** A scope in which every allowed file exists already. */
        public Scope(Set<String> allowedFiles, EditPolicy edits, FailureClasses.FailureClass failureClass,
                String targetError) {
            this(allowedFiles, edits, failureClass, targetError, Set.of());
        }

        /** A scope without a targeted error: any error going away counts. */
        public Scope(Set<String> allowedFiles, EditPolicy edits, FailureClasses.FailureClass failureClass) {
            this(allowedFiles, edits, failureClass, null);
        }
    }

    /**
     * @param before        the build the patch should improve on
     * @param commitMessage used when the patch is kept
     */
    /** Why a patch that changes a Kotlin test is not applied; the patch follows it. */
    public static final String KOTLIN_TEST_BLOCKED = "Kotlin test file needs a change; Ferryman can't verify Kotlin "
            + "tests yet. Option: apply this change by hand:";

    public Verification verify(
            FixTarget target,
            String diff,
            Scope scope,
            BuildOutcome before,
            String commitMessage,
            Duration timeout) {
        String patch = PatchRules.normalize(diff);

        Optional<String> secret = secretLine(patch);
        if (secret.isPresent()) {
            return Verification.rejected(Outcome.BLOCKED, "line contains a secret: " + secret.get());
        }

        PatchRules.Result files = PatchRules.files(patch, scope.newFiles());
        if (files.rejection().isPresent()) {
            return Verification.rejected(Outcome.REJECTED_SCOPE, files.rejection().get());
        }
        for (String file : files.files()) {
            Optional<String> refusal = scope.edits().refusal(file);
            if (refusal.isPresent()) {
                return Verification.rejected(Outcome.REJECTED_SCOPE, refusal.get());
            }
        }
        List<String> outside = files.files().stream().filter(file -> !scope.allowedFiles().contains(file)).toList();
        if (!outside.isEmpty()) {
            return Verification.rejected(Outcome.REJECTED_SCOPE,
                    "patch edits files it was not offered: " + String.join(", ", outside));
        }
        // TestGuard only reads Java, so a change to a Kotlin test can't be checked for weakening: a person applies it.
        if (files.files().stream().anyMatch(TestGuard::isKotlinTestSource)) {
            return Verification.rejected(Outcome.BLOCKED, KOTLIN_TEST_BLOCKED + "\n" + patch.strip());
        }
        // The model writes LF; files with CRLF lines need the diff in their own line endings to apply.
        patch = LineEndings.adapt(patch, file -> Files.isRegularFile(target.project().resolve(file))
                ? Optional.of(read(target.project().resolve(file))) : Optional.empty());
        Optional<String> applyProblem = target.repository().apply(patch, target.projectDir(), true);
        if (applyProblem.isPresent()) {
            return Verification.rejected(Outcome.APPLY_FAILED, applyProblem.get());
        }
        target.repository().apply(patch, target.projectDir(), false).ifPresent(problem -> {
            throw new IllegalStateException("git apply failed after --check passed: " + problem);
        });

        Optional<Verification> guarded = guard(target, files.files(), scope);
        if (guarded.isPresent()) {
            target.repository().resetHard();
            return guarded.get();
        }

        // Formatting is part of the patch: kept and committed with it, or undone with it.
        String formatted = formatter.map(f -> format(f, target, timeout)).orElse("");
        Verification verdict = rebuild(target, before, scope.targetError(), commitMessage, timeout);
        return formatted.isEmpty() ? verdict : verdict.withDetail(verdict.detail() + "; " + formatted);
    }

    /**
     * For a formatting error (the project's formatter check failed): run the formatter, no AI, then rebuild and
     * keep the result if it made things better.
     */
    public Verification formatOnly(FixTarget target, BuildOutcome before, String commitMessage, Duration timeout) {
        if (formatter.isEmpty()) {
            return Verification.rejected(Outcome.NOT_IMPROVED, "the project has no formatter Ferryman can run");
        }
        String formatted = format(formatter.get(), target, timeout);
        if (target.repository().uncommittedChanges().isEmpty()) {
            return Verification.rejected(Outcome.NOT_IMPROVED, "the formatter changed nothing"
                    + (formatted.isEmpty() ? "" : "; " + formatted));
        }
        return rebuild(target, before, null, commitMessage, timeout);
    }

    /** Runs the formatter's apply goal; returns a note when it failed (the rebuild will show what's wrong). */
    private String format(ProjectFormatter projectFormatter, FixTarget target, Duration timeout) {
        SandboxResult run = sandbox.run(target.project(), target.readOnlyMounts(), projectFormatter.applyCommand(),
                timeout);
        return run.succeeded() ? "" : "formatter failed (exit " + run.exitCode() + ")";
    }

    /** Rebuilds, then commits the working tree if it is better than {@code before}, otherwise undoes it. */
    private Verification rebuild(FixTarget target, BuildOutcome before, String targetError, String commitMessage,
            Duration timeout) {
        BuildOutcome after = build(target, timeout);
        Verification verdict = judge(before, after, targetError, modules(target.project()));
        if (!verdict.kept()) {
            target.repository().resetHard();
            return verdict;
        }
        Optional<String> commit = target.repository().commitAll(
                commitMessage, OpenRewriteStage.AUTHOR_NAME, OpenRewriteStage.AUTHOR_EMAIL,
                OpenRewriteStage.COMMIT_EXCLUSIONS);
        return new Verification(Outcome.KEPT, verdict.detail(), Optional.of(after), commit);
    }

    /**
     * The model only ever saw {@link SecretMasker#PLACEHOLDER} where a secret is. A patch line containing it touches
     * a secret's line: applying it would either fail or write the placeholder into the code. A person has to make
     * that change. Returns the file it is in.
     */
    static Optional<String> secretLine(String patch) {
        String file = "";
        for (String line : patch.split("\n")) {
            if (line.startsWith("+++ ")) {
                file = line.substring(4).strip().replaceFirst("^b/", "");
            } else if (line.contains(SecretMasker.PLACEHOLDER)) {
                return Optional.of(file.isEmpty() ? "(unknown file)" : file);
            }
        }
        return Optional.empty();
    }

    /** Checks the applied change of each test source against its committed version. */
    private Optional<Verification> guard(FixTarget target, List<String> files, Scope scope) {
        for (String file : files) {
            String inRepo = target.projectDir().isEmpty() ? file : target.projectDir() + "/" + file;
            if (file.equals(EditPolicy.POM) || file.endsWith("/" + EditPolicy.POM)) {
                Optional<String> before = target.repository().show("HEAD", inRepo);
                if (before.isPresent()) {
                    Optional<PomGuard.Violation> violation = pomGuard.check(file, before.get(),
                            read(target.project().resolve(file)), scope.edits(), scope.failureClass());
                    if (violation.isPresent()) {
                        return Optional.of(Verification.rejected(violation.get().outcome(), violation.get().reason()));
                    }
                }
            }
            if (TestGuard.isTestSource(file)) {
                Optional<String> before = target.repository().show("HEAD", inRepo);
                if (before.isPresent()) {
                    Optional<String> weakened = testGuard.check(file, before.get(), read(target.project().resolve(file)));
                    if (weakened.isPresent()) {
                        return Optional.of(Verification.rejected(Outcome.REJECTED_TEST_GUARD, weakened.get()));
                    }
                }
            }
        }
        return Optional.empty();
    }

    private static String read(Path file) {
        try {
            return Files.readString(file, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Compares two builds by error identity, without module information or a targeted error. */
    static Verification judge(BuildOutcome before, BuildOutcome after) {
        return judge(before, after, null, file -> Optional.empty());
    }

    /**
     * Compares two builds by error identity.
     *
     * <p>javac stops before it reaches some files when others have errors (an unresolved import stops the whole
     * module), so fixing one file can show errors that were there all along. A compile error that wasn't there
     * before is <em>revealed</em>, not new, when its file had no errors before and its module hadn't compiled. A
     * failed test is revealed when the earlier build never ran its class (Failsafe only runs once the unit tests
     * pass). It
     * is new when its module compiled before (so the file compiled), or when its file already had other errors (so
     * javac had reached it). Other new errors count when the earlier build reached their phase.
     *
     * @param targetError identity of the error the patch is for; it must be gone. Null: any error going away counts
     * @param moduleOf    the artifactId of the module a project file belongs to, if known
     */
    static Verification judge(BuildOutcome before, BuildOutcome after, String targetError,
            Function<String, Optional<String>> moduleOf) {
        if (after.timedOut()) {
            return new Verification(Outcome.NOT_IMPROVED, "the rebuild timed out", Optional.of(after), Optional.empty());
        }
        Set<String> beforeKeys = keys(before.errors());
        Set<String> afterKeys = keys(after.errors());
        Set<String> filesWithErrors = before.errors().stream().map(BuildError::file).filter(Objects::nonNull)
                .collect(Collectors.toSet());

        List<BuildError> newErrors = new ArrayList<>();
        List<BuildError> revealed = new ArrayList<>();
        for (BuildError error : after.errors()) {
            if (beforeKeys.contains(ErrorIdentity.of(error))) {
                continue;
            }
            if (isRevealed(error, before, filesWithErrors, moduleOf)) {
                revealed.add(error);
            } else if (before.reachedPhase(BuildOutcome.phaseOf(error))) {
                newErrors.add(error);
            }
        }
        long fixed = beforeKeys.stream().filter(key -> !afterKeys.contains(key)).count();

        if (after.green()) {
            return new Verification(Outcome.KEPT, "build is green", Optional.of(after), Optional.empty());
        }
        if (!newErrors.isEmpty()) {
            return new Verification(Outcome.NEW_ERRORS, "new errors:\n" + describe(newErrors, after.reports()), Optional.of(after),
                    Optional.empty());
        }
        if (targetError != null && beforeKeys.contains(targetError) && afterKeys.contains(targetError)) {
            return new Verification(Outcome.NOT_IMPROVED, "the targeted error is still there; errors now:\n"
                    + describe(after.errors(), after.reports()), Optional.of(after), Optional.empty());
        }
        if (fixed == 0) {
            return new Verification(Outcome.NOT_IMPROVED, "no error went away; still:\n" + describe(after.errors(), after.reports()),
                    Optional.of(after), Optional.empty());
        }
        return new Verification(Outcome.KEPT, fixed + " error(s) fixed, "
                + (revealed.isEmpty() ? "" : revealed.size() + " revealed (the earlier build hadn't reached them), ")
                + after.errors().size() + " left", Optional.of(after), Optional.empty());
    }

    private static boolean isRevealed(BuildError error, BuildOutcome before, Set<String> filesWithErrors,
            Function<String, Optional<String>> moduleOf) {
        if (error.kind() == BuildError.Kind.TEST) {
            // A test in a class the earlier build never ran (e.g. Failsafe's ITs, which only run once the unit
            // tests pass) can't have been broken by the patch.
            return before.testClassesRun() != null && error.symbol() != null
                    && !before.testClassesRun().contains(error.symbol().split("#", 2)[0]);
        }
        if (error.kind() != BuildError.Kind.COMPILE || error.file() == null || filesWithErrors.contains(error.file())) {
            return false;
        }
        Optional<String> module = moduleOf.apply(error.file());
        if (module.isEmpty()) {
            return false;
        }
        String step = error.file().contains("src/test/") ? module.get() + ":test" : module.get();
        return !before.compiled().contains(step);
    }

    /** The artifactId of the module a project file is in, read from that module's pom.xml. */
    static Function<String, Optional<String>> modules(Path project) {
        Map<String, Optional<String>> cache = new HashMap<>();
        return file -> {
            int src = file.indexOf("src/");
            if (src < 0) {
                return Optional.empty();
            }
            String moduleDir = file.substring(0, src);
            return cache.computeIfAbsent(moduleDir, dir -> artifactId(project.resolve(dir).resolve("pom.xml")));
        };
    }

    /** The project's own artifactId (not the parent's). */
    static Optional<String> artifactId(Path pom) {
        if (!Files.isRegularFile(pom)) {
            return Optional.empty();
        }
        String xml = read(pom).replaceAll("(?s)<!--.*?-->", "").replaceAll("(?s)<parent>.*?</parent>", "");
        Matcher matcher = ARTIFACT_ID.matcher(xml);
        return matcher.find() ? Optional.of(matcher.group(1).strip()) : Optional.empty();
    }

    private static Set<String> keys(List<BuildError> errors) {
        return errors.stream().map(ErrorIdentity::of).collect(Collectors.toCollection(LinkedHashSet::new));
    }

    /** One line per error, for the run store and the next prompt's "earlier attempts". */
    /**
     * The errors, then the root causes of the failed tests among them from {@code reports} (each report once, at most
     * {@value #ROOT_CAUSES}): this text goes back to the model with a rejected patch, and a test that now fails
     * differently often only says "Failed to load ApplicationContext" on the console.
     */
    static String describe(List<BuildError> errors, TestReports reports) {
        StringBuilder text = new StringBuilder(describe(errors));
        Set<String> seen = new LinkedHashSet<>();
        for (BuildError error : errors) {
            Optional<TestReports.RootCause> cause = reports.rootCause(error);
            if (cause.isPresent() && seen.size() < ROOT_CAUSES && seen.add(cause.get().report())) {
                text.append("\nRoot cause, from ").append(cause.get().report()).append(":\n").append(cause.get().lines());
            }
        }
        return text.toString();
    }

    static String describe(List<BuildError> errors) {
        return errors.stream()
                .map(error -> error.kind() + " "
                        + (error.file() == null ? "" : error.file() + (error.line() == null ? "" : ":" + error.line()) + " ")
                        + error.message()
                        + (error.symbol() == null || error.message().contains(error.symbol()) ? "" : " (" + error.symbol() + ")"))
                .collect(Collectors.joining("\n"));
    }
}
