package dev.ferryman.fix;

import static org.assertj.core.api.Assertions.assertThat;

import dev.ferryman.fix.PomGuard.Violation;
import dev.ferryman.runstore.Attempt.Outcome;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Changes to the real jackson3 fixture pom. */
class PomGuardTest {

    private static final String TEST_DEPENDENCY = """
                    <dependency>
                        <groupId>org.springframework.boot</groupId>
                        <artifactId>spring-boot-starter-test</artifactId>
                        <scope>test</scope>
                    </dependency>
            """;

    private final PomGuard guard = new PomGuard();
    private final EditPolicy strict = new EditPolicy(false);
    private final EditPolicy wide = new EditPolicy(true);
    private final FailureClasses classes = FailureClasses.bundled();
    private String pom;

    @BeforeEach
    void readPom() throws IOException {
        pom = Files.readString(Path.of("src/test/projects/jackson3/pom.xml"));
    }

    private Optional<Violation> check(String before, String after, EditPolicy policy, String failureClass) {
        return guard.check("pom.xml", before, after, policy, classes.get(failureClass).orElseThrow());
    }

    private String addDependency(String base, String dependency) {
        return base.replace("    </dependencies>", dependency + "    </dependencies>");
    }

    private static String dependency(String groupId, String artifactId, String version) {
        return "        <dependency>\n            <groupId>" + groupId + "</groupId>\n            <artifactId>"
                + artifactId + "</artifactId>\n" + (version == null ? "" : "            <version>" + version + "</version>\n")
                + "        </dependency>\n";
    }

    private String addToBuild(String base, String content) {
        return base.replace("</project>", "    <build>\n" + content + "    </build>\n</project>");
    }

    private static String surefire(String configuration) {
        return "        <plugins>\n            <plugin>\n                <groupId>org.apache.maven.plugins</groupId>\n"
                + "                <artifactId>maven-surefire-plugin</artifactId>\n                <configuration>\n"
                + configuration + "                </configuration>\n            </plugin>\n        </plugins>\n";
    }

    // --- default policy

    @Test
    void allowsAddingAStarterWithoutVersion() {
        String after = addDependency(pom, dependency("org.springframework.boot", "spring-boot-starter-validation", null));

        assertThat(check(pom, after, strict, "MODULE_RELOCATION")).isEmpty();
    }

    @Test
    void refusesOtherAdditionsWithoutTheFlag() {
        assertThat(check(pom, addDependency(pom, dependency("org.springframework.boot", "spring-boot-starter-validation", "4.2.0")),
                strict, "MODULE_RELOCATION"))
                .hasValueSatisfying(v -> assertThat(v.reason()).contains("only spring-boot-starter-* dependencies without a version"));
        assertThat(check(pom, addDependency(pom, dependency("com.google.guava", "guava", "33.0.0-jre")), strict, "UNKNOWN"))
                .hasValueSatisfying(v -> assertThat(v.outcome()).isEqualTo(Outcome.REJECTED_BUILD_EDIT));
    }

    @Test
    void allowsRemovingTheJackson2ShimButNothingElse() {
        String withShim = addDependency(pom, dependency("org.springframework.boot", "spring-boot-jackson2", null));

        assertThat(check(withShim, pom, strict, "JACKSON_3")).isEmpty();
        assertThat(check(pom, pom.replace(TEST_DEPENDENCY, ""), strict, "JACKSON_3"))
                .hasValueSatisfying(v -> assertThat(v.reason()).contains("removes dependency org.springframework.boot:spring-boot-starter-test"));
    }

    @Test
    void versionChangesOnlyForDependencyVersion() {
        String before = addDependency(pom, dependency("org.springdoc", "springdoc-openapi-starter-webmvc-ui", "2.8.0"));
        String after = before.replace("<version>2.8.0</version>", "<version>3.0.0</version>");

        assertThat(check(before, after, strict, "DEPENDENCY_VERSION")).isEmpty();
        assertThat(check(before, after, strict, "JACKSON_3"))
                .hasValueSatisfying(v -> assertThat(v.reason()).contains("only DEPENDENCY_VERSION fixes may change versions"));

        String props = pom.replace("<java.version>21</java.version>", "<java.version>21</java.version>\n        <springdoc.version>2.8.0</springdoc.version>");
        assertThat(check(props, props.replace("2.8.0", "3.0.0"), strict, "DEPENDENCY_VERSION")).isEmpty();
        assertThat(check(pom, pom.replace("<java.version>21</java.version>", "<java.version>17</java.version>"), strict, "DEPENDENCY_VERSION"))
                .hasValueSatisfying(v -> assertThat(v.reason()).contains("changes property java.version"));
    }

