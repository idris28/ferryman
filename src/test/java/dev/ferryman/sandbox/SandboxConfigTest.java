package dev.ferryman.sandbox;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import org.junit.jupiter.api.Test;

class SandboxConfigTest {

    @Test
    void hasSensibleDefaults() {
        SandboxConfig config = SandboxConfig.defaults();

        assertThat(config.docker()).isEqualTo("docker");
        assertThat(config.cpus()).isEqualTo("2");
        assertThat(config.memory()).isEqualTo("4g");
        assertThat(config.cacheVolume()).isEqualTo("ferryman-m2");
    }

    @Test
    void withDockerOnlyChangesTheExecutable() {
        SandboxConfig config = new SandboxConfig("docker", "1", "1g", "cache").withDocker("/opt/docker");

        assertThat(config).isEqualTo(new SandboxConfig("/opt/docker", "1", "1g", "cache"));
    }

    @Test
    void rejectsBlankValues() {
        assertThatThrownBy(() -> new SandboxConfig("docker", " ", "4g", "cache"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("cpus");
        assertThatThrownBy(() -> new SandboxConfig("docker", "2", "4g", null))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    void excludedTestsAreCheckedAndTurnedIntoSurefirePatterns() {
        SandboxConfig config = SandboxConfig.defaults().withExcludedTests(List.of("FooTest"));

        assertThat(config.excludedTests()).containsExactly("FooTest");
        assertThat(config.withDocker("/opt/docker").excludedTests()).containsExactly("FooTest");
        assertThat(SandboxConfig.defaults().excludedTests()).isEmpty();
        assertThatThrownBy(() -> SandboxConfig.defaults().withExcludedTests(List.of("Foo Test; rm -rf")))
                .isInstanceOf(IllegalArgumentException.class);

        assertThat(SandboxConfig.surefirePattern("DatabaseScriptsTest")).isEqualTo("**/DatabaseScriptsTest.java");
        assertThat(SandboxConfig.surefirePattern("no.nav.basta.DatabaseScriptsTest"))
                .isEqualTo("**/no/nav/basta/DatabaseScriptsTest.java");
        assertThat(SandboxConfig.surefirePattern("FooTest.java")).isEqualTo("**/FooTest.java");
        assertThat(SandboxConfig.surefirePattern("**/*ContainerIT.java")).isEqualTo("**/*ContainerIT.java");
    }
}
