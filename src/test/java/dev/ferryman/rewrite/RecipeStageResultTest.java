package dev.ferryman.rewrite;

import static org.assertj.core.api.Assertions.assertThat;

import dev.ferryman.git.DiffStats;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class RecipeStageResultTest {

    @Test
    void successCarriesTheCommitAndDiff() {
        DiffStats diff = new DiffStats(List.of(new DiffStats.FileChange("pom.xml", 1, 1, false)));

        RecipeStageResult result = RecipeStageResult.success(
                Path.of("/wt"), "ferryman/boot4", "abc", Optional.of("def"), diff, List.of("done"));

        assertThat(result.succeeded()).isTrue();
        assertThat(result.commit()).contains("def");
        assertThat(result.failedStep()).isEmpty();
    }

    @Test
    void failureHasNoCommitAndKeepsTheOutput() {
        RecipeStageResult result = RecipeStageResult.failure(
                Path.of("/wt"), "ferryman/boot4", "abc", List.of(), "OpenRewrite recipe", "[ERROR] boom");

        assertThat(result.succeeded()).isFalse();
        assertThat(result.commit()).isEmpty();
        assertThat(result.diff().isEmpty()).isTrue();
        assertThat(result.failedOutput()).isEqualTo("[ERROR] boom");
    }

    @Test
    void logIsACopy() {
        List<String> log = new ArrayList<>(List.of("one"));
        RecipeStageResult result = RecipeStageResult.success(
                Path.of("/wt"), "b", "abc", Optional.empty(), new DiffStats(List.of()), log);

        log.add("two");

        assertThat(result.log()).containsExactly("one");
    }

    @Test
    void versionsAndFormatterChangesAreAddedWithoutChangingTheRest() {
        DiffStats formatted = new DiffStats(List.of(new DiffStats.FileChange("src/main/java/A.java", 2, 1, false)));
        RecipeStageResult result = RecipeStageResult.success(
                Path.of("/wt"), "b", "abc", Optional.of("def"), new DiffStats(List.of()), List.of("x"));

        RecipeStageResult full = result.withVersions(Optional.of("3.5.6"), Optional.of("4.2.0"))
                .withFormatterDiff(formatted);

        assertThat(result.fromVersion()).isEmpty();
        assertThat(result.formatterDiff().isEmpty()).isTrue();
        assertThat(full.fromVersion()).contains("3.5.6");
        assertThat(full.toVersion()).contains("4.2.0");
        assertThat(full.formatterDiff()).isEqualTo(formatted);
        assertThat(full.commit()).contains("def");
        assertThat(full.log()).containsExactly("x");
    }
}
