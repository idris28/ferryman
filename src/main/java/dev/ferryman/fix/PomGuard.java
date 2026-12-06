package dev.ferryman.fix;

import dev.ferryman.fix.FailureClasses.FailureClass;
import dev.ferryman.maven.BootBom;
import dev.ferryman.maven.Xml;
import dev.ferryman.runstore.Attempt.Outcome;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.w3c.dom.Element;

/**
 * Checks a pom.xml change, structurally (layout and comments don't matter).
 *
 * <p>Always refused, with or without {@code --allow-build-edits}:
 * <ul>
 *   <li>changing the {@code <parent>} (a downgrade to Boot 3 would make anything green);</li>
 *   <li>adding {@code spring-boot-jackson2} anywhere;</li>
 *   <li>anything that skips tests: {@code skipTests}, {@code maven.test.skip}, {@code testFailureIgnore} and
 *       friends, or {@code <skip>} in Surefire/Failsafe, also inside profiles;</li>
 *   <li>narrowing which tests run: Surefire/Failsafe {@code excludes}, {@code test}, {@code groups},
 *       {@code excludedGroups} changed, an {@code include} removed or an {@code includes} list added;</li>
 *   <li>changing {@code <testSourceDirectory>}.</li>
 * </ul>
 *
 * <p>Without the flag only these changes are allowed: add a {@code spring-boot-starter-*} dependency without a
 * version, remove {@code spring-boot-jackson2}, and (DEPENDENCY_VERSION) change a dependency's version or a
 * {@code *.version} property. BUILD_CONFIG may also make these known build-setting changes:
 * <ul>
 *   <li>set {@code useJakartaEe} or {@code useSpringBoot3} to {@code true} in an {@code openapi-generator-maven-plugin}
 *       {@code <configOptions>};</li>
 *   <li>remove a version pin the Spring Boot BOM manages: a property the BOM defines ({@code netty.version}), or the
 *       {@code <version>} of a dependency it manages, so the BOM's version applies;</li>
 *   <li>change the version of a Kotlin or JAXB plugin ({@value #KOTLIN_VERSION}, a plugin's {@code <version>} or the
 *       property it names);</li>
 *   <li>split a combined {@code <arg>} of {@code kotlin-maven-plugin} into several: only {@code <arg>} elements of
 *       its {@code <args>} change, and the ordered list of flags (split on whitespace) stays the same.</li>
 * </ul>
 */
public final class PomGuard {

    private static final String BOOT_GROUP = "org.springframework.boot";
    private static final String JACKSON2_SHIM = "spring-boot-jackson2";
    static final String BUILD_CONFIG = "BUILD_CONFIG";
    static final String KOTLIN_VERSION = "kotlin.version";
    private static final String OPENAPI_GENERATOR = "openapi-generator-maven-plugin";
    private static final Set<String> OPENAPI_FLAGS = Set.of("useJakartaEe", "useSpringBoot3");
    private static final String KOTLIN_PLUGIN = "kotlin-maven-plugin";
    /** Plugins whose version BUILD_CONFIG may change. */
    static final Set<String> VERSIONED_PLUGINS = Set.of(
            "kotlin-maven-plugin", "jaxb2-maven-plugin", "jaxb-maven-plugin", "maven-jaxb2-plugin");
    private static final Set<String> SKIP_MARKERS = Set.of(
            "skipTests", "skipITs", "skipExec", "maven.test.skip", "maven.test.skip.exec", "testFailureIgnore",
            "maven.test.failure.ignore", "surefire.skip", "failsafe.skip");
    private static final Set<String> TEST_PLUGINS = Set.of("maven-surefire-plugin", "maven-failsafe-plugin");
    private static final Set<String> SELECTION = Set.of("excludes", "excludesFile", "test", "groups", "excludedGroups",
            "includesFile");

    /** Why a pom change is refused. */
    public record Violation(Outcome outcome, String reason) {}

    private final BootBom bom;

    public PomGuard() {
        this(BootBom.bundled());
    }

    PomGuard(BootBom bom) {
        this.bom = bom;
    }

