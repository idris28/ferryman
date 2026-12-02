package dev.ferryman.fix;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class PatchRulesTest {

    @Test
    void addsMissingGitPrefixesToFileHeadersOnly() {
        String diff = "--- src/A.java\n+++ src/A.java\n@@ -1 +1 @@\n---- a removed line starting with dashes\n++++ added\n";

        assertThat(PatchRules.normalize(diff)).isEqualTo(
                "--- a/src/A.java\n+++ b/src/A.java\n@@ -1 +1 @@\n---- a removed line starting with dashes\n++++ added\n");
        assertThat(PatchRules.normalize("--- a/x\n+++ b/x\n")).isEqualTo("--- a/x\n+++ b/x\n");
    }

    @Test
    void listsTheChangedFiles() {
        String diff = "diff --git a/pom.xml b/pom.xml\n--- a/pom.xml\n+++ b/pom.xml\n@@ -1 +1 @@\n-a\n+b\n"
                + "--- a/src/A.java\n+++ b/src/A.java\n@@ -1 +1 @@\n-a\n+b\n";

        assertThat(PatchRules.files(diff).files()).containsExactly("pom.xml", "src/A.java");
        assertThat(PatchRules.files(diff).rejection()).isEmpty();
    }

    @Test
    void refusesNewDeletedRenamedAndBinaryFiles() {
        assertThat(rejection("--- /dev/null\n+++ b/New.java\n")).contains("creates or deletes");
        assertThat(rejection("diff --git a/A b/A\nnew file mode 100644\n")).contains("new file mode");
        assertThat(rejection("diff --git a/A.java b/B.java\n--- a/A.java\n+++ b/B.java\n")).contains("renames");
        assertThat(rejection("diff --git a/x.png b/x.png\nGIT binary patch\n")).contains("GIT binary patch");
        assertThat(rejection("diff --git a/x b/x\nold mode 100644\nnew mode 100755\n")).contains("old mode");
    }

    @Test
    void refusesPathsOutsideTheProject() {
        assertThat(rejection("--- a/../../etc/passwd\n+++ b/../../etc/passwd\n")).contains("outside the project");
        assertThat(rejection("--- a/.git/config\n+++ b/.git/config\n")).contains("outside the project");
        assertThat(rejection("--- /etc/hosts\n+++ /etc/hosts\n")).contains("absolute path");
        assertThat(rejection("--- a/C:\\x\n+++ b/C:\\x\n")).contains("absolute path");
        assertThat(rejection("just text\n")).contains("changes no files");
    }

    @Test
    void allowsImportAndTypeChangesInTests() {
        String diff = """
                --- a/src/test/java/demo/FooTest.java
                +++ b/src/test/java/demo/FooTest.java
                @@ -1,3 +1,3 @@
                -import static org.assertj.core.api.Assertions.assertThat;
                +import static org.assertj.core.api.Assertions.assertThat; // same
                -import com.fasterxml.jackson.databind.ObjectMapper;
                +import tools.jackson.databind.json.JsonMapper;
                -    ObjectMapper mapper;
                +    JsonMapper mapper;
                """;

        assertThat(PatchRules.weakensATest(diff)).isEmpty();
    }

    @Test
    void refusesChangedAssertionsRemovedTestsAndDisabledTests() {
        assertThat(PatchRules.weakensATest(testDiff("-        assertThat(json).doesNotContain(\"note\");\n")))
                .hasValueSatisfying(reason -> assertThat(reason).contains("removes or changes a test line"));
        assertThat(PatchRules.weakensATest(testDiff("-            .andExpect(status().isOk())\n"))).isPresent();
        assertThat(PatchRules.weakensATest(testDiff("-    @Test\n"))).isPresent();
        assertThat(PatchRules.weakensATest(testDiff("+    @Disabled(\"later\")\n")))
                .hasValueSatisfying(reason -> assertThat(reason).contains("disables a test"));
    }

    @Test
    void mainCodeIsNotGuarded() {
        String diff = "--- a/src/main/java/A.java\n+++ b/src/main/java/A.java\n@@ -1 +1 @@\n-    assert x;\n";

        assertThat(PatchRules.weakensATest(diff)).isEmpty();
    }

    private static String rejection(String diff) {
        return PatchRules.files(diff).rejection().orElse("");
    }

    private static String testDiff(String body) {
        return "--- a/src/test/java/demo/FooTest.java\n+++ b/src/test/java/demo/FooTest.java\n@@ -1,1 +1,1 @@\n" + body;
    }
}
