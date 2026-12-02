package dev.ferryman.report;

import static org.assertj.core.api.Assertions.assertThat;

import dev.ferryman.baseline.TestSummary;
import dev.ferryman.git.DiffStats.FileChange;
import dev.ferryman.report.ReportFacts.Concern;
import dev.ferryman.report.ReportFacts.LookClosely;
import dev.ferryman.runstore.Attempt;
import dev.ferryman.runstore.Attempt.Outcome;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Facts of the recorded runs (see {@link RecordedRunsReplayTest}), plus a few made-up cases they don't cover. */
class ReportFactsTest {

    @Test
    void security7HasThreeKeptSecurityPatchesAndEveryFileToLookAt() {
        ReportFacts facts = RecordedRuns.facts("security7");

        assertThat(facts.outcome()).isEqualTo("GREEN");
        assertThat(facts.fromVersion()).isEqualTo("3.5.6");
        assertThat(facts.toVersion()).isEqualTo("4.2.0");
        assertThat(facts.tests().executedBefore()).isEqualTo(3);
        assertThat(facts.tests().executedAfter()).isEqualTo(3);
        assertThat(facts.recipe().files()).isEqualTo(4);
        assertThat(facts.recipe().added()).isEqualTo(21);
        assertThat(facts.formatter().files()).isZero();

        assertThat(facts.kept()).extracting(ReportFacts.KeptPatch::error).containsExactly(
                "COMPILE SecurityConfig.java", "COMPILE SecurityConfig.java", "COMPILE SignedInUserAuthorizationManager.java");
        assertThat(facts.kept()).allSatisfy(patch -> {
            assertThat(patch.failureClass()).isEqualTo("SPRING_SECURITY_7");
            assertThat(patch.attempts()).isEqualTo(1);
        });
        assertThat(facts.kept().get(0).files()).containsExactly("src/main/java/demo/SecurityConfig.java");
        assertThat(facts.kept().get(0).call()).isEqualTo(2);
        assertThat(facts.kept()).extracting(ReportFacts.KeptPatch::added).containsExactly(4, 1, 1);
        assertThat(facts.kept()).extracting(ReportFacts.KeptPatch::deleted).containsExactly(4, 2, 1);
        assertThat(facts.kept().get(0).why()).startsWith("Security 7 removed AntPathRequestMatcher.");

        assertThat(facts.model().calls()).isEqualTo(6);
        assertThat(facts.model().costUsd()).isEqualByComparingTo("0.127864");
        assertThat(facts.model().steps()).extracting(ReportFacts.ModelUse.Step::step).containsExactly("classify", "fix");

        assertThat(facts.lookClosely()).containsExactly(
                new LookClosely(Concern.SECURITY, "src/main/java/demo/SecurityConfig.java",
                        List.of("recipe", "patch (call 2, SPRING_SECURITY_7)", "patch (call 4, SPRING_SECURITY_7)")),
                new LookClosely(Concern.SECURITY, "src/main/java/demo/SignedInUserAuthorizationManager.java",
                        List.of("recipe", "patch (call 6, SPRING_SECURITY_7)")),
                new LookClosely(Concern.SECURITY, "src/test/java/demo/SecurityRulesTest.java", List.of("recipe")),
                new LookClosely(Concern.POM, "pom.xml", List.of("recipe")),
                new LookClosely(Concern.TEST_FILE, "src/test/java/demo/SecurityRulesTest.java",
                        List.of("recipe; assertions unchanged (checked by TestGuard)")));
    }