    public Optional<Violation> check(String path, String before, String after, EditPolicy policy, FailureClass cls) {
        Element old;
        Element now;
        try {
            old = Xml.parse(before);
            now = Xml.parse(after);
        } catch (IllegalArgumentException e) {
            return Optional.of(new Violation(Outcome.REJECTED_BUILD_EDIT, path + ": not readable XML after the patch"));
        }

        if (!canonical(old, "parent").equals(canonical(now, "parent"))) {
            return build(path + ": changes the <parent>; the Spring Boot parent is set by the upgrade, not by fixes");
        }
        if (count(now, JACKSON2_SHIM) > count(old, JACKSON2_SHIM)) {
            return build(path + ": adds spring-boot-jackson2; Ferryman migrates to Jackson 3 instead of the shim");
        }
        Optional<String> skip = firstNew(skipMarkers(old), skipMarkers(now));
        if (skip.isPresent()) {
            return tests(path + ": skips tests (" + skip.get() + ")");
        }
        Optional<String> narrowed = narrowsTests(old, now);
        if (narrowed.isPresent()) {
            return tests(path + ": " + narrowed.get());
        }
        if (!Xml.text(build(old), "testSourceDirectory").equals(Xml.text(build(now), "testSourceDirectory"))) {
            return tests(path + ": changes <testSourceDirectory>");
        }
        if (policy.allowBuildEdits()) {
            return Optional.empty();
        }
        return defaultPolicy(path, old, now, policy.versionChangesAllowed(cls), cls.name().equals(BUILD_CONFIG));
    }

    /**
     * Without the flag: only starter additions, removing the shim, (if allowed) version changes and (BUILD_CONFIG)
     * the known build-setting changes.
     */
    private Optional<Violation> defaultPolicy(String path, Element old, Element now, boolean versions,
            boolean buildConfig) {
        Map<String, Element> before = dependencies(old);
        Map<String, Element> after = dependencies(now);
        for (Map.Entry<String, Element> added : after.entrySet()) {
            if (before.containsKey(added.getKey())) {
                continue;
            }
            Element dependency = added.getValue();
            boolean starter = Xml.text(dependency, "groupId").equals(BOOT_GROUP)
                    && Xml.text(dependency, "artifactId").startsWith("spring-boot-starter-")
                    && Xml.children(dependency, "version").isEmpty();
            if (!starter) {
                return build(path + ": adds dependency " + added.getKey() + "; without --allow-build-edits only "
                        + "spring-boot-starter-* dependencies without a version may be added");
            }
        }
        for (String removed : before.keySet()) {
            if (!after.containsKey(removed) && !removed.contains(":" + JACKSON2_SHIM + ":")) {
                return build(path + ": removes dependency " + removed + "; this needs --allow-build-edits");
            }
        }
        for (Map.Entry<String, Element> kept : after.entrySet()) {
            Element was = before.get(kept.getKey());
            if (was == null || Xml.canonical(was).equals(Xml.canonical(kept.getValue()))) {
                continue;
            }
            boolean onlyVersion = Xml.canonical(withoutVersion(was)).equals(Xml.canonical(withoutVersion(kept.getValue())));
            boolean unpinned = buildConfig && onlyVersion && Xml.children(kept.getValue(), "version").isEmpty()
                    && bom.managesArtifact(Xml.text(was, "groupId"), Xml.text(was, "artifactId"));
            if (unpinned) {
                continue;
            }
            if (!onlyVersion || !versions) {
                return build(path + ": changes dependency " + kept.getKey()
                        + (onlyVersion ? "'s version; only DEPENDENCY_VERSION fixes may change versions"
                                : "; this needs --allow-build-edits"));
            }
        }
        Map<String, String> propsBefore = properties(old);
        Map<String, String> propsAfter = properties(now);
        Set<String> names = new LinkedHashSet<>(propsBefore.keySet());
        names.addAll(propsAfter.keySet());
        for (String name : names) {
            if (!String.valueOf(propsBefore.get(name)).equals(String.valueOf(propsAfter.get(name)))) {
                boolean versionChange = versions && isDependencyVersion(name)
                        && propsBefore.containsKey(name) && propsAfter.containsKey(name);
                boolean bomPinRemoved = buildConfig && propsBefore.containsKey(name) && !propsAfter.containsKey(name)
                        && bom.managesProperty(name);
                boolean pluginVersion = buildConfig && propsBefore.containsKey(name) && propsAfter.containsKey(name)
                        && (name.equals(KOTLIN_VERSION) || pluginVersionProperties(old).contains(name));
                if (!versionChange && !bomPinRemoved && !pluginVersion) {
                    return build(path + ": changes property " + name + "; this needs --allow-build-edits"
                            + (buildConfig ? " (BUILD_CONFIG may only remove a version pin the Spring Boot BOM "
                                    + "manages, or change the Kotlin or a JAXB plugin version)" : ""));
                }
            }
        }
        if (buildConfig) {
            Optional<String> flag = openApiFlagNotTrue(old, now);
            if (flag.isPresent()) {
                return build(path + ": " + flag.get() + "; BUILD_CONFIG may only set it to true");
            }
            if (!kotlinArgs(old).equals(kotlinArgs(now))) {
                return build(path + ": changes the kotlin-maven-plugin compiler flags; BUILD_CONFIG may only split "
                        + "a combined <arg> into one <arg> per flag, same flags in the same order");
            }
        }
        if (!rest(old, buildConfig).equals(rest(now, buildConfig))) {
            return build(path + ": changes the build outside <dependencies> (plugins, profiles, ...); "
                    + "this needs --allow-build-edits"
                    + (buildConfig ? " (BUILD_CONFIG may only set useJakartaEe/useSpringBoot3 in openapi-generator "
                            + "and change Kotlin or JAXB plugin versions)" : ""));
        }
        return Optional.empty();
    }

