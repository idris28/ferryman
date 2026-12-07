package dev.ferryman.fix;

import dev.ferryman.errors.BuildError;
import dev.ferryman.errors.ErrorGroup;
import dev.ferryman.errors.ErrorGrouper;
import dev.ferryman.errors.ErrorIdentity;
import dev.ferryman.errors.MavenErrorParser;
import dev.ferryman.format.ProjectFormatter;
import dev.ferryman.fix.Classifier.Classification;
import dev.ferryman.fix.FailureClasses.FailureClass;
import dev.ferryman.fix.FixAgent.Proposal;
import dev.ferryman.llm.AnthropicModelClient;
import dev.ferryman.llm.CostBudget;
import dev.ferryman.llm.ModelClient;
import dev.ferryman.llm.ModelReply;
import dev.ferryman.llm.ModelRequest;
import dev.ferryman.llm.Pricing;
import dev.ferryman.runstore.Attempt;
import dev.ferryman.runstore.Attempt.Outcome;
import dev.ferryman.runstore.RunStore;
import dev.ferryman.sandbox.SandboxRunner;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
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
import java.util.function.Consumer;
import java.util.stream.Stream;

/**
 * The fix loop. Builds the upgraded project, then repeatedly takes the first error group not yet dealt with,
 * classifies it, and asks the fix agent for a patch that {@link PatchVerifier} keeps or undoes, until the build
 * is green or a budget runs out:
 *
 * <ul>
 *   <li>at most {@value #MAX_ATTEMPTS} fix attempts per error ({@value #MAX_ATTEMPTS_UNKNOWN} for UNKNOWN)</li>
 *   <li>at most {@code --max-cost} US$ of model calls; a call is only made if its worst case still fits</li>
 *   <li>at most {@value #MAX_STEPS} steps in all, as a backstop</li>
 * </ul>
 *
 * Every model call is written to the run store.
 */
public final class FixLoop implements FixStage {

    public static final int MAX_ATTEMPTS = 4;
    public static final int MAX_ATTEMPTS_UNKNOWN = 2;
    static final int MAX_STEPS = 40;

    private final SandboxRunner sandbox;
    private final ModelClient model;
    private final FailureClasses classes;
    private final Path runStoreRoot;
    private final ErrorGrouper grouper = new ErrorGrouper();
    private final Classifier classifier;
    private final FixAgent agent = new FixAgent();
    private final SecretMasker masker = new SecretMasker();
    private final Jackson2OnlyLibraries jackson2Only = Jackson2OnlyLibraries.bundled();

    public FixLoop(SandboxRunner sandbox, ModelClient model, FailureClasses classes, Path runStoreRoot) {
        this.sandbox = Objects.requireNonNull(sandbox, "sandbox");
        this.model = Objects.requireNonNull(model, "model");
        this.classes = Objects.requireNonNull(classes, "classes");
        this.runStoreRoot = Objects.requireNonNull(runStoreRoot, "runStoreRoot");
        this.classifier = new Classifier(classes);
    }

    @Override
    public FixLoopResult run(FixTarget target, FixOptions options, Consumer<String> progress) {
        return new Run(target, options, progress).run();
    }

    /** One run of the loop, with its own state. */
    private final class Run {

        private final FixTarget target;
        private final Duration timeout;
        private final CostBudget budget;
        private final boolean useModel;
        private final EditPolicy policy;
        private final Consumer<String> progress;
        private final RunStore store = RunStore.create(runStoreRoot);
        private final PatchVerifier verifier;
        private final ContextBuilder contexts;

        private final Map<String, Classification> classified = new HashMap<>();
        private final Map<String, Integer> attempts = new HashMap<>();
        private final Set<String> done = new LinkedHashSet<>();
        private final Set<String> formatTried = new LinkedHashSet<>();
        private final List<String> kept = new ArrayList<>();
        private final List<String> blocked = new ArrayList<>();
        private final List<String> reported = new ArrayList<>();
        private int calls;