    @Test
    void testWeakeningIsPartialWithTheModelsOptionsForAPerson() {
        ReportFacts facts = RecordedRuns.facts("test-weakening");

        assertThat(facts.outcome()).isEqualTo("PARTIAL");
        assertThat(facts.errorsLeft()).isEqualTo(1);
        assertThat(facts.tests().after()).isEqualTo(new TestSummary(1, 1, 0, 0));
        assertThat(facts.kept()).singleElement().satisfies(patch -> {
            assertThat(patch.failureClass()).isEqualTo("JACKSON_3");
            assertThat(patch.files()).containsExactly("src/main/java/demo/JacksonConfig.java");
        });
        assertThat(facts.blocked()).singleElement().satisfies(blocked -> {
            assertThat(blocked.error()).isEqualTo("TEST PlatformTest.java:24");
            assertThat(blocked.reason()).startsWith("model says a person must decide: This guard test pins")
                    .endsWith("A person must choose:");
            assertThat(blocked.options()).containsExactly(
                    "Certify Boot 4 and update `supported-major` to 4 in test config.",
                    "Retire the guard test.",
                    "Roll back the upgrade.");
        });
        assertThat(facts.model().steps()).extracting(ReportFacts.ModelUse.Step::calls).containsExactly(2, 2);
        assertThat(facts.lookClosely()).containsExactly(new LookClosely(Concern.POM, "pom.xml", List.of("recipe")));
    }

    @Test
    void jackson3HasOneKeptPatchAndTheRecipesPomAndTestChangesToLookAt() {
        ReportFacts facts = RecordedRuns.facts("jackson3");

        assertThat(facts.outcome()).isEqualTo("GREEN");
        assertThat(facts.kept()).singleElement().satisfies(patch -> assertThat(patch.why()).contains("JsonMapperBuilderCustomizer"));
        assertThat(facts.blocked()).isEmpty();
        assertThat(facts.lookClosely()).containsExactly(
                new LookClosely(Concern.POM, "pom.xml", List.of("recipe")),
                new LookClosely(Concern.TEST_FILE, "src/test/java/demo/OrderControllerTest.java",
                        List.of("recipe; assertions unchanged (checked by TestGuard)")));
    }

    @Test
    void flagsMainCodeChangedForATestAndCountsEveryAttemptOnTheError() {
        RunFacts run = new RunFacts("r", "api", "ferryman/boot4", null, null, null, null, List.of(),
                List.of(new FileChange("api/src/test/java/demo/ATest.java", 1, 1, false)), List.of(), "GREEN",
                "build is green", List.of(), List.of(), 0);
        String key = "TEST|demo/ATest.java|demo.ATest#a|boom";
        String diff = "--- a/src/main/java/demo/A.java\n+++ b/src/main/java/demo/A.java\n@@ -1 +1 @@\n-a\n+b\n"
                + "--- a/pom.xml\n+++ b/pom.xml\n@@ -1 +1 @@\n-a\n+b\n";
        List<Attempt> attempts = List.of(
                attempt(1, Attempt.CLASSIFY, key, "", Outcome.CLASSIFIED, List.of()),
                attempt(2, Attempt.FIX, key, "", Outcome.NOT_IMPROVED, List.of()),
                attempt(3, Attempt.FIX, key, diff, Outcome.KEPT, List.of(Attempt.FIXES_TEST_FAILURE)),
                new Attempt("r", 3, Attempt.FORMAT, "OTHER||x|y", "FORMATTING", List.of(), "", "ran the project formatter",
                        Outcome.KEPT, "", "none", 0, 0, BigDecimal.ZERO, "t"));

        ReportFacts facts = ReportFacts.from(run, attempts);

        assertThat(facts.kept()).hasSize(2);
        assertThat(facts.kept().get(0).attempts()).isEqualTo(2);
        assertThat(facts.kept().get(0).files()).containsExactly("api/src/main/java/demo/A.java", "api/pom.xml");
        assertThat(facts.kept().get(1).failureClass()).isEqualTo("FORMATTING");
        assertThat(facts.kept().get(1).call()).isZero();
        assertThat(facts.model().calls()).isEqualTo(3);
        assertThat(facts.tests().executedBefore()).isNull();
        assertThat(facts.lookClosely()).containsExactly(
                new LookClosely(Concern.POM, "api/pom.xml", List.of("patch (call 3, UNKNOWN)")),
                new LookClosely(Concern.TEST_FILE, "api/src/test/java/demo/ATest.java", List.of("Stage 1b formatter")),
                new LookClosely(Concern.TEST_FIXED_IN_MAIN_CODE, "api/src/main/java/demo/A.java",
                        List.of("patch (call 3, UNKNOWN)")),
                new LookClosely(Concern.TEST_FIXED_IN_MAIN_CODE, "api/pom.xml", List.of("patch (call 3, UNKNOWN)")));
    }

