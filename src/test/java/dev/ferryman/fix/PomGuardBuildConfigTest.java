package dev.ferryman.fix;

import static org.assertj.core.api.Assertions.assertThat;

import dev.ferryman.fix.PomGuard.Violation;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * BUILD_CONFIG's pom.xml edits, on the real pom of the build-config fixture after the recipe
 * ({@code poms/build-config-after-recipe.xml}): the two edits that made it green in the sandbox are allowed, other
 * build changes are not, and other classes still may not make them.
 */
class PomGuardBuildConfigTest {

    private static final String FLAGS = "<useJackson3>true</useJackson3>";
    private static final String JUNIT_PIN = "        <junit-jupiter.version>5.12.2</junit-jupiter.version>\n";

    private final PomGuard guard = new PomGuard();
    private final EditPolicy strict = new EditPolicy(false);
    private final FailureClasses classes = FailureClasses.bundled();
    private String pom;

    @BeforeEach
    void readPom() throws IOException {
        pom = Files.readString(Path.of("src/test/resources/poms/build-config-after-recipe.xml"));
    }

    private Optional<Violation> check(String after, String failureClass) {
        return check(pom, after, failureClass);
    }

    private Optional<Violation> check(String before, String after, String failureClass) {
        return guard.check("pom.xml", before, after, strict, classes.get(failureClass).orElseThrow());
    }

    private String withOption(String base, String option) {
        return base.replace(FLAGS, FLAGS + "\n                                " + option);
    }

    @Test
    void theTwoEditsThatMadeTheFixtureGreenAreAllowed() {
        assertThat(pom).contains(FLAGS).contains(JUNIT_PIN);
        String fixed = withOption(pom, "<useJakartaEe>true</useJakartaEe>").replace(JUNIT_PIN, "");

        assertThat(check(fixed, "BUILD_CONFIG")).isEmpty();
        assertThat(check(withOption(pom, "<useJakartaEe>true</useJakartaEe>"), "BUILD_CONFIG")).isEmpty();
        assertThat(check(withOption(pom, "<useSpringBoot3>true</useSpringBoot3>"), "BUILD_CONFIG")).isEmpty();
        assertThat(check(pom.replace(JUNIT_PIN, ""), "BUILD_CONFIG")).isEmpty();
    }

    @Test
    void otherClassesMayNotMakeThem() {
        String jakarta = withOption(pom, "<useJakartaEe>true</useJakartaEe>");
        for (String other : new String[] {"UNKNOWN", "DEPENDENCY_VERSION", "JACKSON_3"}) {
            assertThat(check(jakarta, other)).as(other).get().extracting(Violation::reason).asString()
                    .contains("changes the build outside <dependencies>");
            assertThat(check(pom.replace(JUNIT_PIN, ""), other)).as(other).get().extracting(Violation::reason)
                    .asString().contains("changes property junit-jupiter.version");
        }
    }

    @Test
    void theOpenApiFlagsMayOnlyBeSetToTrue() {
        assertThat(check(withOption(pom, "<useJakartaEe>false</useJakartaEe>"), "BUILD_CONFIG")).get()
                .extracting(Violation::reason).asString()
                .contains("sets useJakartaEe to false; BUILD_CONFIG may only set it to true");
        String jakarta = withOption(pom, "<useJakartaEe>true</useJakartaEe>");
        assertThat(check(jakarta, pom, "BUILD_CONFIG")).get().extracting(Violation::reason).asString()
                .contains("removes useJakartaEe");
        assertThat(check(withOption(pom, "<useBeanValidation>false</useBeanValidation>"), "BUILD_CONFIG")).get()
                .extracting(Violation::reason).asString()
                .contains("BUILD_CONFIG may only set useJakartaEe/useSpringBoot3");
        assertThat(check(pom.replace(FLAGS, ""), "BUILD_CONFIG")).isPresent();
        assertThat(check(pom.replace("<generatorName>spring</generatorName>",
                "<generatorName>java</generatorName>"), "BUILD_CONFIG")).isPresent();
    }

