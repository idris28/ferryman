package dev.ferryman.format;

import dev.ferryman.errors.BuildError;
import dev.ferryman.maven.Xml;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import org.w3c.dom.Element;

/**
 * The project's own code formatter, if it has one: spring-javaformat or Spotless, declared in the root pom's
 * {@code build/plugins}. Ferryman runs its apply goal (never AI) after the recipe and after every patch, so the
 * project's formatting check doesn't fail the build.
 *
 * @param kind     which formatter
 * @param plugin   {@code groupId:artifactId}; run without a version so Maven uses the one the pom declares
 */
public record ProjectFormatter(Kind kind, String plugin) {

    public enum Kind {
        SPRING_JAVAFORMAT("io.spring.javaformat:spring-javaformat-maven-plugin", "apply", List.of("validate")),
        SPOTLESS("com.diffplug.spotless:spotless-maven-plugin", "apply", List.of("check"));

        private final String plugin;
        private final String applyGoal;
        private final List<String> checkGoals;

        Kind(String plugin, String applyGoal, List<String> checkGoals) {
            this.plugin = plugin;
            this.applyGoal = applyGoal;
            this.checkGoals = checkGoals;
        }
    }

    /** Finds the formatter in the pom at {@code project/pom.xml}. */
    public static Optional<ProjectFormatter> detect(Path project) {
        Path pom = project.resolve("pom.xml");
        if (!Files.isRegularFile(pom)) {
            return Optional.empty();
        }
        try {
            return detect(Files.readString(pom));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Finds the formatter among the pom's {@code build/plugins}; pluginManagement alone doesn't activate it. */
    public static Optional<ProjectFormatter> detect(String pomXml) {
        Element project;
        try {
            project = Xml.parse(pomXml);
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
        for (Element build : Xml.children(project, "build")) {
            for (Element plugins : Xml.children(build, "plugins")) {
                for (Element plugin : Xml.children(plugins, "plugin")) {
                    String coordinates = Xml.text(plugin, "groupId") + ":" + Xml.text(plugin, "artifactId");
                    for (Kind kind : Kind.values()) {
                        if (kind.plugin.equals(coordinates)) {
                            return Optional.of(new ProjectFormatter(kind, kind.plugin));
                        }
                    }
                }
            }
        }
        return Optional.empty();
    }

    /** {@code mvn -B -ntp <groupId>:<artifactId>:apply}, run in the sandbox. */
    public List<String> applyCommand() {
        return List.of("mvn", "-B", "-ntp", plugin + ":" + kind.applyGoal);
    }

    /**
     * A build error from a formatter's check goal, e.g. spring-javaformat's {@code validate}: the parser reports it
     * as OTHER with the failed goal as symbol ({@code io.spring.javaformat:spring-javaformat-maven-plugin:0.0.47:validate}).
     */
    public static boolean isFormattingError(BuildError error) {
        if (error.kind() != BuildError.Kind.OTHER || error.symbol() == null) {
            return false;
        }
        for (Kind kind : Kind.values()) {
            if (error.symbol().startsWith(kind.plugin + ":")) {
                String goal = error.symbol().substring(error.symbol().lastIndexOf(':') + 1);
                if (kind.checkGoals.contains(goal)) {
                    return true;
                }
            }
        }
        return false;
    }
}
