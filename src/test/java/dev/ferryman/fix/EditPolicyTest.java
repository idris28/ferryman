package dev.ferryman.fix;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class EditPolicyTest {

    private final EditPolicy strict = new EditPolicy(false);
    private final EditPolicy wide = new EditPolicy(true);
    private final FailureClasses classes = FailureClasses.bundled();

    @Test
    void envFilesAndMavenConfigAreNeverEdited() {
        for (EditPolicy policy : new EditPolicy[] {strict, wide}) {
            assertThat(policy.refusal(".env")).isPresent();
            assertThat(policy.refusal("config/.env.local")).isPresent();
            assertThat(policy.refusal(".mvn/maven.config")).hasValueSatisfying(r -> assertThat(r).contains("skip tests"));
            assertThat(policy.refusal("core/.mvn/jvm.config")).isPresent();
        }
        assertThat(EditPolicy.maySend(".env.production")).isFalse();
        assertThat(EditPolicy.maySend("src/main/resources/application.properties")).isTrue();
    }

    @Test
    void githubAndTestResourcesNeedTheFlag() {
        assertThat(strict.refusal(".github/workflows/ci.yml")).hasValueSatisfying(r -> assertThat(r).contains("--allow-build-edits"));
        assertThat(strict.refusal("src/test/resources/application-test.properties")).isPresent();
        assertThat(strict.refusal("web/src/test/resources/expected.json")).isPresent();
        assertThat(wide.refusal(".github/workflows/ci.yml")).isEmpty();
        assertThat(wide.refusal("src/test/resources/application-test.properties")).isEmpty();
    }

    @Test
    void codeTestsAndPomAreAllowedByDefault() {
        assertThat(strict.refusal("src/main/java/demo/A.java")).isEmpty();
        assertThat(strict.refusal("src/test/java/demo/ATest.java")).isEmpty();
        assertThat(strict.refusal("pom.xml")).isEmpty();
        assertThat(strict.refusal("src/main/resources/application.properties")).isEmpty();
    }

    @Test
    void pomIsOfferedWhenTheClassNeedsItOrWithTheFlag() {
        assertThat(strict.pomEditable(classes.get("JACKSON_3").orElseThrow())).isTrue();
        assertThat(strict.pomEditable(classes.get("SPRING_SECURITY_7").orElseThrow())).isFalse();
        assertThat(wide.pomEditable(classes.get("SPRING_SECURITY_7").orElseThrow())).isTrue();
    }

    @Test
    void versionChangesOnlyForDependencyVersionOrWithTheFlag() {
        assertThat(strict.versionChangesAllowed(classes.get("DEPENDENCY_VERSION").orElseThrow())).isTrue();
        assertThat(strict.versionChangesAllowed(classes.get("JACKSON_3").orElseThrow())).isFalse();
        assertThat(wide.versionChangesAllowed(classes.get("JACKSON_3").orElseThrow())).isTrue();
    }

    @Test
    void describesThePomRuleForThePrompt() {
        assertThat(strict.pomRule(classes.get("SPRING_SECURITY_7").orElseThrow())).isEqualTo("None");
        assertThat(strict.pomRule(classes.get("DEPENDENCY_VERSION").orElseThrow()))
                .contains("add a spring-boot-starter-* dependency without a version")
                .contains("change the version of an existing dependency")
                .endsWith("For this class: versions only");
        assertThat(strict.pomRule(classes.get("JACKSON_3").orElseThrow()))
                .doesNotContain("change the version");
        assertThat(wide.pomRule(classes.get("JACKSON_3").orElseThrow()))
                .contains("skipping, excluding or narrowing tests");
    }
}