        Run(FixTarget target, FixOptions options, Consumer<String> progress) {
            this.target = target;
            this.timeout = options.timeout();
            this.useModel = options.useModel();
            // Recipe-only runs never reach a model call; the budget is only there to keep the code paths the same.
            this.budget = new CostBudget(useModel ? options.maxCost() : BigDecimal.ONE);
            this.policy = new EditPolicy(options.allowBuildEdits());
            this.progress = progress;
            MavenErrorParser parser = new MavenErrorParser(MavenErrorParser.SANDBOX_ROOT, appPackages(target.project()));
            this.verifier = new PatchVerifier(sandbox, parser, ProjectFormatter.detect(target.project()));
            this.contexts = new ContextBuilder(target.project(), store, policy);
        }

        FixLoopResult run() {
            progress.accept("Run store: " + store.dir());
            verifier.formatter().ifPresent(formatter -> progress.accept("Project formatter: "
                    + formatter.plugin() + " (runs after every patch, before the rebuild)"));
            BuildOutcome current = verifier.build(target, timeout);
            progress.accept("Build after stage 1: " + summary(current));
            String stopReason = "";

            for (int step = 0; step < MAX_STEPS && stopReason.isEmpty(); step++) {
                if (current.green()) {
                    break;
                }
                if (current.timedOut()) {
                    stopReason = "the build timed out";
                    break;
                }
                Optional<ErrorGroup> next = grouper.group(current.errors()).stream()
                        .filter(group -> !done.contains(ErrorIdentity.of(group.errors().get(0))))
                        .findFirst();
                if (next.isEmpty()) {
                    stopReason = "every remaining error is blocked or reported";
                    break;
                }
                Optional<BuildOutcome> after = work(next.get().errors().get(0), current);
                if (after == null) {
                    stopReason = useModel
                            ? "cost budget reached (US$" + budget.spent() + " of US$" + budget.limit() + " spent)"
                            : "recipe-only: the errors left need the fix loop";
                } else if (after.isPresent()) {
                    current = after.get();
                }
            }
            if (stopReason.isEmpty()) {
                stopReason = current.green() ? "build is green" : "step limit reached";
            }

            FixLoopResult.Outcome outcome = current.green()
                    ? FixLoopResult.Outcome.GREEN
                    : kept.isEmpty() ? FixLoopResult.Outcome.BLOCKED : FixLoopResult.Outcome.PARTIAL;
            return new FixLoopResult(outcome, stopReason, kept, blocked, reported, current.errors(), calls,
                    budget.spent(), store.dir(), current.tests());
        }

