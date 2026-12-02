package dev.ferryman.sandbox;

import java.util.List;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Settings for running containers.
 *
 * @param docker      the docker executable (a name on the PATH or an absolute path)
 * @param cpus        value for {@code docker run --cpus}, e.g. {@code "2"} or {@code "1.5"}
 * @param memory      value for {@code docker run --memory}; swap is disabled, so this is a hard limit
 * @param cacheVolume name of the shared Docker volume that holds the Maven repository
 * @param excludedTests test classes Surefire and Failsafe leave out, on top of the project's own excludes: simple
 *                      ({@code DatabaseScriptsTest}) or fully qualified class names, or Surefire patterns
 *                      ({@code **}{@code /*ContainerIT.java}). Only the benchmark sets these, for apps whose tests need
 *                      Docker or a service the sandbox can't run.
 */
public record SandboxConfig(String docker, String cpus, String memory, String cacheVolume, List<String> excludedTests) {

    private static final Pattern EXCLUDE = Pattern.compile("[A-Za-z0-9_$.*/!?-]+");

    public static final String DEFAULT_CPUS = "2";
    public static final String DEFAULT_MEMORY = "4g";
    public static final String DEFAULT_CACHE_VOLUME = "ferryman-m2";

    public SandboxConfig {
        requireNonBlank(docker, "docker");
        requireNonBlank(cpus, "cpus");
        requireNonBlank(memory, "memory");
        requireNonBlank(cacheVolume, "cacheVolume");
        excludedTests = excludedTests == null ? List.of() : List.copyOf(excludedTests);
        for (String test : excludedTests) {
            if (!EXCLUDE.matcher(test).matches()) {
                throw new IllegalArgumentException("Not a test class or Surefire pattern: " + test);
            }
        }
    }

    /** Settings without excluded tests. */
    public SandboxConfig(String docker, String cpus, String memory, String cacheVolume) {
        this(docker, cpus, memory, cacheVolume, List.of());
    }

    public static SandboxConfig defaults() {
        return new SandboxConfig("docker", DEFAULT_CPUS, DEFAULT_MEMORY, DEFAULT_CACHE_VOLUME);
    }

    /** Same settings, different docker executable. */
    public SandboxConfig withDocker(String executable) {
        return new SandboxConfig(executable, cpus, memory, cacheVolume, excludedTests);
    }

    /** Same settings, these tests left out. */
    public SandboxConfig withExcludedTests(List<String> tests) {
        return new SandboxConfig(docker, cpus, memory, cacheVolume, tests);
    }

    /**
     * The Surefire exclude pattern for one entry: class names become {@code **}{@code /a/b/Name.java}, patterns
     * (containing {@code *} or {@code /}) are kept.
     */
    public static String surefirePattern(String test) {
        if (test.contains("*") || test.contains("/")) {
            return test;
        }
        String path = test.endsWith(".java") ? test.substring(0, test.length() - ".java".length()) : test;
        return "**/" + path.replace('.', '/') + ".java";
    }

    private static void requireNonBlank(String value, String name) {
        if (Objects.requireNonNull(value, name).isBlank()) {
            throw new IllegalArgumentException(name + " must not be blank");
        }
    }
}
