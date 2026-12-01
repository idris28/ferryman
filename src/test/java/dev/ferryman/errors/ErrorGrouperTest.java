package dev.ferryman.errors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import java.util.List;
import org.junit.jupiter.api.Test;

/** Groups for each failing sample in src/test/resources/maven-output. */
class ErrorGrouperTest {

    private final ErrorGrouper grouper = new ErrorGrouper();

    private List<ErrorGroup> groups(MavenErrorParser parser, String sample) {
        List<BuildError> errors = parser.parse(Samples.load(sample));
        List<ErrorGroup> groups = grouper.group(errors);
        assertThat(groups.stream().flatMap(g -> g.errors().stream()).toList())
                .as("every error is in exactly one group")
                .containsExactlyInAnyOrderElementsOf(errors);
        return groups;
    }

    private List<ErrorGroup> groups(String sample) {
        return groups(new MavenErrorParser(), sample);
    }

    @Test
    void boot4CompileErrorsFormTwoGroups() {
        List<ErrorGroup> groups = groups("boot4-compile-errors.txt");

        assertThat(groups)
                .extracting(ErrorGroup::rootCause, ErrorGroup::size)
                .containsExactly(
                        tuple("package org.springframework.boot.test.mock.mockito does not exist", 2),
                        tuple("cannot find symbol: class MockBean", 2));
        assertThat(groups.get(0).errors())
                .extracting(BuildError::file)
                .containsExactly("src/test/java/demo/DemoApplicationTests.java", "src/test/java/demo/GreetingServiceTests.java");
    }

    @Test
    void petclinicPostgresTestsShareOneRootCause() {
        List<ErrorGroup> groups =
                groups(new MavenErrorParser("/work", List.of("org.springframework.samples.petclinic")), "petclinic-build-02.txt");

        assertThat(groups).singleElement().satisfies(group -> {
            assertThat(group.rootCause())
                    .isEqualTo("org.postgresql.util.PSQLException: FATAL: role \"petclinic\" does not exist");
            assertThat(group.kind()).isEqualTo(BuildError.Kind.TEST);
            assertThat(group.errors())
                    .extracting(BuildError::symbol)
                    .containsExactly(
                            "org.springframework.samples.petclinic.PostgresIntegrationTests#testFindAll",
                            "org.springframework.samples.petclinic.PostgresIntegrationTests#testOwnerDetails");
        });
    }

    @Test
    void unrelatedTestFailuresStayApart() {
        assertThat(groups("red-tests.txt"))
                .extracting(ErrorGroup::rootCause, ErrorGroup::size)
                .containsExactly(
                        tuple("java.lang.IllegalStateException: boom", 1),
                        tuple("org.opentest4j.AssertionFailedError: expected: <5> but was: <4>", 1));
    }

    @Test
    void singleErrorSamplesFormOneGroup() {
        assertThat(groups("compile-error.txt"))
                .extracting(ErrorGroup::rootCause)
                .containsExactly("cannot find symbol: variable nam");
        assertThat(groups("dependency-not-found.txt"))
                .extracting(ErrorGroup::rootCause)
                .containsExactly("Could not find artifact dev.ferryman.fixtures:does-not-exist:jar:1.0.0 in central "
                        + "(https://repo.maven.apache.org/maven2)");
        assertThat(groups("dependency-unmanaged-version.txt"))
                .extracting(ErrorGroup::rootCause)
                .containsExactly("'dependencies.dependency.version' for org.springframework.retry:spring-retry:jar is missing.");
        assertThat(groups("petclinic-build-01.txt"))
                .extracting(ErrorGroup::rootCause)
                .containsExactly("Formatting violations found in the following files:");
    }

    @Test
    void greenBuildsHaveNoGroups() {
        assertThat(groups("petclinic-build-04.txt")).isEmpty();
    }
}
