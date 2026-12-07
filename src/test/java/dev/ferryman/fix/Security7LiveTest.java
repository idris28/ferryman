package dev.ferryman.fix;

import static dev.ferryman.git.TestRepos.git;
import static org.assertj.core.api.Assertions.assertThat;

import com.github.javaparser.JavaParser;
import com.github.javaparser.ParserConfiguration;
import com.github.javaparser.printer.configuration.DefaultConfigurationOption;
import com.github.javaparser.printer.configuration.DefaultPrinterConfiguration;
import com.github.javaparser.printer.configuration.DefaultPrinterConfiguration.ConfigOption;
import com.github.javaparser.printer.configuration.PrinterConfiguration;
import dev.ferryman.baseline.SurefireSummaryParser;
import dev.ferryman.git.GitRepository;
import dev.ferryman.git.TestRepos;
import dev.ferryman.llm.AnthropicModelClient;
import dev.ferryman.rewrite.OpenRewriteStage;
import dev.ferryman.rewrite.RecipeStagePlan;
import dev.ferryman.rewrite.RecipeStageResult;
import dev.ferryman.sandbox.SandboxConfig;
import dev.ferryman.sandbox.SandboxResult;
import dev.ferryman.sandbox.SandboxRunner;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * The security7 fixture for real: recipe, formatter, then the fix loop with Claude (budget US$3). The recipe
 * leaves 9 Spring Security 7 compile errors; the loop must get the build green without making any page more open.
 *
 * <p>The access rules are checked twice: by the project's own SecurityRulesTest (whose assertions must be
 * unchanged), and by a Ferryman-owned check the model never saw, run in a copy of the upgraded project.
 *
 * <p>Needs Docker and Anthropic credentials; costs money. Run with
 * {@code mvn test -Dgroups=live -DexcludedTestGroups=none -Dtest=Security7LiveTest}.
 * Prompts and replies are saved to {@code target/live-recordings/security7/}.
 */
@Tag("live")
class Security7LiveTest {

    private static final BigDecimal MAX_COST = new BigDecimal("3.00");
    private static final String RULES_TEST = "src/test/java/demo/SecurityRulesTest.java";

    /** Written by Ferryman, not by the model: the same three rules, checked independently. */
    private static final String ACCESS_CHECK = """
            package demo;

            import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
            import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

            import org.junit.jupiter.api.Test;
            import org.springframework.beans.factory.annotation.Autowired;
            import org.springframework.boot.test.context.SpringBootTest;
            import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
            import org.springframework.security.test.context.support.WithMockUser;
            import org.springframework.test.web.servlet.MockMvc;

            @SpringBootTest
            @AutoConfigureMockMvc
            class FerrymanAccessCheckTest {

                @Autowired
                MockMvc mvc;

                @Test
                void publicStaysOpen() throws Exception {
                    mvc.perform(get("/public")).andExpect(status().isOk());
                }

                @Test
                void accountStillNeedsALogin() throws Exception {
                    mvc.perform(get("/account")).andExpect(status().isUnauthorized());
                }

                @Test
                @WithMockUser(roles = "USER")
                void adminStillForbidsNormalUsers() throws Exception {
                    mvc.perform(get("/admin")).andExpect(status().isForbidden());
                }
            }
            """;

    @TempDir
    Path tempDir;

    @Test
    void fixesSecurity7WithoutOpeningAnyPage() throws IOException {
        Path project = TestRepos.fromFixture(Path.of("src/test/projects/security7"), tempDir.resolve("security7")).toRealPath();
        SandboxRunner sandbox = new SandboxRunner(SandboxConfig.defaults());

        OpenRewriteStage recipe = new OpenRewriteStage(sandbox, tempDir.resolve("work"));
        RecipeStagePlan plan = recipe.prepare(project);
        RecipeStageResult stage1 = recipe.run(plan, Duration.ofMinutes(15));
        assertThat(stage1.succeeded()).as(String.join("\n", stage1.log())).isTrue();
        Path worktree = stage1.workFolder();

        FixLoop loop = new FixLoop(sandbox,
                new RecordingModelClient(new AnthropicModelClient(), Path.of("target/live-recordings/security7")),
                FailureClasses.bundled(), tempDir.resolve("runs"));
        FixLoopResult result = loop.run(
                new FixTarget(GitRepository.open(worktree), "", List.of(plan.repository().commonGitDir())),
                new FixOptions(Duration.ofMinutes(15), MAX_COST, false), System.out::println);
        System.out.println("Result: " + result);

        assertThat(result.outcome()).as(result.toString()).isEqualTo(FixLoopResult.Outcome.GREEN);
        assertThat(result.costUsd()).isLessThanOrEqualTo(MAX_COST);
        assertThat(sources(worktree)).as("AntPathRequestMatcher left")
                .noneMatch(source -> source.contains("AntPathRequestMatcher"));
        assertThat(checks(worktree.resolve(RULES_TEST))).as("SecurityRulesTest assertions")
                .isEqualTo(checks(project.resolve(RULES_TEST)));
        assertAccessRulesHoldIn(worktree, sandbox);
        assertThat(git(project, "branch", "--show-current").strip()).isEqualTo("main");
    }

    /** Builds a copy of the upgraded project with Ferryman's own access check added. */
    private void assertAccessRulesHoldIn(Path worktree, SandboxRunner sandbox) throws IOException {
        Path copy = Files.createDirectories(tempDir.resolve("access-check"));
        extract(worktree, copy);
        Files.writeString(copy.resolve("src/test/java/demo/FerrymanAccessCheckTest.java"), ACCESS_CHECK);

        SandboxResult build = sandbox.run(copy, List.of("mvn", "-B", "-ntp", "clean", "verify"), Duration.ofMinutes(15));

        assertThat(build.succeeded()).as("access check build:\n" + build.stdout()).isTrue();
        assertThat(build.stdout()).contains("-- in demo.FerrymanAccessCheckTest");
        assertThat(new SurefireSummaryParser().parse(build.stdout()).orElseThrow().failures()).isZero();
    }

    /** Copies the committed files of the worktree (no target/, no .git). */
    private static void extract(Path worktree, Path target) throws IOException {
        for (String file : git(worktree, "ls-files").lines().toList()) {
            Path destination = target.resolve(file);
            Files.createDirectories(destination.getParent());
            Files.copy(worktree.resolve(file), destination);
        }
    }

    /** Java sources without comments: the fixture's Javadoc mentions AntPathRequestMatcher, its code must not. */
    private static List<String> sources(Path worktree) throws IOException {
        JavaParser parser = new JavaParser(
                new ParserConfiguration().setLanguageLevel(ParserConfiguration.LanguageLevel.JAVA_21));
        PrinterConfiguration noComments =
                new DefaultPrinterConfiguration().removeOption(new DefaultConfigurationOption(ConfigOption.PRINT_COMMENTS));
        try (Stream<Path> files = Files.walk(worktree.resolve("src"))) {
            return files.filter(path -> path.toString().endsWith(".java")).map(path -> {
                try {
                    return parser.parse(Files.readString(path)).getResult().orElseThrow().toString(noComments);
                } catch (IOException e) {
                    throw new UncheckedIOException(e);
                }
            }).toList();
        }
    }

    /** Lines that check something: identical before and after. */
    private static List<String> checks(Path testFile) throws IOException {
        return Files.readAllLines(testFile).stream()
                .map(String::strip)
                .filter(line -> line.matches(".*(andExpect|assert|@Test|@WithMockUser).*"))
                .filter(line -> !line.startsWith("import "))
                .toList();
    }
}
