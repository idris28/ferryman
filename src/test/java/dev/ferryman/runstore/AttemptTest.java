package dev.ferryman.runstore;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.ferryman.runstore.Attempt.Outcome;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class AttemptTest {

    private static Attempt attempt(String step, Outcome outcome, List<String> files) {
        return new Attempt("run", 1, step, "key", "JACKSON_3", files, "", "", outcome, "", "m", 0, 0,
                BigDecimal.ZERO, "t");
    }

    @Test
    void onlyUnkeptFixesCountAsFailed() {
        assertThat(attempt(Attempt.FIX, Outcome.NEW_ERRORS, List.of()).failedFix()).isTrue();
        assertThat(attempt(Attempt.FIX, Outcome.KEPT, List.of()).failedFix()).isFalse();
        assertThat(attempt(Attempt.CLASSIFY, Outcome.CLASSIFIED, List.of()).failedFix()).isFalse();
    }

    @Test
    void copiesTheFileList() {
        List<String> files = new ArrayList<>(List.of("a"));
        Attempt attempt = attempt(Attempt.FIX, Outcome.KEPT, files);

        files.add("b");

        assertThat(attempt.filesSent()).containsExactly("a");
    }

    @Test
    void requiresAnOutcome() {
        assertThatThrownBy(() -> attempt(Attempt.FIX, null, List.of())).isInstanceOf(NullPointerException.class);
    }
}
