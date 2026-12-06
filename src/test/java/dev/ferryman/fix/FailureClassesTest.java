package dev.ferryman.fix;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.ferryman.fix.FailureClasses.FailureClass;
import dev.ferryman.fix.FailureClasses.Handling;
import org.junit.jupiter.api.Test;

/** Reads the real docs/failure-classes.md, as packed into the jar. */
class FailureClassesTest {

    private final FailureClasses classes = FailureClasses.bundled();

    @Test
    void readsEveryClassInTheSummaryTable() {
        assertThat(classes.all()).extracting(FailureClass::name).containsExactly(
                "ENVIRONMENT", "FORMATTING", "MODULE_RELOCATION", "JACKSON_3", "SPRING_SECURITY_7",
                "SPRING_FRAMEWORK_7", "TEST_SUPPORT", "PROPERTY_RENAMED", "DEPENDENCY_VERSION", "BUILD_CONFIG", "JACKSON2_ONLY_LIBRARY",
                "UNSUPPORTED_COMPONENT", "UNKNOWN");
    }

    @Test
    void springFramework7IsFixedByTheAgentWithoutPomEdits() {
        FailureClass framework = classes.get("SPRING_FRAMEWORK_7").orElseThrow();

        assertThat(framework.handling()).isEqualTo(Handling.AI);
        assertThat(framework.pomEditAllowed()).isFalse();
        assertThat(framework.testFileEdits()).isEqualTo("Yes: imports and types only");
        assertThat(framework.signals()).contains("org.springframework.orm.hibernate5")
                .contains("setUseTrailingSlashMatch").contains("ContentCachingRequestWrapper").contains("entrySet()");
        assertThat(framework.section()).contains("UrlHandlerFilter.trailingSlashHandler")
                .contains("org.springframework.orm.jpa.hibernate.HibernateExceptionTranslator")
                .contains("headerSet()");
        assertThat(classes.forClassifier()).contains("### SPRING_FRAMEWORK_7\n- `package org.springframework.orm.hibernate5");
    }

    @Test
    void jackson2OnlyLibraryNeedsAPersonAndListsTheOptions() {
        FailureClass jackson2Only = classes.get("JACKSON2_ONLY_LIBRARY").orElseThrow();

        assertThat(jackson2Only.handling()).isEqualTo(Handling.NEEDS_PERSON);
        assertThat(jackson2Only.pomEditAllowed()).isFalse();
        assertThat(jackson2Only.options()).startsWith("keep Jackson 2 for this call site: ")
                .contains("; move to a release of the library that supports Jackson 3")
                .endsWith("; replace the library");
        assertThat(jackson2Only.signals()).contains("com.flipkart.zjsonpatch").doesNotContain("**Options**");
        assertThat(classes.get("UNSUPPORTED_COMPONENT").orElseThrow().options()).isEmpty();
    }

    @Test
    void buildConfigIsFixedByTheAgentWithNarrowPomEdits() {
        FailureClass buildConfig = classes.get("BUILD_CONFIG").orElseThrow();

        assertThat(buildConfig.handling()).isEqualTo(Handling.AI);
        assertThat(buildConfig.pomEditAllowed()).isTrue();
        assertThat(buildConfig.pomRule()).startsWith("known build settings only");
        assertThat(buildConfig.signals()).contains("target/generated-sources").contains("junit-jupiter.version");
        assertThat(buildConfig.section()).contains("<useJakartaEe>true</useJakartaEe>").contains("BLOCKED");
    }

    @Test
    void derivesHandlingFromFixedBy() {
        assertThat(handling("ENVIRONMENT")).isEqualTo(Handling.REPORT_ONLY);
        assertThat(handling("FORMATTING")).isEqualTo(Handling.NOT_BUILT);
        assertThat(handling("UNSUPPORTED_COMPONENT")).isEqualTo(Handling.NEEDS_PERSON);
        assertThat(handling("JACKSON_3")).isEqualTo(Handling.AI);
        assertThat(handling("MODULE_RELOCATION")).isEqualTo(Handling.AI);
        assertThat(handling("UNKNOWN")).isEqualTo(Handling.AI);
    }

    @Test
    void turnsThePomColumnIntoTheFixPromptRule() {
        FailureClass jackson = classes.get("JACKSON_3").orElseThrow();
        assertThat(jackson.pomEditAllowed()).isTrue();
        assertThat(jackson.pomRule()).isEqualTo("remove `spring-boot-jackson2` once unused");

        FailureClass security = classes.get("SPRING_SECURITY_7").orElseThrow();
        assertThat(security.pomEditAllowed()).isFalse();
        assertThat(security.pomRule()).isEqualTo("None");
    }

    @Test
    void sectionIsTheGuidanceUpToTheNextClass() {
        String section = classes.get("JACKSON_3").orElseThrow().section();

        assertThat(section)
                .startsWith("Spring Boot 4 uses Jackson 3.")
                .contains("**Guidance for the fix agent**")
                .contains("`Jackson2ObjectMapperBuilderCustomizer` → `JsonMapperBuilderCustomizer`")
                .endsWith("(`maven-output/jackson3-config-*.txt`).")
                .doesNotContain("SPRING_SECURITY_7")
                .doesNotContain("---");
    }

    @Test
    void signalsAreTheListUnderSignals() {
        assertThat(classes.get("JACKSON_3").orElseThrow().signals())
                .startsWith("- `package org.springframework.boot.autoconfigure.jackson does not exist`")
                .contains("cannot find symbol: class Jackson2ObjectMapperBuilderCustomizer")
                .doesNotContain("Guidance");
    }

    @Test
    void unknownHasNoSignalsListSoItsFirstParagraphIsUsed() {
        assertThat(classes.unknown().signals()).isEqualTo("Nothing above matched. The classifier must answer `UNKNOWN` rather than guess.\nThe fix agent gets the error without class guidance and a smaller attempt budget. If it\nfails, the error is `BLOCKED` and goes into the report as a candidate for a new class.");
    }

    @Test
    void listsAllClassesForTheClassifier() {
        assertThat(classes.forClassifier())
                .startsWith("### ENVIRONMENT\n- Recipe or build tries to download something")
                .contains("### JACKSON_3\n")
                .endsWith("candidate for a new class.");
    }

    @Test
    void rejectsADocumentWithoutUnknown() {
        String markdown = "| `FOO` | AI | No | No | seen |\n\n## FOO\n\n**Signals**\n- x\n";

        assertThatThrownBy(() -> FailureClasses.parse(markdown))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("UNKNOWN");
    }

    @Test
    void rejectsAClassWithoutSection() {
        String markdown = "| `UNKNOWN` | AI | No | No | — |\n";

        assertThatThrownBy(() -> FailureClasses.parse(markdown)).hasMessageContaining("has no section");
    }

    private Handling handling(String name) {
        return classes.get(name).orElseThrow().handling();
    }
}