    /** Every {@code useJakartaEe}/{@code useSpringBoot3} in openapi-generator configOptions, by where it is. */
    private static Map<String, String> openApiFlags(Element root) {
        Map<String, String> flags = new LinkedHashMap<>();
        forEachPlugin(root, "", (pluginElement, where) -> {
            if (!Xml.text(pluginElement, "artifactId").equals(OPENAPI_GENERATOR)) {
                return;
            }
            List<Element> configurations = configurations(pluginElement);
            for (int i = 0; i < configurations.size(); i++) {
                for (Element options : Xml.children(configurations.get(i), "configOptions")) {
                    for (Element option : Xml.children(options)) {
                        if (OPENAPI_FLAGS.contains(option.getLocalName())) {
                            flags.put(where + "/configuration[" + i + "]/" + option.getLocalName(),
                                    option.getTextContent().strip());
                        }
                    }
                }
            }
        });
        return flags;
    }

    /** The flags of every kotlin-maven-plugin {@code <args>}, split on whitespace, in order, by where they are. */
    private static Map<String, List<String>> kotlinArgs(Element root) {
        Map<String, List<String>> args = new LinkedHashMap<>();
        forEachPlugin(root, "", (plugin, where) -> {
            if (!Xml.text(plugin, "artifactId").equals(KOTLIN_PLUGIN)) {
                return;
            }
            List<Element> configurations = configurations(plugin);
            for (int i = 0; i < configurations.size(); i++) {
                for (Element list : Xml.children(configurations.get(i), "args")) {
                    List<String> flags = new ArrayList<>();
                    Xml.children(list, "arg").forEach(arg -> flags.addAll(
                            List.of(arg.getTextContent().strip().split("\\s+")).stream().filter(f -> !f.isEmpty()).toList()));
                    args.merge(where + "/configuration[" + i + "]/args", flags, (a, b) -> {
                        List<String> all = new ArrayList<>(a);
                        all.addAll(b);
                        return all;
                    });
                }
            }
        });
        return args;
    }

    /** A flag that was changed to something other than true, or removed. */
    private static Optional<String> openApiFlagNotTrue(Element old, Element now) {
        Map<String, String> before = openApiFlags(old);
        Map<String, String> after = openApiFlags(now);
        for (String key : union(before.keySet(), after.keySet())) {
            String was = before.getOrDefault(key, "");
            String is = after.getOrDefault(key, "");
            if (!was.equals(is) && !is.equals("true")) {
                return Optional.of((is.isEmpty() ? "removes " : "sets ") + key.substring(key.lastIndexOf('/') + 1)
                        + (is.isEmpty() ? "" : " to " + is));
            }
        }
        return Optional.empty();
    }

    /** Properties named in the {@code <version>} of a Kotlin or JAXB plugin, e.g. {@code ${jaxb2.plugin.version}}. */
    private static Set<String> pluginVersionProperties(Element root) {
        Set<String> names = new LinkedHashSet<>();
        forEachPlugin(root, "", (pluginElement, where) -> {
            if (VERSIONED_PLUGINS.contains(Xml.text(pluginElement, "artifactId"))) {
                java.util.regex.Matcher m = java.util.regex.Pattern.compile("\\$\\{([^}]+)}")
                        .matcher(Xml.text(pluginElement, "version"));
                while (m.find()) {
                    names.add(m.group(1));
                }
            }
        });
        return names;
    }

