package dev.ferryman.sandbox;

import java.util.Objects;

/**
 * Settings for running containers.
 *
 * @param docker      the docker executable (a name on the PATH or an absolute path)
 * @param cpus        value for {@code docker run --cpus}, e.g. {@code "2"} or {@code "1.5"}
 * @param memory      value for {@code docker run --memory}; swap is disabled, so this is a hard limit
 * @param cacheVolume name of the shared Docker volume that holds the Maven repository
 */
public record SandboxConfig(String docker, String cpus, String memory, String cacheVolume) {

    public static final String DEFAULT_CPUS = "2";
    public static final String DEFAULT_MEMORY = "4g";
    public static final String DEFAULT_CACHE_VOLUME = "ferryman-m2";

    public SandboxConfig {
        requireNonBlank(docker, "docker");
        requireNonBlank(cpus, "cpus");
        requireNonBlank(memory, "memory");
        requireNonBlank(cacheVolume, "cacheVolume");
    }

    public static SandboxConfig defaults() {
        return new SandboxConfig("docker", DEFAULT_CPUS, DEFAULT_MEMORY, DEFAULT_CACHE_VOLUME);
    }

    /** Same settings, different docker executable. */
    public SandboxConfig withDocker(String executable) {
        return new SandboxConfig(executable, cpus, memory, cacheVolume);
    }

    private static void requireNonBlank(String value, String name) {
        if (Objects.requireNonNull(value, name).isBlank()) {
            throw new IllegalArgumentException(name + " must not be blank");
        }
    }
}
