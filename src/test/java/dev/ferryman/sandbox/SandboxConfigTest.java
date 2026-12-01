package dev.ferryman.sandbox;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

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
}