    /** Calls {@code visitor} for every {@code <plugin>} anywhere (build, pluginManagement, profiles). */
    private static void forEachPlugin(Element element, String where, java.util.function.BiConsumer<Element, String> visitor) {
        int index = 0;
        for (Element child : Xml.children(element)) {
            String here = where + "/" + child.getLocalName() + "[" + index++ + "]";
            if (child.getLocalName().equals("plugin")) {
                visitor.accept(child, here);
            } else {
                forEachPlugin(child, here, visitor);
            }
        }
    }

    /** {@code springdoc.version} is a dependency version; {@code java.version} and {@code maven.*} are not. */
    static boolean isDependencyVersion(String property) {
        return property.endsWith(".version") && !property.equals("java.version") && !property.startsWith("maven.");
    }

    /** Selection of tests in Surefire/Failsafe, anywhere in the pom (also profiles and pluginManagement). */
    private static Optional<String> narrowsTests(Element old, Element now) {
        Map<String, String> before = testSelection(old);
        Map<String, String> after = testSelection(now);
        for (String key : union(before.keySet(), after.keySet())) {
            String was = before.getOrDefault(key, "");
            String is = after.getOrDefault(key, "");
            if (was.equals(is)) {
                continue;
            }
            if (key.endsWith("/includes")) {
                Set<String> wasIncludes = Set.of(was.split("\n"));
                Set<String> isIncludes = Set.of(is.split("\n"));
                if (!was.isEmpty() && isIncludes.containsAll(wasIncludes)) {
                    continue;
                }
                return Optional.of("narrows the tests that run (" + key + ")");
            }
            return Optional.of("changes which tests run (" + key + ")");
        }
        return Optional.empty();
    }

    private static Map<String, String> testSelection(Element root) {
        Map<String, String> selection = new LinkedHashMap<>();
        collectPlugins(root, "", selection);
        return selection;
    }

    private static void collectPlugins(Element element, String where, Map<String, String> selection) {
        for (Element child : Xml.children(element)) {
            String here = where + "/" + child.getLocalName()
                    + (child.getLocalName().equals("profile") ? "[" + Xml.text(child, "id") + "]" : "");
            if (child.getLocalName().equals("plugin") && TEST_PLUGINS.contains(Xml.text(child, "artifactId"))) {
                String plugin = here + "[" + Xml.text(child, "artifactId") + "]";
                for (Element configuration : configurations(child)) {
                    for (Element option : Xml.children(configuration)) {
                        String name = option.getLocalName();
                        if (name.equals("includes")) {
                            List<String> includes = new ArrayList<>();
                            Xml.children(option, "include").forEach(i -> includes.add(i.getTextContent().strip()));
                            selection.put(plugin + "/includes", String.join("\n", includes));
                        } else if (SELECTION.contains(name)) {
                            selection.put(plugin + "/" + name, Xml.canonical(option));
                        }
                    }
                }
            } else {
                collectPlugins(child, here, selection);
            }
        }
    }

    private static List<Element> configurations(Element plugin) {
        List<Element> configurations = new ArrayList<>(Xml.children(plugin, "configuration"));
        for (Element executions : Xml.children(plugin, "executions")) {
            for (Element execution : Xml.children(executions, "execution")) {
                configurations.addAll(Xml.children(execution, "configuration"));
            }
        }
        return configurations;
    }

    /** Every element that can skip tests, with its value and where it is. */
    private static List<String> skipMarkers(Element root) {
        List<String> markers = new ArrayList<>();
        collectSkips(root, "", false, markers);
        return markers;
    }

    private static void collectSkips(Element element, String where, boolean inTestPlugin, List<String> markers) {
        for (Element child : Xml.children(element)) {
            String name = child.getLocalName();
            String here = where + "/" + name;
            boolean testPlugin = inTestPlugin
                    || (name.equals("plugin") && TEST_PLUGINS.contains(Xml.text(child, "artifactId")));
            if (SKIP_MARKERS.contains(name) || (testPlugin && name.equals("skip"))) {
                markers.add(here + "=" + child.getTextContent().strip());
            } else {
                collectSkips(child, here, testPlugin, markers);
            }
        }
    }

