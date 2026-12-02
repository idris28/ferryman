package dev.ferryman.fix;

import static dev.ferryman.git.TestRepos.git;
import static org.assertj.core.api.Assertions.assertThat;

import dev.ferryman.errors.MavenErrorParser;
import dev.ferryman.format.ProjectFormatter;
import dev.ferryman.git.GitRepository;
import dev.ferryman.git.TestRepos;
import dev.ferryman.runstore.Attempt.Outcome;
import dev.ferryman.sandbox.FakeDocker;
import dev.ferryman.sandbox.SandboxConfig;
import dev.ferryman.sandbox.SandboxResult;
import dev.ferryman.sandbox.SandboxRunner;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * The project formatter inside the fix loop. The fake docker plays back recorded builds in order; its formatter
 * apply really edits a file (appends a comment), so what gets committed can be checked.
 */
class FormatterInFixLoopTest {

    private static final ProjectFormatter JAVAFORMAT = new ProjectFormatter(
            ProjectFormatter.Kind.SPRING_JAVAFORMAT, "io.spring.javaformat:spring-javaformat-maven-plugin");

    @TempDir
    Path tempDir;

    private Path recorded;
    private Path dockerDir;
    private FakeDocker docker;

    @BeforeEach
    void setUp() throws IOException, URISyntaxException {
        recorded = Path.of(getClass().getResource("/maven-output/formatting-apply.txt").toURI()).getParent();
        dockerDir = Files.createDirectories(tempDir.resolve("docker"));
        docker = FakeDocker.withRun(dockerDir, """
                src=""
                for a in "$@"; do
                  case "$a" in
                    type=bind,source=*,target=/work) src="${a#type=bind,source=}"; src="${src%%,target=/work}" ;;
                  esac
                done
                case "$*" in
                  *spring-javaformat-maven-plugin:apply*)
                    printf '// formatted\\n' >> "$src/$(cat "$DIR/format-file")"; cat "$DIR/apply-output"; exit 0 ;;
                esac
                first="$(head -n 1 "$DIR/queue")"; tail -n +2 "$DIR/queue" > "$DIR/queue.tmp"; mv "$DIR/queue.tmp" "$DIR/queue"
                cat "${first%|*}"; exit "${first##*|}\"""");
        Files.writeString(dockerDir.resolve("apply-output"), Files.readString(recorded.resolve("formatting-apply.txt")));
    }

    private void builds(String file, String... samplesAndExitCodes) throws IOException {
        Files.writeString(dockerDir.resolve("format-file"), file);
        StringBuilder queue = new StringBuilder();
        for (String entry : samplesAndExitCodes) {
            String[] parts = entry.split(":");
            queue.append(recorded.resolve(parts[0])).append('|').append(parts[1]).append('\n');
        }
        Files.writeString(dockerDir.resolve("queue"), queue.toString(), StandardCharsets.UTF_8);
    }

    private List<String> dockerRuns() throws IOException {
        return docker.calls().stream().filter(call -> call.startsWith("run ")).toList();
    }

    private SandboxRunner sandbox() {
        return new SandboxRunner(SandboxConfig.defaults().withDocker(docker.executable()));
    }

    @Test
    void fixesAFormattingErrorWithoutTheModel() throws IOException {
        Path project = TestRepos.fromFixture(Path.of("src/test/projects/formatting"), tempDir.resolve("fmt")).toRealPath();
        builds("src/main/java/demo/Greeter.java", "formatting-validate.txt:1", "formatting-after-apply.txt:0");
        FakeModelClient model = new FakeModelClient();
        List<String> progress = new ArrayList<>();
        FixLoop loop = new FixLoop(sandbox(), model, FailureClasses.bundled(), tempDir.resolve("runs"));

        FixLoopResult result = loop.run(new FixTarget(GitRepository.open(project), "", List.of()),
                new FixOptions(Duration.ofMinutes(1), new BigDecimal("3"), false), progress::add);

        assertThat(result.outcome()).as(String.join("\n", progress)).isEqualTo(FixLoopResult.Outcome.GREEN);
        assertThat(result.modelCalls()).isZero();
        assertThat(model.requests).isEmpty();
        assertThat(result.kept()).containsExactly("FORMATTING OTHER Greeter.java: ran the project formatter");
        assertThat(git(project, "log", "-1", "--format=%s").strip()).isEqualTo("Stage 2: project formatter");
        assertThat(git(project, "show", "--name-only", "--format=", "HEAD").strip()).isEqualTo("src/main/java/demo/Greeter.java");
        assertThat(progress).contains("Project formatter: io.spring.javaformat:spring-javaformat-maven-plugin "
                + "(runs after every patch, before the rebuild)");
        assertThat(Files.readString(result.runDir().resolve("attempts.jsonl")))
                .contains("\"step\":\"format\"").contains("\"outcome\":\"KEPT\"").contains("\"costUsd\":0");
        // build, apply, build
        assertThat(dockerRuns()).hasSize(3);
        assertThat(dockerRuns().get(1)).endsWith("spring-javaformat-maven-plugin:apply");
    }