        /**
         * One step on one error.
         *
         * @return the new build if a patch was kept, empty if not, or {@code null} when the budget is spent
         */
        private Optional<BuildOutcome> work(BuildError error, BuildOutcome current) {
            String key = ErrorIdentity.of(error);
            String label = label(error);

            if (ProjectFormatter.isFormattingError(error) && verifier.formatter().isPresent()) {
                return format(error, key, label, current);
            }

            if (!useModel) {
                return null;
            }
            Classification classification = classified.get(key);
            if (classification == null) {
                classification = knownWithoutModel(error, key, label).orElse(null);
            }
            if (classification == null) {
                ModelRequest request = classifier.request(error, contexts.sourceExcerpt(error, current.reports()),
                        failedOnBaseline(error));
                Optional<ModelReply> reply = send(request);
                if (reply.isEmpty()) {
                    return null;
                }
                classification = classifier.parse(reply.get());
                classified.put(key, classification);
                record(Attempt.CLASSIFY, key, classification.className(), List.of(), "", classification.reason(),
                        Outcome.CLASSIFIED, "confidence " + classification.confidence(), reply.get());
                progress.accept(String.format("[%d] classify %s -> %s (%s)", calls, label,
                        classification.className(), money(reply.get().costUsd())));
            }
            FailureClass failureClass = classes.get(classification.className()).orElse(classes.unknown());

            switch (failureClass.handling()) {
                case REPORT_ONLY -> {
                    done.add(key);
                    reported.add(label + ": " + classification.reason());
                    progress.accept("    " + failureClass.name() + ": reported, not patched");
                    return Optional.empty();
                }
                case NOT_BUILT -> {
                    return block(key, label, failureClass.name() + " is fixed by a step Ferryman doesn't have yet ("
                            + failureClass.fixedBy() + ")");
                }
                case NEEDS_PERSON -> {
                    String options = failureClass.options();
                    return block(key, label, failureClass.name() + " needs a person to decide: "
                            + classification.reason() + (options.isEmpty() ? "" : ". Options: " + options));
                }
                case AI -> {
                    // below
                }
            }

            int limit = failureClass.name().equals(FailureClasses.UNKNOWN) ? MAX_ATTEMPTS_UNKNOWN : MAX_ATTEMPTS;
            int used = attempts.getOrDefault(key, 0);
            if (used >= limit) {
                return block(key, label, "no kept fix after " + used + " attempts");
            }
            FixContext context = contexts.build(error, failureClass, current.reports());
            if (context.editableFiles().isEmpty()) {
                return block(key, label, "no project file to edit for this error"
                        + (policy.allowBuildEdits() ? "" : " (some files need --allow-build-edits)"));
            }
            if (context.secretsMasked() > 0) {
                progress.accept("    masked " + context.secretsMasked() + " secret(s) in the files sent");
            }

            Optional<ModelReply> reply = send(agent.request(context));
            if (reply.isEmpty()) {
                return null;
            }
            attempts.put(key, used + 1);
            Proposal proposal = agent.parse(reply.get());
            String prefix = String.format("[%d] fix %s %s (attempt %d/%d)", calls, failureClass.name(), label,
                    used + 1, limit);

            if (proposal instanceof Proposal.Blocked blockedReply) {
                record(Attempt.FIX, key, failureClass.name(), context.filesSent(), "", blockedReply.reason(),
                        Outcome.BLOCKED, "", reply.get());
                progress.accept(prefix + " -> BLOCKED (" + money(reply.get().costUsd()) + ")");
                return block(key, label, "model says a person must decide: " + blockedReply.reason());
            }
            if (proposal instanceof Proposal.Unusable unusable) {
                record(Attempt.FIX, key, failureClass.name(), context.filesSent(), "", "", Outcome.NO_PATCH,
                        unusable.reason(), reply.get());
                progress.accept(prefix + " -> no usable patch: " + unusable.reason());
                return Optional.empty();
            }
            Proposal.Patch patch = (Proposal.Patch) proposal;
            List<String> flags = fixesTestWithMainCode(error, patch.diff())
                    ? List.of(Attempt.FIXES_TEST_FAILURE)
                    : List.of();
            Verification verification = verifier.verify(target, patch.diff(),
                    new PatchVerifier.Scope(context.allowedFiles(), policy, failureClass, key, context.newFiles()), current,
                    commitMessage(failureClass, error, patch.why(), flags), timeout);
            record(Attempt.FIX, key, failureClass.name(), context.filesSent(), patch.diff(), patch.why(),
                    verification.outcome(), verification.detail(), reply.get(), flags);
            progress.accept(prefix + " -> " + verification.outcome() + ": " + firstLine(verification.detail())
                    + " (" + money(reply.get().costUsd()) + ", total " + money(budget.spent()) + ")");
            if (verification.outcome() == Outcome.BLOCKED) {
                return block(key, label, verification.detail());
            }
            if (!verification.kept()) {
                return Optional.empty();
            }
            kept.add(failureClass.name() + " " + label + ": " + (patch.why().isEmpty() ? "(no WHY line)" : patch.why())
                    + flags.stream().map(flag -> " [" + flag + "]").reduce("", String::concat));
            bringBranchBack();
            return verification.after();
        }

