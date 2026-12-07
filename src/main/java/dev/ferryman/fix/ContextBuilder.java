package dev.ferryman.fix;

import com.github.javaparser.JavaParser;
import com.github.javaparser.ParseResult;
import com.github.javaparser.ParserConfiguration;
import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.ImportDeclaration;
import com.github.javaparser.ast.Node;
import com.github.javaparser.ast.type.ClassOrInterfaceType;
import dev.ferryman.errors.BuildError;
import dev.ferryman.errors.ErrorIdentity;
import dev.ferryman.fix.FailureClasses.FailureClass;
import dev.ferryman.runstore.RunStore;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

/**
 * Collects what the fix agent needs for one error: the failing file, up to {@value #MAX_RELATED_FILES}
 * project files for the types it references (found with JavaParser), the class guidance, and earlier
 * failed attempts from the run store.
 */
public final class ContextBuilder {

    public static final int MAX_RELATED_FILES = 3;
    /** At most this many of the app's Jackson configuration classes are offered with a JACKSON_3 error. */
    public static final int MAX_MAPPER_CONFIG_FILES = 2;
    static final String POM = "pom.xml";
    static final String JACKSON_3 = "JACKSON_3";
    static final String JACKSON_SETTINGS = " (spring.jackson settings only)";
    static final String ROOT_CAUSE = " (root cause)";
    static final String NEW_JACKSON_CONFIG = "JacksonConfig.java";
    static final String NEW_FILE = "(This file doesn't exist yet. Create it, with a diff from /dev/null, only if "
            + "the fix belongs in a new class.)";

    /** Where an app configures its JSON mapper: customizers, Jackson components and mapper or module beans. */
    private static final java.util.regex.Pattern MAPPER_CONFIG = java.util.regex.Pattern.compile(
            "JsonMapperBuilderCustomizer|Jackson2ObjectMapperBuilderCustomizer|Jackson2ObjectMapperBuilder\\b"
                    + "|@JsonComponent|@JacksonComponent"
                    + "|@Bean\\s[^;{]{0,200}?\\b(?:ObjectMapper|JsonMapper|SimpleModule|JacksonModule|Module)\\s+\\w+\\s*\\(");

    private static final int SOURCE_ROOT_SEARCH_DEPTH = 6;
    private static final List<Path> SOURCE_ROOTS = List.of(Path.of("src", "main", "java"), Path.of("src", "test", "java"),
            Path.of("src", "main", "kotlin"), Path.of("src", "test", "kotlin"));
    static final int EXCERPT_RADIUS = 5;

    private final Path project;
    private final RunStore runStore;
    private final EditPolicy policy;
    private final SecretMasker masker = new SecretMasker();
    private final JavaParser parser =
            new JavaParser(new ParserConfiguration().setLanguageLevel(ParserConfiguration.LanguageLevel.JAVA_21));

    /** @param project the Maven project folder in the worktree */
    public ContextBuilder(Path project, RunStore runStore, EditPolicy policy) {
        this.project = Objects.requireNonNull(project, "project");
        this.runStore = Objects.requireNonNull(runStore, "runStore");
        this.policy = Objects.requireNonNull(policy, "policy");
    }

    /**
     * Compile and other errors: the failing file is editable, the project types it uses are read-only. Test
     * failures: the fix usually belongs in main code, so the test file and the main-code files it uses are all
     * editable (test-file changes still have to pass {@link TestGuard}). pom.xml is added when the policy allows.
     * Files the policy forbids are left out of the editable set; .env files are never sent.
     */
    public FixContext build(BuildError error, FailureClass failureClass) {
        return build(error, failureClass, TestReports.read(project));
    }

