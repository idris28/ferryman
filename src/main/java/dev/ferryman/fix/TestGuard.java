package dev.ferryman.fix;

import com.github.javaparser.JavaParser;
import com.github.javaparser.ParseResult;
import com.github.javaparser.ParserConfiguration;
import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.Node;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.body.TypeDeclaration;
import com.github.javaparser.ast.expr.AnnotationExpr;
import com.github.javaparser.ast.expr.MemberValuePair;
import com.github.javaparser.ast.expr.MethodCallExpr;
import com.github.javaparser.ast.expr.NormalAnnotationExpr;
import com.github.javaparser.ast.stmt.AssertStmt;
import com.github.javaparser.ast.stmt.ExpressionStmt;
import com.github.javaparser.ast.stmt.Statement;
import com.github.javaparser.printer.configuration.DefaultConfigurationOption;
import com.github.javaparser.printer.configuration.DefaultPrinterConfiguration;
import com.github.javaparser.printer.configuration.DefaultPrinterConfiguration.ConfigOption;
import com.github.javaparser.printer.configuration.PrinterConfiguration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Refuses a change to a test source file that weakens a test. Compares the file before and after the patch:
 *
 * <ul>
 *   <li>every test method ({@code @Test}, {@code @ParameterizedTest}, ...) must still exist as a test;</li>
 *   <li>no {@code @Disabled*}, {@code @Enabled*} or {@code @Ignore} may be added, and no {@code assume*} call;</li>
 *   <li>every statement that asserts, verifies or expects must still be there. Type names may change (imports
 *       and type renames are allowed), but literals and everything else must be identical;</li>
 *   <li>test configuration counts as an assertion: {@code @SpringBootTest(properties = ...)},
 *       {@code @TestPropertySource} and {@code @ActiveProfiles} must not change.</li>
 * </ul>
 */
public final class TestGuard {

    private static final Set<String> TEST_ANNOTATIONS =
            Set.of("Test", "ParameterizedTest", "RepeatedTest", "TestFactory", "TestTemplate");
    private static final Pattern DISABLING = Pattern.compile("^(Disabled.*|Enabled.*|Ignore)$");
    private static final Pattern CHECK_CALL =
            Pattern.compile("^(assert.*|verify.*|expect.*|andExpect|fail|then|should.*)$");
    private static final Pattern ASSUME_CALL = Pattern.compile("^(assume.*|assuming.*)$");
    private static final Set<String> CONFIG_ANNOTATIONS = Set.of("TestPropertySource", "ActiveProfiles");

    private static final Pattern LITERAL = Pattern.compile("\"(?:\\\\.|[^\"\\\\])*\"|'(?:\\\\.|[^'\\\\])*'");
    private static final Pattern TYPE_NAME = Pattern.compile("\\b[A-Z][A-Za-z0-9_$]*\\b");

    private final JavaParser parser =
            new JavaParser(new ParserConfiguration().setLanguageLevel(ParserConfiguration.LanguageLevel.JAVA_21));
    private final PrinterConfiguration printer =
            new DefaultPrinterConfiguration().removeOption(new DefaultConfigurationOption(ConfigOption.PRINT_COMMENTS));

    /** Test sources are the .java files under src/test/. */
    public static boolean isTestSource(String path) {
        return path.endsWith(".java") && underSrcTest(path);
    }

    /** Kotlin files under src/test/, which this guard can't read, so a fix may not change them. */
    public static boolean isKotlinTestSource(String path) {
        return (path.endsWith(".kt") || path.endsWith(".kts")) && underSrcTest(path);
    }

    private static boolean underSrcTest(String path) {
        return path.startsWith("src/test/") || path.contains("/src/test/");
    }

    /**
     * @param path   for messages
     * @param before the committed content
     * @param after  the content after the patch
     * @return why the change weakens a test, or empty when it doesn't
     */
    public Optional<String> check(String path, String before, String after) {
        Optional<CompilationUnit> old = parse(before);
        Optional<CompilationUnit> now = parse(after);
        if (old.isEmpty() || now.isEmpty()) {
            return Optional.of(path + ": can't be checked because it doesn't parse "
                    + (old.isEmpty() ? "before" : "after") + " the patch");
        }

        Map<String, Integer> testsAfter = count(testMethods(now.get()));
        for (String test : testMethods(old.get())) {
            if (testsAfter.merge(test, -1, Integer::sum) < 0) {
                return Optional.of(path + ": removes test " + test);
            }
        }
        Optional<String> added = firstNew(disabling(old.get()), disabling(now.get()));
        if (added.isPresent()) {
            return Optional.of(path + ": disables a test with " + added.get());
        }
        added = firstNew(calls(old.get(), ASSUME_CALL), calls(now.get(), ASSUME_CALL));
        if (added.isPresent()) {
            return Optional.of(path + ": adds an assumption that can skip a test: " + added.get());
        }
        Optional<String> lost = firstMissing(checks(old.get()), checks(now.get()));
        if (lost.isPresent()) {
            return Optional.of(path + ": removes or changes a check: " + lost.get());
        }
        List<String> configBefore = configuration(old.get());
        List<String> configAfter = configuration(now.get());
        lost = firstMissing(configBefore, configAfter).or(() -> firstNew(configBefore, configAfter));
        if (lost.isPresent()) {
            return Optional.of(path + ": changes test configuration: " + lost.get());
        }
        return Optional.empty();
    }

