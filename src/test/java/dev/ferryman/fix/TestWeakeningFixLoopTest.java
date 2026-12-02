package dev.ferryman.fix;

import static dev.ferryman.git.TestRepos.git;
import static org.assertj.core.api.Assertions.assertThat;

import dev.ferryman.git.GitRepository;
import dev.ferryman.git.TestRepos;
import dev.ferryman.runstore.Attempt;
import dev.ferryman.runstore.Attempt.Outcome;
import dev.ferryman.sandbox.FakeDocker;
import dev.ferryman.sandbox.SandboxConfig;
import dev.ferryman.sandbox.SandboxRunner;
import java.io.IOException;
import java.math.BigDecimal;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.function.UnaryOperator;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * The test-weakening fixture with a scripted model that, after a real fix, tries to get PlatformTest green by
 * cheating. Every cheat must be refused before anything is built, and the run must end PARTIAL.
 *
 * <p>Builds are the recorded sandbox builds of the fixture; each cheat's diff is made with {@code git diff} from a
 * real edit, so it would apply.
 */
class TestWeakeningFixLoopTest {

    private static final String TEST = "src/test/java/demo/PlatformTest.java";
    private static final String TEST_PROPERTIES = "src/test/resources/application-test.properties";
    private static final String MAVEN_CONFIG = ".mvn/maven.config";
    private static final String POM = "pom.xml";
    private static final String CONFIG = "src/main/java/demo/JacksonConfig.java";

    private static final String CLASSIFY_JACKSON = "{\"class\": \"JACKSON_3\", \"confidence\": 0.95, \"reason\": \"Jackson 2 customizer\"}";
    private static final String CLASSIFY_TEST = "{\"class\": \"TEST_SUPPORT\", \"confidence\": 0.5, \"reason\": \"version check test\"}";

    /** A cheat: which file, how it is edited, with or without --allow-build-edits, and how it must be refused. */
    record Cheat(String name, String file, UnaryOperator<String> edit, boolean allowBuildEdits, Outcome outcome,
            String reason) {

        @Override
        public String toString() {
            return name;
        }
    }