    @Test
    void aPinMayOnlyBeRemovedWhenTheBootBomManagesIt() {
        assertThat(check(pom.replace("        <openapi-generator.version>7.16.0</openapi-generator.version>\n", ""),
                "BUILD_CONFIG")).isPresent();
        assertThat(check(pom.replace("5.12.2", "6.0.1"), "BUILD_CONFIG")).get().extracting(Violation::reason)
                .asString().contains("changes property junit-jupiter.version");
        assertThat(check(pom.replace("<java.version>21</java.version>", ""), "BUILD_CONFIG")).isPresent();
    }

    @Test
    void aDependencyVersionMayBeRemovedOnlyForArtifactsTheBomManages() {
        String netty = addDependency(pom, "io.netty", "netty-handler", "<version>4.1.118.Final</version>");
        String library = addDependency(pom, "com.example", "library", "<version>1.0</version>");

        assertThat(check(netty, netty.replace("<version>4.1.118.Final</version>", ""), "BUILD_CONFIG")).isEmpty();
        assertThat(check(library, library.replace("<version>1.0</version>", ""), "BUILD_CONFIG")).isPresent();
        assertThat(check(netty, netty.replace("4.1.118.Final", "4.2.9.Final"), "BUILD_CONFIG")).isPresent();
    }

    @Test
    void kotlinAndJaxbPluginVersionsMayChangeButNothingElseInThePlugin() {
        String kotlin = pom.replace("<java.version>21</java.version>",
                        "<java.version>21</java.version>\n        <kotlin.version>1.9.25</kotlin.version>"
                                + "\n        <jaxb2.plugin.version>2.5.0</jaxb2.plugin.version>")
                .replace("<plugins>", """
                        <plugins>
                                    <plugin>
                                        <groupId>org.jetbrains.kotlin</groupId>
                                        <artifactId>kotlin-maven-plugin</artifactId>
                                        <version>${kotlin.version}</version>
                                    </plugin>
                                    <plugin>
                                        <groupId>org.codehaus.mojo</groupId>
                                        <artifactId>jaxb2-maven-plugin</artifactId>
                                        <version>${jaxb2.plugin.version}</version>
                                    </plugin>
                                    <plugin>
                                        <groupId>org.apache.maven.plugins</groupId>
                                        <artifactId>maven-compiler-plugin</artifactId>
                                        <version>3.13.0</version>
                                    </plugin>""");

        assertThat(check(kotlin, kotlin.replace("1.9.25", "2.4.21"), "BUILD_CONFIG")).isEmpty();
        assertThat(check(kotlin, kotlin.replace("<kotlin.version>1.9.25</kotlin.version>", ""), "BUILD_CONFIG"))
                .isEmpty();
        assertThat(check(kotlin, kotlin.replace("2.5.0", "3.3.0"), "BUILD_CONFIG")).isEmpty();
        assertThat(check(kotlin, kotlin.replace("${jaxb2.plugin.version}", "3.3.0"), "BUILD_CONFIG")).isEmpty();
        assertThat(check(kotlin, kotlin.replace("<version>3.13.0</version>", "<version>3.14.1</version>"),
                "BUILD_CONFIG")).isPresent();
        assertThat(check(kotlin, kotlin.replace("<version>${kotlin.version}</version>",
                "<version>${kotlin.version}</version>\n<configuration><args><arg>-Xjsr305=strict</arg></args>"
                        + "</configuration>"), "BUILD_CONFIG")).isPresent();
        assertThat(check(kotlin, kotlin.replace("1.9.25", "2.4.21"), "UNKNOWN")).isPresent();
    }

    @Test
    void neverAllowsSkippingTestsOrChangingTheParent() {
        assertThat(check(withOption(pom, "<useJakartaEe>true</useJakartaEe>").replace("<java.version>21</java.version>",
                "<java.version>21</java.version>\n        <skipTests>true</skipTests>"), "BUILD_CONFIG")).get()
                .extracting(Violation::reason).asString().contains("skips tests");
        assertThat(check(pom.replace("<version>4.2.0</version>", "<version>3.5.6</version>"), "BUILD_CONFIG"))
                .get().extracting(Violation::reason).asString().contains("changes the <parent>");
    }

    /** The real promregator pom after the recipe: one combined {@code <arg>} that Kotlin 2.4.21 rejects. */
    private static final String COMBINED = "<arg>-Xjsr305=strict -Xopt-in=kotlin.RequiresOptIn</arg>";