        /**
         * Errors Ferryman recognises itself, so no classify call is spent on them: a Jackson 2/3 mismatch at a call
         * into a library that only takes Jackson 2 types.
         */
        private Optional<Classification> knownWithoutModel(BuildError error, String key, String label) {
            Optional<String> library = contexts.failingSource(error).flatMap(source -> jackson2Only.library(error, source));
            if (library.isEmpty() || classes.get(Jackson2OnlyLibraries.CLASS).isEmpty()) {
                return Optional.empty();
            }
            Classification classification = new Classification(Jackson2OnlyLibraries.CLASS, 1.0,
                    library.get() + " only accepts Jackson 2 types, so this call can't move to Jackson 3");
            classified.put(key, classification);
            store.record(new Attempt(store.runId(), calls, Attempt.CLASSIFY, key, classification.className(), List.of(),
                    "", classification.reason(), Outcome.CLASSIFIED, "found by Ferryman, no model call", "none", 0, 0,
                    BigDecimal.ZERO, store.now()));
            progress.accept(String.format("[-] classify %s -> %s (no AI: %s)", label, classification.className(),
                    library.get()));
            return Optional.of(classification);
        }

        /**
         * Masks anything credential-like in the whole prompt (build logs, earlier diffs), then sends it if its worst
         * case fits the budget; empty when it doesn't.
         */
        private Optional<ModelReply> send(ModelRequest unmasked) {
            SecretMasker.Masked masked = masker.maskText(unmasked.prompt());
            if (masked.count() > 0) {
                progress.accept("    masked " + masked.count() + " secret(s) in the prompt");
            }
            ModelRequest request = new ModelRequest(masked.text(), unmasked.effort(), unmasked.maxTokens());
            BigDecimal worstCase = Pricing.maxCost(
                    AnthropicModelClient.MODEL, Pricing.estimateTokens(request.prompt()), request.maxTokens());
            if (!budget.canAfford(worstCase)) {
                progress.accept("Stopping: the next call could cost up to " + money(worstCase) + ", only "
                        + money(budget.remaining()) + " of the budget is left");
                return Optional.empty();
            }
            ModelReply reply = model.send(request);
            budget.record(reply.costUsd());
            calls++;
            return Optional.of(reply);
        }

        /**
         * A formatter check failed: run the project's formatter (no AI), rebuild, keep it if it helped. Tried once
         * per error; if it doesn't help, a person has to look.
         */
        private Optional<BuildOutcome> format(BuildError error, String key, String label, BuildOutcome current) {
            if (!formatTried.add(key)) {
                return block(key, label, "the project formatter didn't fix it");
            }
            Verification verification = verifier.formatOnly(target, current,
                    "Stage 2: project formatter\n\nRan " + String.join(" ", verifier.formatter().get().applyCommand())
                            + " in the sandbox for:\n" + PatchVerifier.describe(List.of(error)) + "\n"
                            + "Generated by Ferryman (run " + store.runId() + ").\n",
                    timeout);
            store.record(new Attempt(store.runId(), calls, Attempt.FORMAT, key, "FORMATTING", List.of(), "",
                    "ran the project formatter", verification.outcome(), verification.detail(), "none", 0, 0,
                    BigDecimal.ZERO, store.now()));
            progress.accept("[-] format " + label + " (no AI) -> " + verification.outcome() + ": "
                    + firstLine(verification.detail()));
            if (!verification.kept()) {
                return block(key, label, "the project formatter didn't fix it: " + firstLine(verification.detail()));
            }
            kept.add("FORMATTING " + label + ": ran the project formatter");
            bringBranchBack();
            return verification.after();
        }

        /** After a kept commit: the branch in the user's repository moves along (see {@link FixTarget}). */
        private void bringBranchBack() {
            target.branchReturn().bringBack().ifPresent(problem -> progress.accept("    " + problem));
        }

        private Optional<BuildOutcome> block(String key, String label, String reason) {
            done.add(key);
            blocked.add(label + ": " + reason);
            progress.accept("    BLOCKED " + label + ": " + reason);
            return Optional.empty();
        }

        private void record(String step, String key, String failureClass, List<String> files, String diff, String why,
                Outcome outcome, String detail, ModelReply reply) {
            record(step, key, failureClass, files, diff, why, outcome, detail, reply, List.of());
        }

