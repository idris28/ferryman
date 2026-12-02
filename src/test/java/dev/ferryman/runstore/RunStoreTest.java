package dev.ferryman.runstore;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.ferryman.runstore.Attempt.Outcome;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class RunStoreTest {

    private static final String KEY = "COMPILE|src/main/java/demo/JacksonConfig.java|class X|cannot find symbol";

    @TempDir
    Path root;

    private RunStore store;

    @BeforeEach
    void createStore() {
        store = RunStore.create(root, Clock.fixed(Instant.parse("2026-12-02T11:30:00Z"), ZoneOffset.UTC));
    }

    private Attempt attempt(int number, String step, String key, Outcome outcome) {
        return new Attempt(
                store.runId(), number, step, key, "JACKSON_3", List.of("src/main/java/demo/JacksonConfig.java"),
                "--- a/x\n+++ b/x\n", "moved import", outcome, "", "claude-opus-5-5", 6000, 2000,
                new BigDecimal("0.064"), store.now());
    }

    @Test
    void createsAFolderPerRun() {
        assertThat(store.runId()).matches("20261202-113000-[0-9a-f]{4}");
        assertThat(store.dir()).isDirectory().isEqualTo(root.resolve(store.runId()));
        assertThat(store.now()).isEqualTo("2026-12-02T11:30:00Z");
    }

    @Test
    void appendsOneJsonLinePerAttemptAndReadsThemBack() throws IOException {
        Attempt first = attempt(1, Attempt.CLASSIFY, KEY, Outcome.CLASSIFIED);
        Attempt second = attempt(2, Attempt.FIX, KEY, Outcome.NEW_ERRORS);

        store.record(first);
        store.record(second);

        List<String> lines = Files.readAllLines(store.dir().resolve(RunStore.ATTEMPTS_FILE));
        assertThat(lines).hasSize(2);
        assertThat(lines.get(1))
                .startsWith("{\"runId\":\"" + store.runId() + "\",\"number\":2,\"step\":\"fix\"")
                .contains("\"outcome\":\"NEW_ERRORS\"")
                .contains("\"costUsd\":0.064");
        assertThat(store.attempts()).containsExactly(first, second);
    }

    @Test
    void returnsOnlyFailedFixesForTheGivenError() {
        store.record(attempt(1, Attempt.CLASSIFY, KEY, Outcome.CLASSIFIED));
        store.record(attempt(2, Attempt.FIX, KEY, Outcome.APPLY_FAILED));
        store.record(attempt(3, Attempt.FIX, "OTHER|x|y|z", Outcome.NOT_IMPROVED));
        store.record(attempt(4, Attempt.FIX, KEY, Outcome.NEW_ERRORS));
        store.record(attempt(5, Attempt.FIX, KEY, Outcome.KEPT));

        assertThat(store.failedFixesFor(KEY)).extracting(Attempt::number).containsExactly(2, 4);
    }

    @Test
    void anEmptyRunHasNoAttempts() {
        assertThat(store.attempts()).isEmpty();
    }

    @Test
    void refusesAttemptsOfAnotherRun() {
        Attempt foreign = new Attempt("other", 1, Attempt.FIX, KEY, "", List.of(), "", "", Outcome.NO_PATCH, "",
                "m", 0, 0, BigDecimal.ZERO, "t");

        assertThatThrownBy(() -> store.record(foreign)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void defaultRootIsInTheHomeFolder() {
        assertThat(RunStore.defaultRoot().toString()).endsWith("/.ferryman/runs");
    }

    @Test
    void opensARecordedRunFolder() throws Exception {
        Path recorded = Path.of(getClass().getResource("/runs/security7/attempts.jsonl").toURI()).getParent();

        RunStore opened = RunStore.open(recorded);

        assertThat(opened.runId()).isEqualTo("security7");
        assertThat(opened.attempts()).hasSize(6).allSatisfy(attempt -> assertThat(attempt.runId())
                .isEqualTo("20261202-164324-b2aa"));
        assertThatThrownBy(() -> RunStore.open(root.resolve("missing"))).isInstanceOf(IllegalArgumentException.class);
    }
}