    @Test
    void blocksAFormattingErrorTheFormatterCannotFix() throws IOException {
        Path project = TestRepos.fromFixture(Path.of("src/test/projects/formatting"), tempDir.resolve("fmt")).toRealPath();
        builds("src/main/java/demo/Greeter.java", "formatting-validate.txt:1", "formatting-validate.txt:1");
        FixLoop loop = new FixLoop(sandbox(), new FakeModelClient(), FailureClasses.bundled(), tempDir.resolve("runs"));

        FixLoopResult result = loop.run(new FixTarget(GitRepository.open(project), "", List.of()),
                new FixOptions(Duration.ofMinutes(1), new BigDecimal("3"), false), line -> {});

        assertThat(result.outcome()).isEqualTo(FixLoopResult.Outcome.BLOCKED);
        assertThat(result.blocked()).singleElement().asString()
                .startsWith("OTHER Greeter.java: the project formatter didn't fix it: no error went away");
        assertThat(result.modelCalls()).isZero();
        assertThat(git(project, "status", "--porcelain")).isEmpty();
    }

    @Test
    void formatsEveryPatchBeforeTheRebuildAndCommitsItWithThePatch() throws IOException {
        Path project = TestRepos.fromFixture(Path.of("src/test/projects/jackson3"), tempDir.resolve("j3")).toRealPath();
        builds("src/main/java/demo/Money.java", "jackson3-fixed.txt:0");
        PatchVerifier verifier = new PatchVerifier(sandbox(), new MavenErrorParser(), Optional.of(JAVAFORMAT));
        String patch = "--- a/src/main/java/demo/Money.java\n+++ b/src/main/java/demo/Money.java\n"
                + "@@ -1,1 +1,1 @@\n-package demo;\n+package demo; // patched\n";

        Verification verification = verifier.verify(new FixTarget(GitRepository.open(project), "", List.of()), patch,
                new PatchVerifier.Scope(Set.of("src/main/java/demo/Money.java"), new EditPolicy(false),
                        FailureClasses.bundled().unknown()),
                outcome("jackson3-after-recipe.txt", 1), "Stage 2: fix", Duration.ofMinutes(1));

        assertThat(verification.outcome()).isEqualTo(Outcome.KEPT);
        assertThat(Files.readString(project.resolve("src/main/java/demo/Money.java")))
                .startsWith("package demo; // patched\n").endsWith("// formatted\n");
        assertThat(git(project, "status", "--porcelain")).isEmpty();
        // apply, then the build
        assertThat(dockerRuns()).hasSize(2);
        assertThat(dockerRuns().get(0)).endsWith("spring-javaformat-maven-plugin:apply");
        assertThat(dockerRuns().get(1)).endsWith("clean verify");
    }

    @Test
    void anUnkeptPatchTakesItsFormattingWithIt() throws IOException {
        Path project = TestRepos.fromFixture(Path.of("src/test/projects/jackson3"), tempDir.resolve("j3")).toRealPath();
        String original = Files.readString(project.resolve("src/main/java/demo/Money.java"));
        builds("src/main/java/demo/Money.java", "jackson3-after-recipe.txt:1");
        PatchVerifier verifier = new PatchVerifier(sandbox(), new MavenErrorParser(), Optional.of(JAVAFORMAT));
        String patch = "--- a/src/main/java/demo/Money.java\n+++ b/src/main/java/demo/Money.java\n"
                + "@@ -1,1 +1,1 @@\n-package demo;\n+package demo; // patched\n";

        Verification verification = verifier.verify(new FixTarget(GitRepository.open(project), "", List.of()), patch,
                new PatchVerifier.Scope(Set.of("src/main/java/demo/Money.java"), new EditPolicy(false),
                        FailureClasses.bundled().unknown()),
                outcome("jackson3-after-recipe.txt", 1), "x", Duration.ofMinutes(1));

        assertThat(verification.outcome()).isEqualTo(Outcome.NOT_IMPROVED);
        assertThat(Files.readString(project.resolve("src/main/java/demo/Money.java"))).isEqualTo(original);
    }

    private static BuildOutcome outcome(String sample, int exitCode) throws IOException {
        try (InputStream in = FormatterInFixLoopTest.class.getResourceAsStream("/maven-output/" + sample)) {
            String output = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            return BuildOutcome.of(new SandboxResult(exitCode, output, "", false, Duration.ZERO), new MavenErrorParser());
        }
    }
}