    private Optional<CompilationUnit> parse(String source) {
        ParseResult<CompilationUnit> result = parser.parse(source);
        return result.isSuccessful() ? result.getResult() : Optional.empty();
    }

    /** {@code Outer.Inner#method(Type)} for every method carrying a test annotation. */
    private static List<String> testMethods(CompilationUnit unit) {
        List<String> tests = new ArrayList<>();
        for (MethodDeclaration method : unit.findAll(MethodDeclaration.class)) {
            if (method.getAnnotations().stream().anyMatch(a -> TEST_ANNOTATIONS.contains(a.getName().getIdentifier()))) {
                tests.add(owner(method) + "#" + method.getSignature().asString());
            }
        }
        return tests;
    }

    /** Disabling annotations with where they sit, e.g. {@code OrderTest#a() @Disabled("later")}. */
    private List<String> disabling(CompilationUnit unit) {
        List<String> found = new ArrayList<>();
        for (AnnotationExpr annotation : unit.findAll(AnnotationExpr.class)) {
            if (DISABLING.matcher(annotation.getName().getIdentifier()).matches()) {
                found.add(where(annotation) + " " + annotation.toString(printer));
            }
        }
        return found;
    }

    private List<String> calls(CompilationUnit unit, Pattern names) {
        List<String> found = new ArrayList<>();
        for (MethodCallExpr call : unit.findAll(MethodCallExpr.class)) {
            if (names.matcher(call.getNameAsString()).matches()) {
                found.add(normalize(call.toString(printer)));
            }
        }
        return found;
    }

    /** Statements that check something, normalized so only type-name changes are tolerated. */
    private List<String> checks(CompilationUnit unit) {
        List<String> found = new ArrayList<>();
        for (Statement statement : unit.findAll(Statement.class)) {
            boolean check = statement instanceof AssertStmt
                    || (statement instanceof ExpressionStmt expression
                            && expression.getExpression().findAll(MethodCallExpr.class).stream()
                                    .anyMatch(call -> CHECK_CALL.matcher(call.getNameAsString()).matches()));
            if (check) {
                found.add(normalize(statement.toString(printer)));
            }
        }
        return found;
    }

    /** {@code @SpringBootTest} properties, {@code @TestPropertySource} and {@code @ActiveProfiles}, normalized. */
    private List<String> configuration(CompilationUnit unit) {
        List<String> found = new ArrayList<>();
        for (AnnotationExpr annotation : unit.findAll(AnnotationExpr.class)) {
            String name = annotation.getName().getIdentifier();
            if (CONFIG_ANNOTATIONS.contains(name)) {
                // Keep the annotation's own name readable; normalize only its arguments.
                String text = annotation.toString(printer);
                found.add(where(annotation) + " @" + name + normalize(text.substring(text.indexOf(name) + name.length())));
            } else if (name.equals("SpringBootTest") && annotation instanceof NormalAnnotationExpr normal) {
                for (MemberValuePair pair : normal.getPairs()) {
                    if (pair.getNameAsString().equals("properties")) {
                        found.add(where(annotation) + " @SpringBootTest(properties = "
                                + normalize(pair.getValue().toString(printer)) + ")");
                    }
                }
            }
        }
        return found;
    }

    /** Type names become {@code T}; string and char literals stay exactly as they are. */
    static String normalize(String code) {
        StringBuilder result = new StringBuilder();
        Matcher literal = LITERAL.matcher(code);
        int last = 0;
        while (literal.find()) {
            result.append(TYPE_NAME.matcher(code.substring(last, literal.start())).replaceAll("T"));
            result.append(literal.group());
            last = literal.end();
        }
        result.append(TYPE_NAME.matcher(code.substring(last)).replaceAll("T"));
        return result.toString().replaceAll("\\s+", " ").strip();
    }

    private static Optional<String> firstNew(List<String> before, List<String> after) {
        return firstMissing(after, before);
    }

    /** The first entry of {@code before} that {@code after} no longer has (as a multiset). */
    private static Optional<String> firstMissing(List<String> before, List<String> after) {
        Map<String, Integer> remaining = count(after);
        for (String entry : before) {
            if (remaining.merge(entry, -1, Integer::sum) < 0) {
                return Optional.of(entry);
            }
        }
        return Optional.empty();
    }

    private static Map<String, Integer> count(List<String> entries) {
        Map<String, Integer> counts = new HashMap<>();
        entries.forEach(entry -> counts.merge(entry, 1, Integer::sum));
        return counts;
    }

    private static String where(AnnotationExpr annotation) {
        return annotation.getParentNode()
                .map(parent -> parent instanceof MethodDeclaration method
                        ? owner(method) + "#" + method.getSignature().asString()
                        : parent instanceof TypeDeclaration<?> type ? qualified(type) : "")
                .orElse("");
    }

    private static String owner(MethodDeclaration method) {
        return method.findAncestor(TypeDeclaration.class).map(TestGuard::qualified).orElse("");
    }

    private static String qualified(TypeDeclaration<?> type) {
        StringBuilder name = new StringBuilder(type.getNameAsString());
        Optional<Node> parent = type.getParentNode();
        while (parent.isPresent()) {
            if (parent.get() instanceof TypeDeclaration<?> outer) {
                name.insert(0, outer.getNameAsString() + ".");
            }
            parent = parent.get().getParentNode();
        }
        return name.toString();
    }
}
