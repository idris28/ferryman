package dev.ferryman.runstore;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.json.JsonMapper;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.HexFormat;
import java.util.List;
import java.util.Objects;

/**
 * Where one run's attempts are kept: {@code <root>/<run-id>/attempts.jsonl}, one JSON object per line,
 * appended as they happen so a crashed run still has its history.
 */
public final class RunStore {

    static final String ATTEMPTS_FILE = "attempts.jsonl";

    private static final DateTimeFormatter RUN_ID_TIME =
            DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss").withZone(ZoneOffset.UTC);

    private final ObjectMapper json = JsonMapper.builder()
            .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
            .build();
    private final String runId;
    private final Path dir;
    private final Clock clock;

    private RunStore(String runId, Path dir, Clock clock) {
        this.runId = runId;
        this.dir = dir;
        this.clock = clock;
    }

    /** {@code ~/.ferryman/runs} */
    public static Path defaultRoot() {
        return Path.of(System.getProperty("user.home"), ".ferryman", "runs");
    }

    /** Starts a new run under {@code root}. */
    public static RunStore create(Path root) {
        return create(root, Clock.systemUTC());
    }

    static RunStore create(Path root, Clock clock) {
        byte[] random = new byte[2];
        new SecureRandom().nextBytes(random);
        String runId = RUN_ID_TIME.format(clock.instant()) + "-" + HexFormat.of().formatHex(random);
        Path dir = root.resolve(runId);
        try {
            Files.createDirectories(dir);
        } catch (IOException e) {
            throw new UncheckedIOException("Could not create run folder " + dir, e);
        }
        return new RunStore(runId, dir, clock);
    }

    /** An existing run folder, e.g. to read its attempts for the report. Its name is the run id. */
    public static RunStore open(Path dir) {
        if (!Files.isDirectory(dir)) {
            throw new IllegalArgumentException("No run folder at " + dir);
        }
        return new RunStore(dir.getFileName().toString(), dir, Clock.systemUTC());
    }

    public String runId() {
        return runId;
    }

    public Path dir() {
        return dir;
    }

    /** The current time, for {@link Attempt#timestamp()}. */
    public String now() {
        return clock.instant().toString();
    }

    public void record(Attempt attempt) {
        Objects.requireNonNull(attempt, "attempt");
        if (!attempt.runId().equals(runId)) {
            throw new IllegalArgumentException("Attempt belongs to run " + attempt.runId() + ", not " + runId);
        }
        try {
            Files.writeString(
                    dir.resolve(ATTEMPTS_FILE),
                    json.writeValueAsString(attempt) + "\n",
                    StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE,
                    StandardOpenOption.APPEND);
        } catch (IOException e) {
            throw new UncheckedIOException("Could not write to the run store", e);
        }
    }

    public List<Attempt> attempts() {
        Path file = dir.resolve(ATTEMPTS_FILE);
        if (!Files.exists(file)) {
            return List.of();
        }
        try {
            return Files.readAllLines(file, StandardCharsets.UTF_8).stream()
                    .filter(line -> !line.isBlank())
                    .map(this::read)
                    .toList();
        } catch (IOException e) {
            throw new UncheckedIOException("Could not read the run store", e);
        }
    }

    /** Fix attempts for this error that were not kept, oldest first. */
    public List<Attempt> failedFixesFor(String errorKey) {
        return attempts().stream()
                .filter(Attempt::failedFix)
                .filter(attempt -> attempt.errorKey().equals(errorKey))
                .toList();
    }

    private Attempt read(String line) {
        try {
            return json.readValue(line, Attempt.class);
        } catch (JsonProcessingException e) {
            throw new UncheckedIOException("Unreadable line in " + dir.resolve(ATTEMPTS_FILE), e);
        }
    }
}