    @Test
    void widerChangesNeedTheFlag() {
        String plugin = addToBuild(pom, "        <plugins>\n            <plugin>\n                <groupId>org.jacoco</groupId>\n"
                + "                <artifactId>jacoco-maven-plugin</artifactId>\n            </plugin>\n        </plugins>\n");

        assertThat(check(pom, plugin, strict, "UNKNOWN"))
                .hasValueSatisfying(v -> assertThat(v.reason()).contains("outside <dependencies>").contains("--allow-build-edits"));
        assertThat(check(pom, plugin, wide, "UNKNOWN")).isEmpty();
    }

    @Test
    void layoutAndCommentsDontCount() {
        String reformatted = pom.replace("    <dependencies>", "    <!-- deps -->\n    <dependencies>").replace("        <dependency>", "\t<dependency>");

        assertThat(check(pom, reformatted, strict, "UNKNOWN")).isEmpty();
    }

    // --- always refused

    @Test
    void neverChangesTheParent() {
        String downgraded = pom.replace("<version>3.5.6</version>", "<version>3.4.0</version>");

        assertThat(check(pom, downgraded, wide, "DEPENDENCY_VERSION"))
                .hasValueSatisfying(v -> assertThat(v.reason()).contains("changes the <parent>"));
    }

    @Test
    void neverAddsTheJackson2Shim() {
        String shim = addDependency(pom, dependency("org.springframework.boot", "spring-boot-jackson2", null));

        assertThat(check(pom, shim, wide, "JACKSON_3"))
                .hasValueSatisfying(v -> assertThat(v.reason()).contains("adds spring-boot-jackson2"));
    }

    @Test
    void neverSkipsTests() {
        String property = pom.replace("<java.version>21</java.version>", "<java.version>21</java.version>\n        <skipTests>true</skipTests>");
        String ignoreFailures = pom.replace("<java.version>21</java.version>",
                "<java.version>21</java.version>\n        <maven.test.failure.ignore>true</maven.test.failure.ignore>");
        String pluginSkip = addToBuild(pom, surefire("                    <skip>true</skip>\n"));
        String profile = pom.replace("</project>", """
                    <profiles>
                        <profile>
                            <id>fast</id>
                            <activation><activeByDefault>true</activeByDefault></activation>
                            <properties><maven.test.skip>true</maven.test.skip></properties>
                        </profile>
                    </profiles>
                </project>""");

        for (String after : new String[] {property, ignoreFailures, pluginSkip, profile}) {
            assertThat(check(pom, after, wide, "UNKNOWN")).hasValueSatisfying(v -> {
                assertThat(v.outcome()).isEqualTo(Outcome.REJECTED_TEST_GUARD);
                assertThat(v.reason()).contains("skips tests");
            });
        }
    }

    @Test
    void neverNarrowsTheTestsThatRun() {
        String two = addToBuild(pom, surefire("                    <includes>\n                        <include>**/*Test.java</include>\n"
                + "                        <include>**/*Tests.java</include>\n                    </includes>\n"));
        String one = two.replace("                        <include>**/*Tests.java</include>\n", "");
        String three = two.replace("<include>**/*Tests.java</include>", "<include>**/*Tests.java</include><include>**/*IT.java</include>");
        String excludes = addToBuild(pom, surefire("                    <excludes><exclude>**/PlatformTest.java</exclude></excludes>\n"));

        assertThat(check(two, one, wide, "UNKNOWN")).hasValueSatisfying(v -> assertThat(v.reason()).contains("narrows the tests that run"));
        assertThat(check(pom, two, wide, "UNKNOWN")).hasValueSatisfying(v -> assertThat(v.reason()).contains("narrows"));
        assertThat(check(two, three, wide, "UNKNOWN")).isEmpty();
        assertThat(check(pom, excludes, wide, "UNKNOWN")).hasValueSatisfying(v -> assertThat(v.reason()).contains("changes which tests run"));
    }

    @Test
    void neverChangesTheTestSourceDirectory() {
        String moved = addToBuild(pom, "        <testSourceDirectory>src/it/java</testSourceDirectory>\n");

        assertThat(check(pom, moved, wide, "UNKNOWN"))
                .hasValueSatisfying(v -> assertThat(v.reason()).contains("changes <testSourceDirectory>"));
    }

    @Test
    void refusesUnreadableXml() {
        assertThat(check(pom, "<project>", wide, "UNKNOWN"))
                .hasValueSatisfying(v -> assertThat(v.reason()).contains("not readable XML"));
    }
}