    private static Map<String, Element> dependencies(Element project) {
        Map<String, Element> dependencies = new LinkedHashMap<>();
        for (Element list : Xml.children(project, "dependencies")) {
            for (Element dependency : Xml.children(list, "dependency")) {
                String key = Xml.text(dependency, "groupId") + ":" + Xml.text(dependency, "artifactId") + ":"
                        + orDefault(Xml.text(dependency, "type"), "jar") + ":" + Xml.text(dependency, "classifier");
                dependencies.put(key, dependency);
            }
        }
        return dependencies;
    }

    private static Map<String, String> properties(Element project) {
        Map<String, String> properties = new HashMap<>();
        for (Element list : Xml.children(project, "properties")) {
            for (Element property : Xml.children(list)) {
                properties.put(property.getLocalName(), property.getTextContent().strip());
            }
        }
        return properties;
    }

    /**
     * The project without its top-level dependencies and properties, which are checked one by one. For BUILD_CONFIG
     * also without what it may change there: Kotlin/JAXB plugin versions and openapi-generator's
     * useJakartaEe/useSpringBoot3 (checked by {@link #openApiFlagNotTrue}).
     */
    private static String rest(Element original, boolean buildConfig) {
        Element project = original;
        if (buildConfig) {
            project = (Element) original.cloneNode(true);
            forEachPlugin(project, "", (plugin, where) -> {
                String artifactId = Xml.text(plugin, "artifactId");
                if (VERSIONED_PLUGINS.contains(artifactId)) {
                    Xml.children(plugin, "version").forEach(plugin::removeChild);
                }
                if (artifactId.equals(KOTLIN_PLUGIN)) {
                    // Compared flag by flag in kotlinArgs; the <args> element itself stays in the comparison.
                    for (Element configuration : configurations(plugin)) {
                        for (Element list : Xml.children(configuration, "args")) {
                            Xml.children(list, "arg").forEach(list::removeChild);
                        }
                    }
                }
                if (artifactId.equals(OPENAPI_GENERATOR)) {
                    for (Element configuration : configurations(plugin)) {
                        for (Element options : Xml.children(configuration, "configOptions")) {
                            Xml.children(options).stream().filter(o -> OPENAPI_FLAGS.contains(o.getLocalName()))
                                    .forEach(options::removeChild);
                        }
                    }
                }
            });
        }
        StringBuilder text = new StringBuilder();
        for (Element child : Xml.children(project)) {
            if (!child.getLocalName().equals("dependencies") && !child.getLocalName().equals("properties")) {
                text.append(Xml.canonical(child));
            }
        }
        return text.toString();
    }

    private static Element withoutVersion(Element dependency) {
        Element copy = (Element) dependency.cloneNode(true);
        Xml.children(copy, "version").forEach(copy::removeChild);
        return copy;
    }

    private static int count(Element root, String artifactId) {
        int found = 0;
        for (Element child : Xml.children(root)) {
            if (child.getLocalName().equals("dependency") && Xml.text(child, "artifactId").equals(artifactId)) {
                found++;
            }
            found += count(child, artifactId);
        }
        return found;
    }

    private static String canonical(Element project, String name) {
        List<Element> found = Xml.children(project, name);
        return found.isEmpty() ? "" : Xml.canonical(found.get(0));
    }

    private static Element build(Element project) {
        List<Element> builds = Xml.children(project, "build");
        return builds.isEmpty() ? project.getOwnerDocument().createElement("build") : builds.get(0);
    }

    private static Optional<String> firstNew(List<String> before, List<String> after) {
        Map<String, Integer> remaining = new HashMap<>();
        before.forEach(entry -> remaining.merge(entry, 1, Integer::sum));
        for (String entry : after) {
            if (remaining.merge(entry, -1, Integer::sum) < 0) {
                return Optional.of(entry);
            }
        }
        return Optional.empty();
    }

    private static Set<String> union(Set<String> a, Set<String> b) {
        Set<String> all = new LinkedHashSet<>(a);
        all.addAll(b);
        return all;
    }

    private static String orDefault(String value, String fallback) {
        return value.isEmpty() ? fallback : value;
    }

    private static Optional<Violation> build(String reason) {
        return Optional.of(new Violation(Outcome.REJECTED_BUILD_EDIT, reason));
    }

    private static Optional<Violation> tests(String reason) {
        return Optional.of(new Violation(Outcome.REJECTED_TEST_GUARD, reason));
    }
}
