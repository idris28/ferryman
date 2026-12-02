package dev.ferryman.fix;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.ferryman.git.GitRepository;
import dev.ferryman.git.TestRepos;
import dev.ferryman.runstore.Attempt.Outcome;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** FixTarget and Verification. */
class FixTargetAndVerificationTest {

    @TempDir
    Path tempDir;

    @Test
    void projectIsTheRootOrASubfolder() throws IOException {
        GitRepository repo = GitRepository.open(TestRepos.create(tempDir.resolve("repo")));

        assertThat(new FixTarget(repo, "", List.of()).project()).isEqualTo(repo.root());
        assertThat(new FixTarget(repo, "services/api", List.of()).project()).isEqualTo(repo.root().resolve("services/api"));
        assertThatThrownBy(() -> new FixTarget(repo, "../other", List.of())).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new FixTarget(repo, "/abs", List.of())).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void onlyKeptCountsAsKept() {
        assertThat(new Verification(Outcome.KEPT, "", Optional.empty(), Optional.of("abc")).kept()).isTrue();
        assertThat(Verification.rejected(Outcome.APPLY_FAILED, "patch failed").kept()).isFalse();
        assertThat(Verification.rejected(Outcome.APPLY_FAILED, "patch failed").after()).isEmpty();
    }

    @Test
    void detailCanBeExtendedKeepingTheRest() {
        Verification kept = new Verification(Outcome.KEPT, "build is green", Optional.empty(), Optional.of("abc"));

        Verification noted = kept.withDetail("build is green; formatter failed (exit 1)");

        assertThat(noted.detail()).isEqualTo("build is green; formatter failed (exit 1)");
        assertThat(noted.commit()).contains("abc");
        assertThat(noted.outcome()).isEqualTo(Outcome.KEPT);
    }
}
