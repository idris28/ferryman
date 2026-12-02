package dev.ferryman.report;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.ferryman.baseline.TestSummary;
import dev.ferryman.git.DiffStats.FileChange;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class RunFactsTest {

    @TempDir
    Path tempDir;

    private static RunFacts facts(String projectPath) {
        return new RunFacts("20261202-120000-abcd", projectPath, "ferryman/boot4", "3.5.6", "4.2.0",
                new TestSummary(3, 0, 0, 0), null,
                List.of(new FileChange("pom.xml", 1, 1, false)),
                List.of(new FileChange("src/main/java/demo/A.java", 2, 2, false)),
                List.of("src/main/java/demo/SecurityConfig.java"),
                "PARTIAL", "every remaining error is blocked or reported",
                List.of("TEST PlatformTest.java:14: model says a person must decide: ..."),
                List.of("TEST DbTest.java: Connection refused"), 1,
                List.of(new RecipeTestChecks.Check("src/test/java/demo/ATest.java",
                        RecipeTestChecks.Check.Status.UNCHANGED, "")));
    }

    @Test
    void roundTripsThroughRunJson() throws IOException {
        RunFacts facts = facts("");

        Path file = facts.write(tempDir);

        assertThat(file).isEqualTo(tempDir.resolve("run.json"));
        assertThat(Files.readString(file)).contains("\"fromVersion\" : \"3.5.6\"").contains("\"testsAfter\" : null");
        assertThat(RunFacts.read(tempDir)).isEqualTo(facts);
    }

    @Test
    void ignoresFieldsItDoesNotKnow() throws IOException {
        Files.writeString(tempDir.resolve("run.json"), """
                {"runId":"r","projectPath":"","branch":"b","outcome":"GREEN","stopReason":"build is green",
                 "recipeChanges":[],"formatterChanges":[],"securityFiles":[],"blocked":[],"environment":[],
                 "errorsLeft":0,"addedLater":true}
                """);

        assertThat(RunFacts.read(tempDir).fromVersion()).isNull();
        assertThat(RunFacts.read(tempDir).recipeTestChecks()).isEmpty();
    }

    @Test
    void aMissingFileSaysWhich() {
        assertThatThrownBy(() -> RunFacts.read(tempDir))
                .isInstanceOf(UncheckedIOException.class)
                .hasMessageContaining("run.json");
    }

    @Test
    void mapsProjectFilesToRepositoryFiles() {
        assertThat(facts("").inRepository("pom.xml")).isEqualTo("pom.xml");
        assertThat(facts("services/api").inRepository("pom.xml")).isEqualTo("services/api/pom.xml");
    }
}