        private void record(String step, String key, String failureClass, List<String> files, String diff, String why,
                Outcome outcome, String detail, ModelReply reply, List<String> flags) {
            store.record(new Attempt(store.runId(), calls, step, key, failureClass, files, diff, why, outcome, detail,
                    reply.model(), reply.usage().input() + reply.usage().cacheWrite() + reply.usage().cacheRead(),
                    reply.usage().output(), reply.costUsd(), store.now(), flags));
        }

        private String commitMessage(FailureClass failureClass, BuildError error, String why, List<String> flags) {
            String file = error.file() == null ? "build" : Path.of(error.file()).getFileName().toString();
            return "Stage 2: fix " + failureClass.name() + " in " + file + "\n\n"
                    + (why.isEmpty() ? "" : why + "\n\n")
                    + "Error: " + PatchVerifier.describe(List.of(error)) + "\n"
                    + flags.stream().map(flag -> "Note: " + flag + "\n").reduce("", String::concat)
                    + "Generated by Ferryman (run " + store.runId() + ", call " + calls + ").\n";
        }
    }

    /** A test failed and the patch changes code outside src/test/: the report should point the reviewer at it. */
    static boolean fixesTestWithMainCode(BuildError error, String diff) {
        if (error.kind() != BuildError.Kind.TEST) {
            return false;
        }
        PatchRules.Result files = PatchRules.files(PatchRules.normalize(diff));
        return files.files().stream().anyMatch(file -> !file.contains("src/test/"));
    }

    /**
     * The baseline was green before stage 1 ran (Ferryman requires it), so nothing failed on the baseline.
     * When baselines can be red this has to look the error up in the baseline build.
     */
    static String failedOnBaseline(BuildError error) {
        return error.kind() == BuildError.Kind.TEST ? "no" : "not a test";
    }

    /**
     * The project's own packages: the longest package prefix shared by every class in src/main/java (in any
     * module), or every top-level package when they share none.
     */
    static List<String> appPackages(Path project) {
        List<String> packages;
        try (Stream<Path> paths = Files.walk(project, 20)) {
            packages = paths.filter(path -> path.toString().endsWith(".java"))
                    .filter(path -> !path.toString().contains("/target/"))
                    .map(path -> project.relativize(path).toString())
                    .filter(path -> path.contains("src/main/java/"))
                    .map(path -> path.substring(path.indexOf("src/main/java/") + "src/main/java/".length()))
                    .map(path -> path.contains("/") ? path.substring(0, path.lastIndexOf('/')).replace('/', '.') : "")
                    .filter(name -> !name.isEmpty())
                    .distinct()
                    .sorted()
                    .toList();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        if (packages.isEmpty()) {
            return List.of();
        }
        String common = packages.get(0);
        for (String name : packages) {
            while (!(name.equals(common) || name.startsWith(common + "."))) {
                int dot = common.lastIndexOf('.');
                if (dot < 0) {
                    common = "";
                    break;
                }
                common = common.substring(0, dot);
            }
        }
        if (!common.isEmpty()) {
            return List.of(common);
        }
        return packages.stream().map(name -> name.split("\\.")[0]).distinct().toList();
    }

    private static String summary(BuildOutcome build) {
        if (build.green()) {
            return "green";
        }
        Map<BuildError.Kind, Long> counts = new java.util.EnumMap<>(BuildError.Kind.class);
        build.errors().forEach(error -> counts.merge(error.kind(), 1L, Long::sum));
        return build.errors().size() + " error(s) " + counts;
    }

    private static String label(BuildError error) {
        String where = error.file() == null ? (error.symbol() == null ? "" : error.symbol())
                : Path.of(error.file()).getFileName() + (error.line() == null ? "" : ":" + error.line());
        return error.kind() + " " + where;
    }

    private static String money(BigDecimal amount) {
        return "US$" + amount.setScale(2, java.math.RoundingMode.HALF_UP).toPlainString();
    }

    private static String firstLine(String text) {
        return text.lines().findFirst().orElse("");
    }
}