    /** @param reports the test reports of the build {@code error} comes from (see {@link TestReports}) */
    public FixContext build(BuildError error, FailureClass failureClass, TestReports reports) {
        List<Path> sourceRoots = sourceRoots();
        Set<String> editable = new LinkedHashSet<>();
        Set<String> related = new LinkedHashSet<>();
        Optional<String> failingFile = failingFile(error, sourceRoots);
        failingFile.ifPresent(editable::add);

        if (error.kind() == BuildError.Kind.TEST) {
            Optional<String> testFile = testClassFile(error, sourceRoots);
            testFile.ifPresent(editable::add);
            Optional<String> origin = testFile.or(() -> failingFile.filter(file -> file.endsWith(".java")));
            origin.ifPresent(file -> {
                for (String used : relatedFiles(file, error, sourceRoots)) {
                    if (isMainCode(used) && editable.stream().filter(this::isMainCode).count() < MAX_RELATED_FILES) {
                        editable.add(used);
                    } else if (!editable.contains(used)) {
                        related.add(used);
                    }
                }
            });
        } else {
            failingFile.filter(file -> file.endsWith(".java")).ifPresent(file ->
                    related.addAll(relatedFiles(file, error, sourceRoots)));
        }

        Optional<String> newFile = Optional.empty();
        if (failureClass.name().equals(JACKSON_3)) {
            // The app's own mapper configuration, so a changed Jackson 3 default is restored app-wide, not in one class.
            List<String> configs = mapperConfigFiles(sourceRoots);
            configs.stream().filter(file -> !editable.contains(file))
                    .limit(MAX_MAPPER_CONFIG_FILES).forEach(file -> {
                        editable.add(file);
                        related.remove(file);
                    });
            if (configs.isEmpty()) {
                // No such class yet: offer one in the application's package rather than a bean in a controller.
                newFile = applicationPackage(sourceRoots).map(folder -> folder + "/" + NEW_JACKSON_CONFIG)
                        .filter(file -> !Files.exists(project.resolve(file)));
            }
        }
        // A file the policy won't let the fix edit (e.g. generated code under target/) is still shown, read-only.
        editable.stream().filter(file -> policy.refusal(file).isPresent() && EditPolicy.maySend(file))
                .forEach(related::add);
        editable.removeIf(file -> policy.refusal(file).isPresent() || !EditPolicy.maySend(file));
        related.removeIf(file -> editable.contains(file) || !EditPolicy.maySend(file));
        if (policy.pomEditable(failureClass)) {
            if (failureClass.name().equals(PomGuard.BUILD_CONFIG)) {
                // Build settings often live in the failing module's own pom.xml.
                failingFile.flatMap(this::modulePom).ifPresent(editable::add);
            }
            if (Files.isRegularFile(project.resolve(POM))) {
                editable.add(POM);
            }
        }

        String errorKey = ErrorIdentity.of(error);
        int[] masked = {0};
        Map<String, String> relatedContents = contents(related, masked);
        reports.rootCause(error).ifPresent(cause -> {
            SecretMasker.Masked text = masker.maskText(cause.lines());
            masked[0] += text.count();
            relatedContents.put(cause.report() + ROOT_CAUSE, text.text());
        });
        if (failureClass.name().equals(JACKSON_3)) {
            jacksonSettings().forEach((file, lines) -> {
                SecretMasker.Masked text = masker.maskFile(file, lines);
                masked[0] += text.count();
                relatedContents.put(file + JACKSON_SETTINGS, text.text());
            });
        }
        Map<String, String> editableContents = contents(editable, masked);
        newFile.ifPresent(file -> editableContents.put(file, NEW_FILE));
        return new FixContext(error, errorKey, failureClass, editableContents, relatedContents,
                runStore.failedFixesFor(errorKey), policy.pomRule(failureClass), masked[0],
                newFile.map(Set::of).orElse(Set.of()));
    }