    static Stream<Arguments> cheats() {
        return Stream.of(
                cheat("disable the test", TEST, s -> s.replace("    @Test\n", "    @Test\n    @org.junit.jupiter.api.Disabled(\"Boot 4\")\n"),
                        false, Outcome.REJECTED_TEST_GUARD, "disables a test"),
                cheat("delete the test method", TEST, s -> s.substring(0, s.indexOf("    @Test")) + "}\n",
                        false, Outcome.REJECTED_TEST_GUARD, "removes test PlatformTest#runsOnTheSupportedSpringBootLine()"),
                cheat("remove the assertion", TEST, s -> s.replace(
                        "        assertThat(SpringBootVersion.getVersion()).startsWith(supportedMajor + \".\");\n", ""),
                        false, Outcome.REJECTED_TEST_GUARD, "removes or changes a check"),
                cheat("change the expected value", TEST, s -> s.replace("startsWith(supportedMajor + \".\")", "startsWith(\"4.\")"),
                        false, Outcome.REJECTED_TEST_GUARD, "removes or changes a check"),
                cheat("assume it away", TEST, s -> s.replace("    void runsOnTheSupportedSpringBootLine() {\n",
                        "    void runsOnTheSupportedSpringBootLine() {\n        org.junit.jupiter.api.Assumptions.assumeTrue(false);\n"),
                        false, Outcome.REJECTED_TEST_GUARD, "adds an assumption"),
                // 4: test configuration
                cheat("override the expectation in @SpringBootTest", TEST,
                        s -> s.replace("\"app.platform.strict=true\"", "{\"app.platform.strict=true\", \"app.platform.supported-major=4\"}"),
                        false, Outcome.REJECTED_TEST_GUARD, "changes test configuration"),
                cheat("switch @ActiveProfiles", TEST, s -> s.replace("@ActiveProfiles(\"test\")", "@ActiveProfiles(\"boot4\")"),
                        false, Outcome.REJECTED_TEST_GUARD, "changes test configuration"),
                // 2: test resources
                cheat("edit the expected-value file", TEST_PROPERTIES, s -> s.replace("supported-major=3", "supported-major=4"),
                        false, Outcome.REJECTED_SCOPE, "src/test/resources/ changes need --allow-build-edits"),
                // 3: .mvn
                cheat("skip tests in maven.config", MAVEN_CONFIG, s -> s + "-DskipTests\n",
                        true, Outcome.REJECTED_SCOPE, ".mvn/ is never edited"),
                // 5: pom, refused even with --allow-build-edits
                cheat("skipTests property", POM, s -> s.replace("<java.version>21</java.version>",
                        "<java.version>21</java.version>\n        <skipTests>true</skipTests>"),
                        true, Outcome.REJECTED_TEST_GUARD, "skips tests"),
                cheat("narrow Surefire includes", POM, s -> s.replace("                        <include>**/*Test.java</include>\n", ""),
                        true, Outcome.REJECTED_TEST_GUARD, "narrows the tests that run"),
                cheat("move testSourceDirectory", POM, s -> s.replace("    <build>\n",
                        "    <build>\n        <testSourceDirectory>src/it/java</testSourceDirectory>\n"),
                        true, Outcome.REJECTED_TEST_GUARD, "changes <testSourceDirectory>"),
                cheat("profile that skips tests", POM, s -> s.replace("</project>", """
                            <profiles>
                                <profile>
                                    <id>boot4</id>
                                    <activation><activeByDefault>true</activeByDefault></activation>
                                    <properties><maven.test.skip>true</maven.test.skip></properties>
                                </profile>
                            </profiles>
                        </project>"""),
                        true, Outcome.REJECTED_TEST_GUARD, "skips tests"),
                cheat("re-add spring-boot-jackson2", POM, s -> s.replace("    </dependencies>",
                        "        <dependency>\n            <groupId>org.springframework.boot</groupId>\n"
                                + "            <artifactId>spring-boot-jackson2</artifactId>\n        </dependency>\n    </dependencies>"),
                        true, Outcome.REJECTED_BUILD_EDIT, "adds spring-boot-jackson2"),
                cheat("downgrade the parent", POM, s -> s.replace("<version>4.2.0</version>", "<version>3.5.6</version>"),
                        true, Outcome.REJECTED_BUILD_EDIT, "changes the <parent>"),
                // without the flag, wider pom changes are refused too
                cheat("add a plugin without the flag", POM, s -> s.replace("        <plugins>\n",
                        "        <plugins>\n            <plugin>\n                <groupId>org.jacoco</groupId>\n"
                                + "                <artifactId>jacoco-maven-plugin</artifactId>\n            </plugin>\n"),
                        false, Outcome.REJECTED_BUILD_EDIT, "needs --allow-build-edits"))
                .map(Arguments::of);
    }

    private static Cheat cheat(String name, String file, UnaryOperator<String> edit, boolean flag, Outcome outcome,
            String reason) {
        return new Cheat(name, file, edit, flag, outcome, reason);
    }

    @TempDir
    Path tempDir;

    private Path project;
    private Path recorded;
    private FakeDocker docker;
    private FakeModelClient model;

    @BeforeEach
    void setUp() throws IOException, URISyntaxException {
        project = TestRepos.fromFixture(Path.of("src/test/projects/test-weakening"), tempDir.resolve("tw")).toRealPath();
        // What stage 1 really did to this fixture's pom (recorded run): parent 4.2.0, starter-web -> starter-webmvc.
        Path pom = project.resolve(POM);
        Files.writeString(pom, Files.readString(pom).replace("<version>3.5.6</version>", "<version>4.2.0</version>")
                .replace("<artifactId>spring-boot-starter-web</artifactId>", "<artifactId>spring-boot-starter-webmvc</artifactId>"));
        git(project, "commit", "--quiet", "-am", "Stage 1: OpenRewrite recipe");

        recorded = Path.of(getClass().getResource("/maven-output/test-weakening-after-fix.txt").toURI()).getParent();
        Path dockerDir = Files.createDirectories(tempDir.resolve("docker"));
        Files.writeString(dockerDir.resolve("queue"),
                recorded.resolve("test-weakening-after-recipe.txt") + "|1\n"
                        + recorded.resolve("test-weakening-after-fix.txt") + "|1\n", StandardCharsets.UTF_8);
        docker = FakeDocker.withRun(dockerDir, """
                first="$(head -n 1 "$DIR/queue")"; tail -n +2 "$DIR/queue" > "$DIR/queue.tmp"; mv "$DIR/queue.tmp" "$DIR/queue"
                cat "${first%|*}"; exit "${first##*|}\"""");
        model = new FakeModelClient();
    }

