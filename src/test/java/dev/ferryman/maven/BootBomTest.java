package dev.ferryman.maven;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class BootBomTest {

    private final BootBom bom = BootBom.bundled();

    @Test
    void knowsTheVersionPropertiesOfTheBom() {
        assertThat(bom.managesProperty("junit-jupiter.version")).isTrue();
        assertThat(bom.managesProperty("netty.version")).isTrue();
        assertThat(bom.managesProperty("kotlin.version")).isTrue();
        assertThat(bom.managesProperty("openapi-generator.version")).isFalse();
        assertThat(bom.managesProperty("java.version")).isFalse();
    }

    @Test
    void knowsManagedArtifactsDirectlyAndThroughImportedBoms() {
        assertThat(bom.managesArtifact("org.springframework.boot", "spring-boot")).isTrue();
        assertThat(bom.managesArtifact("io.netty", "netty-handler")).isTrue();
        assertThat(bom.managesArtifact("com.fasterxml.jackson.core", "jackson-databind")).isTrue();
        assertThat(bom.managesArtifact("org.junit.jupiter", "junit-jupiter-api")).isTrue();
        assertThat(bom.managesArtifact("org.junit", "junit-bom")).isTrue();
        assertThat(bom.managesArtifact("org.openapitools", "jackson-databind-nullable")).isFalse();
        assertThat(bom.managesArtifact("io.nettyx", "anything")).isFalse();
    }

    @Test
    void readsOnlyItsOwnFormat() {
        BootBom small = BootBom.parse("""
                # comment
                [properties]
                a.version

                [managed]
                g:a

                [imported-boms]
                org.example:example-bom
                """);
        assertThat(small.managesProperty("a.version")).isTrue();
        assertThat(small.managesArtifact("g", "a")).isTrue();
        assertThat(small.managesArtifact("org.example.sub", "x")).isTrue();
        assertThatThrownBy(() -> BootBom.parse("stray\n")).hasMessage("Line outside a section: stray");
    }
}
