package dev.ferryman.maven;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Set;

/**
 * What the Spring Boot BOM that Ferryman upgrades to manages: its version properties, the artifacts in its
 * {@code <dependencyManagement>} and the BOMs it imports. Names only, from {@value #RESOURCE}, which was read from
 * the real {@code spring-boot-dependencies} pom.
 */
public final class BootBom {

    public static final String VERSION = "4.2.0";
    static final String RESOURCE = "/boot-bom/spring-boot-dependencies-" + VERSION + ".txt";

    private final Set<String> properties;
    private final Set<String> managed;
    private final Set<String> importedGroups;

    private BootBom(Set<String> properties, Set<String> managed, Set<String> importedGroups) {
        this.properties = Set.copyOf(properties);
        this.managed = Set.copyOf(managed);
        this.importedGroups = Set.copyOf(importedGroups);
    }

    /** The copy packed into the jar. */
    public static BootBom bundled() {
        try (InputStream in = BootBom.class.getResourceAsStream(RESOURCE)) {
            if (in == null) {
                throw new IllegalStateException(RESOURCE + " is missing from the classpath");
            }
            return parse(new String(in.readAllBytes(), StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    static BootBom parse(String text) {
        Set<String> properties = new HashSet<>();
        Set<String> managed = new HashSet<>();
        Set<String> groups = new HashSet<>();
        String section = "";
        for (String raw : text.lines().toList()) {
            String line = raw.strip();
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }
            if (line.startsWith("[") && line.endsWith("]")) {
                section = line;
                continue;
            }
            switch (section) {
                case "[properties]" -> properties.add(line);
                case "[managed]" -> managed.add(line);
                case "[imported-boms]" -> groups.add(line.split(":", 2)[0]);
                default -> throw new IllegalArgumentException("Line outside a section: " + line);
            }
        }
        return new BootBom(properties, managed, groups);
    }

    /** {@code netty.version}: a property the BOM defines, so a project's own value overrides it. */
    public boolean managesProperty(String name) {
        return properties.contains(name);
    }

    /**
     * Whether the BOM gives this artifact a version: listed directly, or in the group of a BOM it imports
     * ({@code io.netty:netty-handler} through {@code io.netty:netty-bom}; {@code com.fasterxml.jackson.core:...}
     * through {@code com.fasterxml.jackson:jackson-bom}).
     */
    public boolean managesArtifact(String groupId, String artifactId) {
        if (managed.contains(groupId + ":" + artifactId)) {
            return true;
        }
        return importedGroups.stream().anyMatch(group -> groupId.equals(group) || groupId.startsWith(group + "."));
    }
}