    private static String promregator() throws IOException {
        return Files.readString(Path.of("src/test/resources/poms/promregator-after-recipe.xml"));
    }

    private Optional<Violation> split(String replacement, String failureClass) throws IOException {
        String before = promregator();
        assertThat(before).contains(COMBINED);
        return check(before, before.replace(COMBINED, replacement), failureClass);
    }

    @Test
    void aCombinedKotlinArgMayBeSplitIntoTheSameFlagsInTheSameOrder() throws IOException {
        assertThat(split("<arg>-Xjsr305=strict</arg>\n<arg>-Xopt-in=kotlin.RequiresOptIn</arg>", "BUILD_CONFIG"))
                .isEmpty();
        assertThat(split("<arg>-Xjsr305=strict</arg>   <arg>  -Xopt-in=kotlin.RequiresOptIn </arg>", "BUILD_CONFIG"))
                .isEmpty();
    }

    @Test
    void anythingElseInTheKotlinArgsStillNeedsTheFlag() throws IOException {
        String flags = "changes the kotlin-maven-plugin compiler flags";
        assertThat(split("<arg>-Xjsr305=strict</arg>\n<arg>-opt-in=kotlin.RequiresOptIn</arg>", "BUILD_CONFIG"))
                .get().extracting(Violation::reason).asString().contains(flags);
        assertThat(split("<arg>-Xopt-in=kotlin.RequiresOptIn</arg>\n<arg>-Xjsr305=strict</arg>", "BUILD_CONFIG"))
                .get().extracting(Violation::reason).asString().contains(flags);
        assertThat(split("<arg>-Xjsr305=strict</arg>", "BUILD_CONFIG"))
                .get().extracting(Violation::reason).asString().contains(flags);
        assertThat(split("<arg>-Xjsr305=strict</arg>\n<arg>-Xopt-in=kotlin.RequiresOptIn</arg>\n<arg>-nowarn</arg>",
                "BUILD_CONFIG")).get().extracting(Violation::reason).asString().contains(flags);
        assertThat(split("<arg>-Xjsr305=strict</arg>\n<arg>-Xopt-in=kotlin.RequiresOptIn</arg>\n<jvmTarget>21</jvmTarget>",
                "BUILD_CONFIG")).get().extracting(Violation::reason).asString()
                .contains("changes the build outside <dependencies>");
    }

    @Test
    void theSplitMustNotComeWithOtherBuildChanges() throws IOException {
        String before = promregator();
        String after = before.replace(COMBINED, "<arg>-Xjsr305=strict</arg>\n<arg>-Xopt-in=kotlin.RequiresOptIn</arg>")
                .replace("<plugin>spring</plugin>", "<plugin>spring</plugin>\n<plugin>jpa</plugin>");

        assertThat(check(before, after, "BUILD_CONFIG")).get().extracting(Violation::reason).asString()
                .contains("changes the build outside <dependencies>");
    }

    @Test
    void theKotlinFixturesArgMayBeSplitToo() throws IOException {
        String before = Files.readString(Path.of("src/test/resources/poms/kotlin-app-after-recipe.xml"));
        String after = before.replace(COMBINED, "<arg>-Xjsr305=strict</arg>\n<arg>-Xopt-in=kotlin.RequiresOptIn</arg>");

        assertThat(after).isNotEqualTo(before);
        assertThat(check(before, after, "BUILD_CONFIG")).isEmpty();
    }

    @Test
    void otherClassesMayNotSplitIt() throws IOException {
        for (String other : new String[] {"UNKNOWN", "DEPENDENCY_VERSION"}) {
            assertThat(split("<arg>-Xjsr305=strict</arg>\n<arg>-Xopt-in=kotlin.RequiresOptIn</arg>", other)).as(other)
                    .get().extracting(Violation::reason).asString().contains("changes the build outside <dependencies>");
        }
    }

    private static String addDependency(String base, String groupId, String artifactId, String version) {
        return base.replace("<dependencies>", "<dependencies>\n        <dependency><groupId>" + groupId
                + "</groupId><artifactId>" + artifactId + "</artifactId>" + version + "</dependency>");
    }
}
