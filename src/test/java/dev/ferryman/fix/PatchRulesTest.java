package dev.ferryman.fix;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Set;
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

    private static String rejection(String diff) {
        return PatchRules.files(diff).rejection().orElse("");
    }


    @Test
    void aFileMayOnlyBeCreatedWhenItWasOfferedAsNew() {
        String create = """
                --- /dev/null
                +++ b/src/main/java/demo/JacksonConfig.java
                @@ -0,0 +1,3 @@
                +package demo;
                +
                +class JacksonConfig {}
                """;
        Set<String> offered = Set.of("src/main/java/demo/JacksonConfig.java");

        assertThat(PatchRules.files(create, offered).files()).containsExactly("src/main/java/demo/JacksonConfig.java");
        assertThat(PatchRules.files("diff --git a/src/main/java/demo/JacksonConfig.java b/src/main/java/demo/JacksonConfig.java\n"
                + "new file mode 100644\n" + create, offered).rejection()).isEmpty();
        assertThat(PatchRules.files(create).rejection()).contains("patch creates or deletes a file");
        assertThat(PatchRules.files(create.replace("JacksonConfig.java", "Other.java"), offered).rejection())
                .contains("patch creates src/main/java/demo/Other.java, which was not offered as a new file");
        String delete = """
                --- a/src/main/java/demo/JacksonConfig.java
                +++ /dev/null
                @@ -1,1 +0,0 @@
                -package demo;
                """;
        assertThat(PatchRules.files(delete, offered).rejection()).contains("patch creates or deletes a file");
    }
}