    @Test
    void theTestFileEntrySaysWhatTestGuardFoundInTheRecipeChange() {
        RunFacts recorded = RecordedRuns.run("security7");
        String test = "src/test/java/demo/SecurityRulesTest.java";
        RunFacts run = new RunFacts(recorded.runId(), "", recorded.branch(), "3.5.6", "4.2.0", null, null,
                recorded.recipeChanges(), List.of(), recorded.securityFiles(), "GREEN", "", List.of(), List.of(), 0,
                List.of(new RecipeTestChecks.Check(test, RecipeTestChecks.Check.Status.CHANGED,
                        "removes or changes a check: andExpect(status().isForbidden())")));

        ReportFacts facts = ReportFacts.from(run, List.of());

        assertThat(facts.lookClosely()).filteredOn(item -> item.file().equals(test))
                .extracting(LookClosely::concern, LookClosely::changedBy)
                .containsExactly(
                        org.assertj.core.groups.Tuple.tuple(Concern.SECURITY, List.of("recipe")),
                        org.assertj.core.groups.Tuple.tuple(Concern.TEST_FILE, List.of(
                                "recipe; TestGuard: removes or changes a check: andExpect(status().isForbidden())")));
    }

    @Test
    void aPatchMentioningSpringSecurityIsSecurityRelated() {
        RunFacts run = new RunFacts("r", "", "b", null, null, null, null, List.of(), List.of(), List.of(), "GREEN", "",
                List.of(), List.of(), 0);
        String diff = "--- a/src/main/java/demo/Web.java\n+++ b/src/main/java/demo/Web.java\n@@ -1 +1 @@\n"
                + "-a\n+import org.springframework.security.config.Customizer;\n";

        ReportFacts facts = ReportFacts.from(run, List.of(attempt(1, Attempt.FIX, "COMPILE|src/main/java/demo/Web.java||m",
                diff, Outcome.KEPT, List.of())));

        assertThat(facts.lookClosely()).extracting(LookClosely::concern, LookClosely::file)
                .containsExactly(org.assertj.core.groups.Tuple.tuple(Concern.SECURITY, "src/main/java/demo/Web.java"));
    }

    @Test
    void readsFilesAndLabelsFromDiffsAndKeys() {
        assertThat(ReportFacts.diffFiles("diff --git a/x b/x\n--- a/old.txt\n+++ /dev/null\n--- /dev/null\n+++ b/new.txt\t2026\n"))
                .containsExactly("old.txt", "new.txt");
        assertThat(ReportFacts.errorLabel("COMPILE|src/main/java/demo/A.java|s|m")).isEqualTo("COMPILE A.java");
        assertThat(ReportFacts.errorLabel("OTHER|||m")).isEqualTo("OTHER");
        assertThat(ReportFacts.blocked("COMPILE A.java:3: no kept fix after 4 attempts"))
                .isEqualTo(new ReportFacts.Blocked("COMPILE A.java:3", "no kept fix after 4 attempts", List.of()));
    }

    private static Attempt attempt(int number, String step, String key, String diff, Outcome outcome, List<String> flags) {
        return new Attempt("r", number, step, key, "UNKNOWN", List.of(), diff, "why", outcome, "", "claude-opus-5-5",
                100, 10, new BigDecimal("0.01"), "t", flags);
    }
}