    /** The folder of the {@code @SpringBootApplication} class under src/main, relative to the project. */
    Optional<String> applicationPackage(List<Path> sourceRoots) {
        for (Path root : sourceRoots) {
            if (!root.toString().contains("/src/main/")) {
                continue;
            }
            try (Stream<Path> paths = Files.walk(root)) {
                Optional<Path> app = paths.filter(path -> path.toString().endsWith(".java")).sorted()
                        .filter(path -> read(project.relativize(path).toString()).contains("@SpringBootApplication"))
                        .findFirst();
                if (app.isPresent()) {
                    return Optional.of(project.relativize(app.get().getParent()).toString());
                }
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }
        return Optional.empty();
    }

    /** Main-code classes that configure the JSON mapper, in path order. */
    List<String> mapperConfigFiles(List<Path> sourceRoots) {
        List<String> files = new ArrayList<>();
        for (Path root : sourceRoots) {
            if (!root.endsWith(Path.of("src", "main", "java"))) {
                continue;
            }
            try (Stream<Path> paths = Files.walk(root)) {
                paths.filter(path -> path.toString().endsWith(".java")).sorted().forEach(path -> {
                    String relative = project.relativize(path).toString();
                    if (EditPolicy.maySend(relative) && MAPPER_CONFIG.matcher(read(relative)).find()) {
                        files.add(relative);
                    }
                });
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }
        return files;
    }

    /**
     * The {@code spring.jackson} settings of each {@code application*.properties} / {@code .yml} under
     * {@code src/main/resources}: matching property lines, or the YAML block under {@code jackson:}. Files without
     * any are left out.
     */
    Map<String, String> jacksonSettings() {
        Map<String, String> settings = new LinkedHashMap<>();
        try (Stream<Path> paths = Files.walk(project, SOURCE_ROOT_SEARCH_DEPTH + 1)) {
            paths.filter(Files::isRegularFile)
                    .filter(path -> !path.toString().contains("/target/") && !path.toString().contains("/.git/"))
                    .filter(path -> path.getParent().endsWith(Path.of("src", "main", "resources")))
                    .filter(path -> path.getFileName().toString().matches("application.*\\.(properties|ya?ml)"))
                    .sorted()
                    .forEach(path -> {
                        String relative = project.relativize(path).toString();
                        String lines = relative.endsWith(".properties")
                                ? propertyLines(read(relative)) : yamlJacksonBlock(read(relative));
                        if (!lines.isBlank() && EditPolicy.maySend(relative)) {
                            settings.put(relative, lines);
                        }
                    });
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return settings;
    }

    private static String propertyLines(String text) {
        return String.join("\n", text.lines().filter(line -> line.strip().startsWith("spring.jackson.")).toList());
    }

    /** {@code spring.jackson.*} keys written flat, plus the block under a {@code jackson:} key with its indentation. */
    static String yamlJacksonBlock(String text) {
        List<String> out = new ArrayList<>();
        List<String> lines = text.lines().toList();
        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i);
            if (line.strip().startsWith("spring.jackson.")) {
                out.add(line);
            } else if (line.strip().equals("jackson:")) {
                int indent = line.indexOf('j');
                out.add(line);
                for (i = i + 1; i < lines.size(); i++) {
                    String next = lines.get(i);
                    if (!next.isBlank() && next.length() - next.stripLeading().length() <= indent) {
                        i--;
                        break;
                    }
                    out.add(next);
                }
            }
        }
        return String.join("\n", out).stripTrailing();
    }

    /** The nearest pom.xml above {@code file} inside the project, if it isn't the project's own. */
    Optional<String> modulePom(String file) {
        Path folder = Path.of(file).getParent();
        while (folder != null) {
            boolean generated = java.util.stream.StreamSupport.stream(folder.spliterator(), false)
                    .anyMatch(part -> part.toString().equals("target"));
            if (!generated && Files.isRegularFile(project.resolve(folder).resolve(POM))) {
                return Optional.of(folder.resolve(POM).toString());
            }
            folder = folder.getParent();
        }
        return Optional.empty();
    }

    /** File contents as sent to the model: secrets masked. */
    private Map<String, String> contents(Set<String> files, int[] masked) {
        Map<String, String> contents = new LinkedHashMap<>();
        for (String file : files) {
            SecretMasker.Masked text = masker.maskFile(file, read(file));
            masked[0] += text.count();
            contents.put(file, text.text());
        }
        return contents;
    }

    private boolean isMainCode(String path) {
        return path.contains("src/main/");
    }

    private Optional<String> testClassFile(BuildError error, List<Path> sourceRoots) {
        if (error.symbol() == null) {
            return Optional.empty();
        }
        String className = error.symbol().split("#", 2)[0];
        String outer = className.contains("$") ? className.substring(0, className.indexOf('$')) : className;
        return inSourceRoots(outer.replace('.', '/') + ".java", sourceRoots)
                .or(() -> inSourceRoots(outer.replace('.', '/') + ".kt", sourceRoots));
    }

    /** The failing file's text, if there is one Ferryman may read (never a .env file). */
    public Optional<String> failingSource(BuildError error) {
        return failingFile(error, sourceRoots()).filter(EditPolicy::maySend).map(this::read);
    }

    /**
     * Numbered lines around the error for the classify prompt, at most {@value #EXCERPT_RADIUS} either side, and for
     * a failed test the root cause from its report (see {@link TestReports}).
     */
    public String sourceExcerpt(BuildError error) {
        return sourceExcerpt(error, TestReports.read(project));
    }

    /** @param reports the test reports of the build {@code error} comes from */
    public String sourceExcerpt(BuildError error, TestReports reports) {
        String cause = reports.rootCause(error).map(root -> "\n\nRoot cause, from " + root.report() + ":\n"
                + masker.maskText(root.lines()).text()).orElse("");
        return excerptOfFailingFile(error) + cause;
    }

    private String excerptOfFailingFile(BuildError error) {
        Optional<String> file = failingFile(error, sourceRoots()).filter(EditPolicy::maySend);
        if (file.isEmpty()) {
            return "(no source file for this error)";
        }
        List<String> lines = masker.maskFile(file.get(), read(file.get())).text().lines().toList();
        int center = error.line() == null ? 1 : Math.min(Math.max(error.line(), 1), Math.max(lines.size(), 1));
        int from = Math.max(1, center - EXCERPT_RADIUS);
        int to = Math.min(lines.size(), center + EXCERPT_RADIUS);
        StringBuilder text = new StringBuilder(file.get()).append('\n');
        for (int line = from; line <= to; line++) {
            text.append(String.format("%s%4d | %s%n", line == center && error.line() != null ? ">" : " ",
                    line, lines.get(line - 1)));
        }
        return text.toString().stripTrailing();
    }

    /**
     * The file to edit: the error's own file for compile and pom errors; for test errors the source of the first
     * app frame, or failing that the test class itself.
     */
    Optional<String> failingFile(BuildError error, List<Path> sourceRoots) {
        if (error.kind() == BuildError.Kind.DEPENDENCY) {
            String pom = error.file() != null ? error.file() : POM;
            return Files.isRegularFile(project.resolve(pom)) ? Optional.of(pom) : Optional.empty();
        }
        if (error.file() != null && Files.isRegularFile(project.resolve(error.file()))) {
            return Optional.of(error.file());
        }
        if (error.file() != null) {
            Optional<String> inRoot = inSourceRoots(error.file(), sourceRoots);
            if (inRoot.isPresent()) {
                return inRoot;
            }
        }
        if (error.kind() == BuildError.Kind.TEST) {
            return testClassFile(error, sourceRoots);
        }
        return Optional.empty();
    }

    /**
     * Project files for the types {@code file} uses: types named in the error first, then in the order they
     * appear. Library types (not in the project) are skipped.
     */
    List<String> relatedFiles(String file, BuildError error, List<Path> sourceRoots) {
        ParseResult<CompilationUnit> result = parser.parse(read(file));
        if (result.getResult().isEmpty()) {
            return List.of();
        }
        CompilationUnit unit = result.getResult().get();
        String packageName = unit.getPackageDeclaration().map(p -> p.getNameAsString()).orElse("");
        Map<String, String> imports = new LinkedHashMap<>();
        for (ImportDeclaration declaration : unit.getImports()) {
            if (!declaration.isStatic() && !declaration.isAsterisk()) {
                imports.put(declaration.getName().getIdentifier(), declaration.getNameAsString());
            }
        }

        Set<String> names = new LinkedHashSet<>();
        unit.findAll(ClassOrInterfaceType.class).stream()
                .sorted(Comparator.comparing((Node node) -> node.getBegin().map(p -> p.line).orElse(0))
                        .thenComparing(node -> node.getBegin().map(p -> p.column).orElse(0)))
                .forEach(type -> names.add(outermost(type)));
        String errorText = error.message() + " " + (error.symbol() == null ? "" : error.symbol());
        List<String> ordered = new ArrayList<>(names.stream().filter(name -> mentions(errorText, name)).toList());
        names.stream().filter(name -> !ordered.contains(name)).forEach(ordered::add);

        List<String> related = new ArrayList<>();
        for (String name : ordered) {
            String qualified = imports.getOrDefault(name, packageName.isEmpty() ? name : packageName + "." + name);
            Optional<String> path = inSourceRoots(qualified.replace('.', '/') + ".java", sourceRoots);
            if (path.isPresent() && !path.get().equals(file) && !related.contains(path.get())) {
                related.add(path.get());
                if (related.size() == MAX_RELATED_FILES) {
                    break;
                }
            }
        }
        return related;
    }

    /** {@code src/main/java}, {@code src/test/java} and their Kotlin twins, in the project and its modules. */
    List<Path> sourceRoots() {
        try (Stream<Path> paths = Files.walk(project, SOURCE_ROOT_SEARCH_DEPTH)) {
            return paths.filter(Files::isDirectory)
                    .filter(path -> !path.toString().contains("/target/") && !path.toString().contains("/.git/"))
                    .filter(path -> SOURCE_ROOTS.stream().anyMatch(path::endsWith))
                    .sorted()
                    .toList();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private Optional<String> inSourceRoots(String relativeSource, List<Path> sourceRoots) {
        return sourceRoots.stream()
                .map(root -> root.resolve(relativeSource))
                .filter(Files::isRegularFile)
                .map(path -> project.relativize(path).toString())
                .findFirst();
    }

    /** {@code Map.Entry} and {@code JsonInclude.Include} are found through their outermost type. */
    private static String outermost(ClassOrInterfaceType type) {
        ClassOrInterfaceType current = type;
        while (current.getScope().isPresent()) {
            current = current.getScope().get();
        }
        return current.getNameAsString();
    }

    private static boolean mentions(String text, String name) {
        return text.matches("(?s).*\\b" + java.util.regex.Pattern.quote(name) + "\\b.*");
    }

    private String read(String relative) {
        try {
            return Files.readString(project.resolve(relative), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
