package dev.ferryman.fix;

import static org.assertj.core.api.Assertions.assertThat;

import dev.ferryman.errors.BuildError;
import dev.ferryman.errors.MavenErrorParser;
import dev.ferryman.runstore.RunStore;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * The spring-framework7 fixture's errors after the recipe (recorded build): each one is in the file that needs the
 * change, and the fix prompt for SPRING_FRAMEWORK_7 carries the class guidance and no pom.xml.
 */
class SpringFramework7ContextTest {

    @TempDir
    Path tempDir;

    private List<BuildError> errors;
    private ContextBuilder builder;
    private final FailureClasses classes = FailureClasses.bundled();

    @BeforeEach
    void setUp() throws IOException {
        errors = new MavenErrorParser().parse(
                Files.readString(Path.of("src/test/resources/maven-output/spring-framework7-after-recipe.txt")));
        Path project = tempDir.resolve("app");
        Path fixture = Path.of("src/test/projects/spring-framework7");
        try (Stream<Path> paths = Files.walk(fixture)) {
            for (Path path : (Iterable<Path>) paths::iterator) {
                Path target = project.resolve(fixture.relativize(path).toString());
                if (Files.isDirectory(path)) {
                    Files.createDirectories(target);
                } else {
                    Files.copy(path, target, StandardCopyOption.REPLACE_EXISTING);
                }
            }
        }
        builder = new ContextBuilder(project, RunStore.create(tempDir.resolve("runs")), new EditPolicy(false));
    }

    @Test
    void theRecipeLeavesAllFourRemovals() {
        assertThat(errors).extracting(BuildError::message).anySatisfy(m -> assertThat(m)
                        .contains("package org.springframework.orm.hibernate5 does not exist"))
                .anySatisfy(m -> assertThat(m).contains("constructor ContentCachingRequestWrapper"));
        assertThat(errors).extracting(BuildError::file).containsOnly(
                "src/main/java/demo/WebConfig.java", "src/main/java/demo/RequestLoggingFilter.java");
    }

    @Test
    void theFixPromptHasTheGuidanceAndOnlyTheFailingFile() {
        BuildError hibernate5 = errors.stream().filter(e -> e.message().contains("orm.hibernate5")).findFirst()
                .orElseThrow();

        FixContext context = builder.build(hibernate5, classes.get("SPRING_FRAMEWORK_7").orElseThrow());
        String prompt = new FixAgent().request(context).prompt();

        assertThat(context.editableFiles().keySet()).containsExactly("src/main/java/demo/WebConfig.java");
        assertThat(context.pomRule()).isEqualTo("None");
        assertThat(prompt).contains("Class: SPRING_FRAMEWORK_7")
                .contains("org.springframework.orm.jpa.hibernate.HibernateExceptionTranslator")
                .contains("UrlHandlerFilter.trailingSlashHandler(\"/**\").wrapRequest().build()");
    }
}
