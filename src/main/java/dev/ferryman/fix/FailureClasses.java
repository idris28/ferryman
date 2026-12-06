package dev.ferryman.fix;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The failure classes from {@code docs/failure-classes.md}: the summary table (who fixes each class, which
 * pom.xml and test-file edits are allowed) and each class's section (signals and guidance).
 */
public final class FailureClasses {

    public static final String UNKNOWN = "UNKNOWN";

    static final String RESOURCE = "/docs/failure-classes.md";

    private static final Pattern SUMMARY_ROW = Pattern.compile("^\\|\\s*`([A-Z0-9_]+)`\\s*\\|(.*)\\|\\s*$");
    private static final Pattern SECTION_HEADING = Pattern.compile("^## ([A-Z0-9_]+)\\s*$");

    /** How Ferryman deals with a class, from the "Fixed by" column. */
    public enum Handling {
        /** The fix agent tries it. */
        AI,
        /** Not a code problem: reported, never patched (ENVIRONMENT). */
        REPORT_ONLY,
        /** Fixed by a non-AI step Ferryman doesn't have yet (FORMATTING): reported as blocked. */
        NOT_BUILT,
        /** A person must decide (UNSUPPORTED_COMPONENT): reported as blocked. */
        NEEDS_PERSON
    }

    /**
     * One class.
     *
     * @param fixedBy       the summary table's "Fixed by" cell
     * @param pomEdits      the "pom.xml edits" cell
     * @param testFileEdits the "Test-file edits" cell
     * @param section       the class's whole section, the guidance given to the fix agent
     * @param signals       the section's "Signals" list, given to the classifier
     */
    public record FailureClass(
            String name, String fixedBy, String pomEdits, String testFileEdits, String section, String signals) {

        public FailureClass {
            Objects.requireNonNull(name, "name");
            Objects.requireNonNull(fixedBy, "fixedBy");
            Objects.requireNonNull(pomEdits, "pomEdits");
            Objects.requireNonNull(testFileEdits, "testFileEdits");
            Objects.requireNonNull(section, "section");
            Objects.requireNonNull(signals, "signals");
        }

        public Handling handling() {
            String text = fixedBy.toLowerCase();
            if (text.startsWith("nobody")) {
                return Handling.REPORT_ONLY;
            }
            if (text.contains("no ai")) {
                return Handling.NOT_BUILT;
            }
            if (text.contains("human")) {
                return Handling.NEEDS_PERSON;
            }
            return text.contains("ai") ? Handling.AI : Handling.NEEDS_PERSON;
        }

        public boolean pomEditAllowed() {
            return pomEdits.startsWith("Yes");
        }

        /**
         * The section's "Options" list, joined with "; " (what a person can choose when this class is blocked),
         * or "" when it has none.
         */
        public String options() {
            return String.join("; ", listAfter(section, "**Options**").lines()
                    .map(line -> line.strip().replaceFirst("^-\\s*", "")).filter(line -> !line.isEmpty()).toList());
        }

        /** The text for the fix prompt's "pom.xml edits allowed" section. */
        public String pomRule() {
            return pomEditAllowed() ? pomEdits.replaceFirst("^Yes:\\s*", "").strip() : "None";
        }
    }

    private final Map<String, FailureClass> classes;

    private FailureClasses(Map<String, FailureClass> classes) {
        this.classes = classes;
    }

    /** The copy packed into the jar. */
    public static FailureClasses bundled() {
        try (InputStream in = FailureClasses.class.getResourceAsStream(RESOURCE)) {
            if (in == null) {
                throw new IllegalStateException(RESOURCE + " is missing from the classpath");
            }
            return parse(new String(in.readAllBytes(), StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    static FailureClasses parse(String markdown) {
        List<String> lines = markdown.lines().toList();
        Map<String, String[]> summary = new LinkedHashMap<>();
        for (String line : lines) {
            Matcher row = SUMMARY_ROW.matcher(line);
            if (row.matches()) {
                String[] cells = row.group(2).split("\\|", -1);
                if (cells.length < 3) {
                    throw new IllegalArgumentException("Summary row has too few cells: " + line);
                }
                summary.put(row.group(1), new String[] {cells[0].strip(), cells[1].strip(), cells[2].strip()});
            }
        }
        Map<String, String> sections = sections(lines);

        Map<String, FailureClass> classes = new LinkedHashMap<>();
        summary.forEach((name, cells) -> {
            String section = sections.get(name);
            if (section == null) {
                throw new IllegalArgumentException("Class " + name + " is in the summary but has no section");
            }
            classes.put(name, new FailureClass(name, cells[0], cells[1], cells[2], section, signals(section)));
        });
        if (!classes.containsKey(UNKNOWN)) {
            throw new IllegalArgumentException("failure-classes.md must define " + UNKNOWN);
        }
        return new FailureClasses(classes);
    }

    public Optional<FailureClass> get(String name) {
        return Optional.ofNullable(classes.get(name));
    }

    public FailureClass unknown() {
        return classes.get(UNKNOWN);
    }

    public List<FailureClass> all() {
        return List.copyOf(classes.values());
    }

    /** Every class name and its signals, for the classify prompt. */
    public String forClassifier() {
        StringBuilder text = new StringBuilder();
        for (FailureClass failureClass : classes.values()) {
            text.append("### ").append(failureClass.name()).append('\n').append(failureClass.signals()).append("\n\n");
        }
        return text.toString().strip();
    }

    private static Map<String, String> sections(List<String> lines) {
        Map<String, String> sections = new LinkedHashMap<>();
        String current = null;
        List<String> body = new ArrayList<>();
        for (String line : lines) {
            Matcher heading = SECTION_HEADING.matcher(line);
            if (heading.matches() || line.startsWith("## ")) {
                if (current != null) {
                    sections.put(current, clean(body));
                }
                current = heading.matches() ? heading.group(1) : null;
                body.clear();
            } else if (current != null) {
                body.add(line);
            }
        }
        if (current != null) {
            sections.put(current, clean(body));
        }
        return sections;
    }

    /** The lines under **Signals** up to the next bold heading; for a class without one, its first paragraph. */
    static String signals(String section) {
        if (!section.lines().toList().contains("**Signals**")) {
            return section.split("\\n\\s*\\n", 2)[0].strip();
        }
        return listAfter(section, "**Signals**");
    }

    /** The lines under a bold heading line such as {@code **Options**}, up to the next one; "" when missing. */
    static String listAfter(String section, String heading) {
        List<String> lines = section.lines().toList();
        int start = lines.indexOf(heading);
        if (start < 0) {
            return "";
        }
        List<String> list = new ArrayList<>();
        for (int i = start + 1; i < lines.size() && !lines.get(i).startsWith("**"); i++) {
            list.add(lines.get(i));
        }
        return String.join("\n", list).strip();
    }

    private static String clean(List<String> body) {
        String text = String.join("\n", body).strip();
        return text.endsWith("---") ? text.substring(0, text.length() - 3).strip() : text;
    }
}
