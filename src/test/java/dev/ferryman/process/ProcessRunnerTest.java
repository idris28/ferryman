package dev.ferryman.process;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ProcessRunnerTest {

    @TempDir
    Path tempDir;

    @Test
    void capturesExitCodeAndBothStreams() {
        ProcessResult result = ProcessRunner.run(
                List.of("sh", "-c", "echo out; echo err >&2; exit 3"), Duration.ofSeconds(10));

        assertThat(result.exitCode()).isEqualTo(3);
        assertThat(result.stdout()).isEqualTo("out\n");
        assertThat(result.stderr()).isEqualTo("err\n");
        assertThat(result.timedOut()).isFalse();
        assertThat(result.succeeded()).isFalse();
    }

    @Test
    void runsInTheGivenFolder() throws Exception {
        ProcessResult result = ProcessRunner.run(List.of("pwd", "-P"), tempDir, null, Duration.ofSeconds(10), () -> {});

        assertThat(Path.of(result.stdout().strip())).isEqualTo(tempDir.toRealPath());
    }

    @Test
    void writesStdin() {
        ProcessResult result = ProcessRunner.run(
                List.of("cat"), null, "hello".getBytes(StandardCharsets.UTF_8), Duration.ofSeconds(10), () -> {});

        assertThat(result.stdout()).isEqualTo("hello");
    }

    @Test
    void callsOnTimeoutAndStopsTheProcess() {
        AtomicInteger calls = new AtomicInteger();
        Path pidFile = tempDir.resolve("pid");

        ProcessResult result = ProcessRunner.run(
                List.of("sh", "-c", "echo started; echo $$ > '" + pidFile + "'; exec sleep 30"),
                null,
                null,
                Duration.ofMillis(500),
                () -> {
                    calls.incrementAndGet();
                    // Like docker kill, the timeout action stops the process from the outside.
                    ProcessRunner.run(List.of("sh", "-c", "kill \"$(cat '" + pidFile + "')\""), Duration.ofSeconds(5));
                });

        assertThat(result.timedOut()).isTrue();
        assertThat(result.stdout()).isEqualTo("started\n");
        assertThat(calls).hasValue(1);
        assertThat(result.duration()).isLessThan(Duration.ofSeconds(20));
    }

    @Test
    void reportsAProgramThatCannotStart() {
        assertThatThrownBy(() -> ProcessRunner.run(List.of(tempDir.resolve("missing").toString()), Duration.ofSeconds(5)))
                .isInstanceOf(ProcessException.class)
                .hasMessageContaining("Could not start");
    }
}