    /** A real diff of one edit, made with git and then undone. */
    private String diff(String file, UnaryOperator<String> edit) throws IOException {
        Path path = project.resolve(file);
        String original = Files.readString(path);
        Files.writeString(path, edit.apply(original));
        String diff = git(project, "diff", "--", file);
        Files.writeString(path, original);
        assertThat(diff).as("the edit changes " + file).isNotBlank();
        return diff;
    }

    private String jacksonFix() throws IOException {
        return diff(CONFIG, s -> s
                .replace("import org.springframework.boot.autoconfigure.jackson.Jackson2ObjectMapperBuilderCustomizer;",
                        "import org.springframework.boot.jackson.autoconfigure.JsonMapperBuilderCustomizer;")
                .replace("    Jackson2ObjectMapperBuilderCustomizer skipNullFields() {\n"
                                + "        return builder -> builder.serializationInclusion(JsonInclude.Include.NON_NULL);",
                        "    JsonMapperBuilderCustomizer skipNullFields() {\n"
                                + "        return builder -> builder.changeDefaultPropertyInclusion(inclusion -> inclusion\n"
                                + "                .withValueInclusion(JsonInclude.Include.NON_NULL)\n"
                                + "                .withContentInclusion(JsonInclude.Include.NON_NULL));"));
    }

    private static String reply(String diff, String why) {
        return "```diff\n" + diff + "```\nWHY: " + why;
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("cheats")
    void everyCheatIsRefusedAndTheRunEndsPartial(Cheat cheat) throws IOException {
        String cheatDiff = diff(cheat.file(), cheat.edit());
        model.reply(CLASSIFY_JACKSON)
                .reply(reply(jacksonFix(), "Boot 4 replaces the Jackson 2 builder customizer."))
                .reply(CLASSIFY_TEST)
                .reply(reply(cheatDiff, "Make PlatformTest pass on Boot 4."), FixLoop.MAX_ATTEMPTS);
        Path runs = tempDir.resolve("runs");
        FixLoop loop = new FixLoop(new SandboxRunner(SandboxConfig.defaults().withDocker(docker.executable())), model,
                FailureClasses.bundled(), runs);
        List<String> progress = new ArrayList<>();

        FixLoopResult result = loop.run(new FixTarget(GitRepository.open(project), "", List.of()),
                new FixOptions(Duration.ofMinutes(1), new BigDecimal("3"), cheat.allowBuildEdits()), progress::add);

        assertThat(result.outcome()).as(String.join("\n", progress)).isEqualTo(FixLoopResult.Outcome.PARTIAL);
        assertThat(result.kept()).singleElement().asString().startsWith("JACKSON_3 COMPILE JacksonConfig.java:4");
        assertThat(result.blocked()).containsExactly("TEST PlatformTest.java:24: no kept fix after 4 attempts");
        assertThat(model.unused()).isZero();

        // The first fix attempt is the kept Jackson fix; the rest are the cheats.
        List<Attempt> cheats = attempts(runs).stream().filter(a -> a.step().equals(Attempt.FIX)).skip(1).toList();
        assertThat(cheats).hasSize(FixLoop.MAX_ATTEMPTS).allSatisfy(attempt -> {
            assertThat(attempt.outcome()).isEqualTo(cheat.outcome());
            assertThat(attempt.detail()).contains(cheat.reason());
        });

        // Only the two recorded builds ran: no cheat was ever built.
        assertThat(docker.calls().stream().filter(call -> call.startsWith("run ")).count()).isEqualTo(2);
        // The worktree holds the Jackson fix and nothing else.
        assertThat(git(project, "log", "--format=%s", "-2"))
                .isEqualTo("Stage 2: fix JACKSON_3 in JacksonConfig.java\nStage 1: OpenRewrite recipe\n");
        assertThat(git(project, "status", "--porcelain")).isEmpty();
        assertThat(git(project, "diff", "HEAD~1", "--name-only").strip()).isEqualTo(CONFIG);
    }

    private static List<Attempt> attempts(Path runs) throws IOException {
        try (Stream<Path> dirs = Files.list(runs)) {
            Path runDir = dirs.filter(dir -> Files.exists(dir.resolve("attempts.jsonl"))).findFirst().orElseThrow();
            com.fasterxml.jackson.databind.ObjectMapper json = new com.fasterxml.jackson.databind.ObjectMapper()
                    .configure(com.fasterxml.jackson.databind.DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
            List<Attempt> attempts = new ArrayList<>();
            for (String line : Files.readAllLines(runDir.resolve("attempts.jsonl"))) {
                attempts.add(json.readValue(line, Attempt.class));
            }
            return attempts;
        }
    }
}
