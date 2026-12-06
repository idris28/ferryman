package dev.ferryman.fix;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

/** Mostly on the real jackson3 fixture tests, changed the way a model might. */
class TestGuardTest {

    private static final String SERVICE_TEST = "src/test/java/demo/OrderJsonServiceTest.java";
    private static final String CONTROLLER_TEST = "src/test/java/demo/OrderControllerTest.java";

    private final TestGuard guard = new TestGuard();

    private static String fixture(String path) throws IOException {
        return Files.readString(Path.of("src/test/projects/jackson3").resolve(path));
    }

    private String check(String path, String before, String after) {
        return guard.check(path, before, after).orElse("");
    }

    @Test
    void allowsImportChangesAndTypeRenames() throws IOException {
        String before = fixture(SERVICE_TEST);
        String after = before.replace("import com.jayway.jsonpath.JsonPath;", "import com.jayway.jsonpath.JsonPath; // moved");
        assertThat(guard.check(SERVICE_TEST, before, after)).isEmpty();

        String mapperBefore = """
                import com.fasterxml.jackson.databind.ObjectMapper;
                class MapperTest {
                    @Test void injectsTheMapper() { assertThat(mapper).isInstanceOf(ObjectMapper.class); }
                }
                """;
        String mapperAfter = mapperBefore.replace("com.fasterxml.jackson.databind.ObjectMapper", "tools.jackson.databind.json.JsonMapper")
                .replace("ObjectMapper.class", "JsonMapper.class");
        assertThat(guard.check("src/test/java/MapperTest.java", mapperBefore, mapperAfter)).isEmpty();
    }

    @Test
    void refusesRemovingATestMethod() throws IOException {
        String before = fixture(SERVICE_TEST);
        int start = before.indexOf("    @Test");
        String after = before.substring(0, start) + "}\n";

        assertThat(check(SERVICE_TEST, before, after)).contains("removes test OrderJsonServiceTest#usesTheAppsJacksonSettings()");
    }

    @Test
    void refusesDroppingTheTestAnnotationOrRenamingTheTest() throws IOException {
        String before = fixture(SERVICE_TEST);

        assertThat(check(SERVICE_TEST, before, before.replace("    @Test\n", "")))
                .contains("removes test");
        assertThat(check(SERVICE_TEST, before, before.replace("usesTheAppsJacksonSettings", "usesTheAppsJacksonSettingsLater")))
                .contains("removes test");
    }

    @Test
    void refusesDisablingATest() throws IOException {
        String before = fixture(SERVICE_TEST);

        assertThat(check(SERVICE_TEST, before, before.replace("    @Test\n", "    @Test\n    @Disabled(\"Jackson 3\")\n")))
                .contains("disables a test with OrderJsonServiceTest#usesTheAppsJacksonSettings() @Disabled(\"Jackson 3\")");
        assertThat(check(SERVICE_TEST, before, before.replace("@SpringBootTest\nclass", "@SpringBootTest\n@Ignore\nclass")))
                .contains("@Ignore");
        assertThat(check(SERVICE_TEST, before, before.replace("    @Test\n", "    @Test\n    @EnabledIfSystemProperty(named = \"x\", matches = \"y\")\n")))
                .contains("@EnabledIfSystemProperty");
    }

    @Test
    void refusesAddingAnAssumption() throws IOException {
        String before = fixture(SERVICE_TEST);
        String after = before.replace("        String json =", "        assumeTrue(false);\n        String json =");

        assertThat(check(SERVICE_TEST, before, after)).contains("adds an assumption that can skip a test: assumeTrue(false)");
    }

    @Test
    void refusesRemovingOrChangingAnAssertion() throws IOException {
        String before = fixture(SERVICE_TEST);

        assertThat(check(SERVICE_TEST, before, before.replace("        assertThat(json).doesNotContain(\"note\");\n", "")))
                .contains("removes or changes a check: assertThat(json).doesNotContain(\"note\");");
        assertThat(check(SERVICE_TEST, before, before.replace("\"3.00 USD\"", "\"3.0 USD\"")))
                .contains("removes or changes a check");
        assertThat(check(SERVICE_TEST, before, before.replace("isEqualTo(7)", "isNotNull()")))
                .contains("removes or changes a check");
    }

    @Test
    void refusesDroppingAnExpectationFromAMockMvcChain() throws IOException {
        String before = fixture(CONTROLLER_TEST);
        String after = before.replace("            .andExpect(jsonPath(\"$.note\").doesNotExist());", "            ;");

        assertThat(check(CONTROLLER_TEST, before, after)).contains("removes or changes a check: mvc.perform");
    }

    @Test
    void refusesAJavaAssertStatementGoing() {
        String before = "class ATest { @Test void a() { assert total == 3; } }";
        String after = "class ATest { @Test void a() { } }";

        assertThat(check("src/test/java/ATest.java", before, after)).contains("assert total == 3;");
    }

    @Test
    void refusesChangingTestConfiguration() {
        String before = """
                @SpringBootTest(properties = "app.platform.strict=true")
                @ActiveProfiles("test")
                class PlatformTest {
                    @Test void a() { assertThat(1).isEqualTo(1); }
                }
                """;
        String path = "src/test/java/PlatformTest.java";

        assertThat(check(path, before, before.replace("strict=true", "strict=false")))
                .contains("changes test configuration: PlatformTest @SpringBootTest(properties = \"app.platform.strict=true\")");
        assertThat(check(path, before, before.replace("@ActiveProfiles(\"test\")", "@ActiveProfiles(\"lenient\")")))
                .contains("changes test configuration");
        assertThat(check(path, before, before.replace("class PlatformTest", "@TestPropertySource(properties = \"x=1\")\nclass PlatformTest")))
                .contains("changes test configuration: PlatformTest @TestPropertySource(properties = \"x=1\")");
        assertThat(check(path, before, before.replace("@ActiveProfiles(\"test\")\n", "")))
                .contains("changes test configuration");
    }

    @Test
    void refusesWhatItCannotParse() throws IOException {
        String before = fixture(SERVICE_TEST);

        assertThat(check(SERVICE_TEST, before, before + "\n}}}")).contains("doesn't parse after the patch");
    }

    @Test
    void knowsTestSources() {
        assertThat(TestGuard.isTestSource("src/test/java/demo/ATest.java")).isTrue();
        assertThat(TestGuard.isTestSource("web/src/test/java/demo/ATest.java")).isTrue();
        assertThat(TestGuard.isTestSource("src/main/java/demo/A.java")).isFalse();
        assertThat(TestGuard.isTestSource("src/test/resources/expected.json")).isFalse();
    }

    @Test
    void normalizesTypeNamesButKeepsLiterals() {
        assertThat(TestGuard.normalize("assertThat(x).isInstanceOf(ObjectMapper.class).isEqualTo(\"ObjectMapper\")"))
                .isEqualTo("assertThat(x).isInstanceOf(T.class).isEqualTo(\"ObjectMapper\")");
    }

    @Test
    void kotlinTestSourcesAreRecognisedButNotGuarded() {
        assertThat(TestGuard.isKotlinTestSource("src/test/kotlin/demo/ATest.kt")).isTrue();
        assertThat(TestGuard.isKotlinTestSource("api/src/test/kotlin/demo/build.gradle.kts")).isTrue();
        assertThat(TestGuard.isKotlinTestSource("src/main/kotlin/demo/A.kt")).isFalse();
        assertThat(TestGuard.isKotlinTestSource("src/test/java/demo/ATest.java")).isFalse();
        assertThat(TestGuard.isTestSource("src/test/kotlin/demo/ATest.kt")).isFalse();
    }
}
