package dev.ferryman.bench;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class AppListTest {

    private static final String SHA = "0123456789abcdef0123456789abcdef01234567";
    private static final String SHA2 = "89abcdef0123456789abcdef0123456789abcdef";

    @TempDir
    Path tempDir;

    private Path write(String yaml) throws IOException {
        return Files.writeString(tempDir.resolve("apps.yaml"), yaml);
    }

    private static String app(String id, String extra) {
        return """
                  - id: %s
                    repo: https://github.com/example/%s
                    commit: %s
                    size: small
                    features: [web, jackson]
                    heldout: false
                %s""".formatted(id, id, SHA, extra);
    }

    @Test
    void readsEveryField() throws IOException {
        Path file = write("""
                apps:
                  - id: shop-api
                    repo: https://github.com/example/shop.git
                    commit: %s
                    module: services/api
                    size: Medium
                    features: [jackson, security, jpa]
                    upstream_boot4_commit: %s
                    heldout: true
                    notes: "Has a custom ObjectMapper"
                    exclude_tests: [DatabaseScriptsTest, "**/*ContainerIT.java"]
                """.formatted(SHA, SHA2));

        BenchApp app = AppList.read(file).apps().get(0);

        assertThat(app).isEqualTo(new BenchApp("shop-api", "https://github.com/example/shop.git", SHA, "services/api",
                BenchApp.Size.MEDIUM, List.of("jackson", "security", "jpa"), SHA2, true, "Has a custom ObjectMapper",
                List.of("DatabaseScriptsTest", "**/*ContainerIT.java")));
        assertThat(app.upstream()).contains(SHA2);
    }

    @Test
    void optionalFieldsHaveDefaults() throws IOException {
        BenchApp app = AppList.read(write("apps:\n" + app("a", ""))).apps().get(0);

        assertThat(app.module()).isEmpty();
        assertThat(app.upstream()).isEmpty();
        assertThat(app.notes()).isEmpty();
        assertThat(app.excludeTests()).isEmpty();
    }

    /** Each row: the app's fields separated by ";" (indented by the test), then the expected message. */
    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "id: Bad_Id; repo: https://github.com/e/x; commit: SHA; size: small | id must be a lowercase slug",
        "id: x; repo: https://gitlab.com/e/x; commit: SHA; size: small | repo must be https://github.com",
        "id: x; repo: file:///tmp/x; commit: SHA; size: small | repo must be https://github.com",
        "id: x; repo: https://github.com/e/x; commit: abc123; size: small | commit must be a full 40-hex SHA",
        "id: x; repo: https://github.com/e/x; commit: SHA; upstream_boot4_commit: SHA; size: small | must differ from commit",
        "id: x; repo: https://github.com/e/x; commit: SHA; size: small; module: ../other | module must be a path inside",
        "id: x; repo: https://github.com/e/x; commit: SHA | size must be small, medium or large",
        "id: x; repo: https://github.com/e/x; commit: SHA; size: small; features: [Web App] | feature 'Web App'",
        "id: x; repo: https://github.com/e/x; commit: SHA; size: small; exclude_tests: ['A Test'] | exclude_tests: Not a test class"
    })
    void namesTheAppAndTheWrongField(String fields, String message) throws IOException {
        String[] lines = fields.replace("SHA", SHA).split(";\\s*");
        StringBuilder yaml = new StringBuilder("apps:\n  - ").append(lines[0]).append("\n");
        for (int i = 1; i < lines.length; i++) {
            yaml.append("    ").append(lines[i]).append("\n");
        }
        Path file = write(yaml.toString());

        assertThatThrownBy(() -> AppList.read(file))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageStartingWith("apps.yaml, app 1")
                .hasMessageContaining(message);
    }

    @Test
    void rejectsDuplicateIdsUnknownKeysAndBadSizes() throws IOException {
        assertThatThrownBy(() -> AppList.read(write("apps:\n" + app("a", "") + app("a", ""))))
                .hasMessage("apps.yaml, app 2 (a): id is used twice");
        assertThatThrownBy(() -> AppList.read(write("apps:\n" + app("a", "    heldOut: true\n"))))
                .hasMessageContaining("heldOut");
        assertThatThrownBy(() -> AppList.read(write("apps:\n" + app("a", "").replace("small", "huge"))))
                .hasMessageContaining("huge");
    }

    @Test
    void acceptsLocalRepositoriesOnlyWhenAsked() throws IOException {
        Path file = write("apps:\n" + app("a", "").replace("https://github.com/example/a", "file:///tmp/fixture"));

        assertThat(AppList.read(file, true).apps()).hasSize(1);
        assertThatThrownBy(() -> AppList.read(file, false)).hasMessageContaining("repo must be");
    }

    @Test
    void theCommittedAppListReads() {
        assertThat(AppList.read(Path.of("bench/apps.yaml")).apps()).allSatisfy(app -> assertThat(app.id()).isNotBlank());
    }

    /** The v0.2 heldout set was run once (bench/results/2026-12-07-2) and unlocked after that. */
    @Test
    void theCommittedHeldoutSetIsUsedAndUnlocked() {
        AppList list = AppList.read(Path.of("bench/apps.yaml"));

        assertThat(list.apps()).filteredOn(BenchApp::heldout).hasSize(5)
                .allSatisfy(app -> assertThat(list.locked(app)).isFalse())
                .extracting(BenchApp::set).containsOnly("v0.2");
        assertThat(list.apps()).filteredOn(app -> !app.heldout()).hasSize(20)
                .extracting(BenchApp::set).containsOnly("v0.1");
        assertThatCode(() -> list.checkUnlocked(list.apps(), true, Set.of())).doesNotThrowAnyException();
    }

    @Test
    void anEmptyFileHasNoApps() throws IOException {
        assertThat(AppList.read(write("apps: []\n")).apps()).isEmpty();
        assertThat(AppList.read(write("")).apps()).isEmpty();
    }

    @Test
    void selectsOnlyTheNamedAppsAndCanSkipHeldoutOnes() throws IOException {
        AppList list = AppList.read(write("apps:\n" + app("a", "") + app("b", "").replace("heldout: false", "heldout: true")
                + app("c", "")));

        assertThat(list.select(List.of(), false)).extracting(BenchApp::id).containsExactly("a", "b", "c");
        assertThat(list.select(List.of(), true)).extracting(BenchApp::id).containsExactly("a", "c");
        assertThat(list.select(List.of("c", "b"), false)).extracting(BenchApp::id).containsExactly("b", "c");
        assertThat(list.select(List.of("b"), true)).isEmpty();
        assertThatThrownBy(() -> list.select(List.of("zzz"), false)).hasMessage("No app 'zzz' in the app list");
    }

    @Test
    void anAppBelongsToTheFirstSetUnlessItSaysOtherwise() throws IOException {
        AppList list = AppList.read(write("apps:\n" + app("a", "") + app("b", "    set: v0.2\n")));

        assertThat(list.apps()).extracting(BenchApp::set).containsExactly("v0.1", "v0.2");
        assertThat(list.lockedSets()).isEmpty();
        assertThatThrownBy(() -> AppList.read(write("apps:\n" + app("a", "    set: next\n"))))
                .hasMessage("apps.yaml, app 1 (a): set must look like v0.2");
        assertThatThrownBy(() -> AppList.read(write("locked_sets: [soon]\napps:\n" + app("a", ""))))
                .hasMessage("apps.yaml: locked_sets: 'soon' must look like v0.2");
    }

    @Test
    void aLockedHeldoutSetMayOnlyHaveItsBaselineRun() throws IOException {
        AppList list = AppList.read(write("locked_sets: [v0.2]\napps:\n"
                + app("tuning", "    set: v0.2\n")
                + app("old-heldout", "").replace("heldout: false", "heldout: true")
                + app("new-heldout", "    set: v0.2\n").replace("heldout: false", "heldout: true")
                + app("other-heldout", "    set: v0.2\n").replace("heldout: false", "heldout: true")));
        List<BenchApp> all = list.apps();

        assertThat(all).filteredOn(list::locked).extracting(BenchApp::id).containsExactly("new-heldout", "other-heldout");
        assertThatThrownBy(() -> list.checkUnlocked(all, true, Set.of()))
                .hasMessage("Heldout set v0.2 is locked: only the baseline of new-heldout, other-heldout may run "
                        + "(--mode baseline), or leave them out with --skip-heldout. To run the heldout set once, "
                        + "when its version is finished: --unlock-heldout v0.2");
        list.checkUnlocked(all, false, Set.of());
        list.checkUnlocked(all, true, Set.of("v0.2"));
        list.checkUnlocked(list.select(List.of(), true), true, Set.of());
        list.checkUnlocked(list.select(List.of("tuning", "old-heldout"), false), true, Set.of());
    }
}
