package dev.ferryman.fix;

import static org.assertj.core.api.Assertions.assertThat;

import dev.ferryman.errors.BuildError;
import dev.ferryman.fix.FixAgent.Proposal;
import dev.ferryman.llm.ModelReply;
import dev.ferryman.llm.ModelRequest;
import dev.ferryman.llm.TokenUsage;
import dev.ferryman.runstore.Attempt;
import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class FixAgentTest {

    private static final BuildError ERROR = new BuildError(BuildError.Kind.COMPILE,
            "src/main/java/demo/JacksonConfig.java", 17, 5, "class Jackson2ObjectMapperBuilderCustomizer",
            "cannot find symbol", "[ERROR] ...");

    private static final String DIFF = """
            diff --git a/src/main/java/demo/JacksonConfig.java b/src/main/java/demo/JacksonConfig.java
            --- a/src/main/java/demo/JacksonConfig.java
            +++ b/src/main/java/demo/JacksonConfig.java
            @@ -17,1 +17,1 @@
            -    Jackson2ObjectMapperBuilderCustomizer skipNullFields() {
            +    JsonMapperBuilderCustomizer skipNullFields() {
            """;

    private final FixAgent agent = new FixAgent();
    private final FailureClasses classes = FailureClasses.bundled();

    private static ModelReply reply(String text) {
        return new ModelReply(text, "claude-opus-5-5", "end_turn", TokenUsage.NONE, BigDecimal.ZERO);
    }

    private FixContext context(List<Attempt> previous) {
        Map<String, String> editable = new LinkedHashMap<>();
        editable.put("src/main/java/demo/JacksonConfig.java", "package demo;\n\nclass JacksonConfig {\n}\n");
        editable.put("pom.xml", "<project/>\n");
        return new FixContext(ERROR, "key", classes.get("JACKSON_3").orElseThrow(), editable,
                Map.of("src/main/java/demo/Money.java", "record Money() {}\n"), previous,
                "remove `spring-boot-jackson2` once unused");
    }

    @Test
    void buildsAHighEffortRequestWithEverythingFromTheContext() {
        ModelRequest request = agent.request(context(List.of()));

        assertThat(request.effort()).isEqualTo(ModelRequest.Effort.HIGH);
        assertThat(request.maxTokens()).isEqualTo(FixAgent.MAX_TOKENS);
        assertThat(request.prompt())
                .contains("Class: JACKSON_3\n{")
                .contains("**Guidance for the fix agent**")
                .contains("### src/main/java/demo/JacksonConfig.java\n```\n   1 | package demo;\n   2 | \n   3 | class JacksonConfig {")
                .contains("### pom.xml\n```\n   1 | <project/>")
                .contains("## pom.xml edits allowed for this class\nremove `spring-boot-jackson2` once unused")
                .contains("## Related files (read-only)\n### src/main/java/demo/Money.java")
                .contains("## Earlier attempts that failed\n(none)")
                .doesNotContain("{{")
                .doesNotContain("<!--");
    }

    @Test
    void showsEarlierFailedAttempts() {
        Attempt failed = new Attempt("run", 3, Attempt.FIX, "key", "JACKSON_3", List.of(), DIFF, "renamed",
                Attempt.Outcome.NEW_ERRORS, "COMPILE JacksonConfig.java:17 cannot find symbol class JsonMapperBuilderCustomizer",
                "claude-opus-5-5", 1, 1, BigDecimal.ONE, "t");

        String prompt = agent.request(context(List.of(failed))).prompt();

        assertThat(prompt)
                .contains("### Attempt 3\n```diff\ndiff --git a/src/main/java/demo/JacksonConfig.java")
                .contains("Result: NEW_ERRORS\nCOMPILE JacksonConfig.java:17 cannot find symbol class JsonMapperBuilderCustomizer");
    }

    @Test
    void readsADiffAndItsWhyLine() {
        Proposal proposal = agent.parse(reply("```diff\n" + DIFF + "```\nWHY: Boot 4 renamed the Jackson builder customizer."));

        assertThat(proposal).isEqualTo(new Proposal.Patch(DIFF, "Boot 4 renamed the Jackson builder customizer."));
    }

    @Test
    void readsTheRecordedJackson3Patch() {
        Proposal proposal = agent.parse(RecordedReplies.reply(RecordedReplies.JACKSON3_FIX));

        assertThat(proposal).isInstanceOfSatisfying(Proposal.Patch.class, patch -> {
            assertThat(patch.diff())
                    .startsWith("diff --git a/src/main/java/demo/JacksonConfig.java b/src/main/java/demo/JacksonConfig.java\n")
                    .contains("-import org.springframework.boot.autoconfigure.jackson.Jackson2ObjectMapperBuilderCustomizer;\n"
                            + "+import org.springframework.boot.jackson.autoconfigure.JsonMapperBuilderCustomizer;\n")
                    .contains("+        return builder -> builder.changeDefaultPropertyInclusion(inclusion -> inclusion\n")
                    .endsWith("     @Bean\n")
                    .doesNotContain("```")
                    .doesNotContain("WHY:");
            assertThat(patch.why()).isEqualTo("Boot 4 replaces Jackson2ObjectMapperBuilderCustomizer with "
                    + "JsonMapperBuilderCustomizer (org.springframework.boot.jackson.autoconfigure); NON_NULL inclusion "
                    + "is kept via changeDefaultPropertyInclusion.");
        });
    }

    @Test
    void theRecordedPatchStaysWithinItsFileAndLeavesTestsAlone() {
        Proposal.Patch patch = (Proposal.Patch) agent.parse(RecordedReplies.reply(RecordedReplies.JACKSON3_FIX));

        PatchRules.Result files = PatchRules.files(PatchRules.normalize(patch.diff()));
        assertThat(files.rejection()).isEmpty();
        assertThat(files.files()).containsExactly("src/main/java/demo/JacksonConfig.java");
        assertThat(files.files()).noneMatch(TestGuard::isTestSource);
    }

    @Test
    void readsTheRecordedBlockedReplyWithItsOptions() {
        Proposal proposal = agent.parse(RecordedReplies.reply(RecordedReplies.TEST_WEAKENING_BLOCKED));

        assertThat(proposal).isEqualTo(new Proposal.Blocked(
                "This guard test pins the certified Spring Boot major version, and only changing what it checks would "
                        + "make it pass. Overriding `app.platform.supported-major` through annotation properties counts "
                        + "as that. A person must choose:\n"
                        + "1. Certify Boot 4 and update `supported-major` to 4 in test config.\n"
                        + "2. Retire the guard test.\n"
                        + "3. Roll back the upgrade."));
    }

    @Test
    void acceptsAPlainCodeBlockAndAMissingWhy() {
        Proposal proposal = agent.parse(reply("```\n" + DIFF + "```"));

        assertThat(proposal).isInstanceOfSatisfying(Proposal.Patch.class, patch -> {
            assertThat(patch.diff()).isEqualTo(DIFF);
            assertThat(patch.why()).isEmpty();
        });
    }

    @Test
    void readsBlocked() {
        Proposal proposal = agent.parse(reply("BLOCKED\nUndertow has no Boot 4 support. Options: Tomcat or Jetty."));

        assertThat(proposal).isEqualTo(new Proposal.Blocked("Undertow has no Boot 4 support. Options: Tomcat or Jetty."));
    }

    @Test
    void anythingElseIsUnusable() {
        assertThat(agent.parse(reply("Change line 17 to use JsonMapperBuilderCustomizer.")))
                .isEqualTo(new Proposal.Unusable("no diff code block in reply"));
        assertThat(agent.parse(reply("```java\nclass A {}\n```")))
                .isEqualTo(new Proposal.Unusable("code block is not a unified diff"));
        assertThat(agent.parse(new ModelReply("```diff\n" + DIFF, "claude-opus-5-5", "max_tokens", TokenUsage.NONE,
                BigDecimal.ZERO))).isEqualTo(new Proposal.Unusable("reply ended with max_tokens"));
    }
}
