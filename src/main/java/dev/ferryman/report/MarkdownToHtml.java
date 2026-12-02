package dev.ferryman.report;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Turns the small Markdown subset the report uses into HTML: headings, paragraphs, {@code ---}, tables, bullet,
 * numbered and checkbox lists (one level of nesting, indented), and inline code, bold and italic. All text is
 * escaped, so nothing in a WHY line or the model's summary can add markup or scripts. Anything else stays text.
 */
public final class MarkdownToHtml {

    private static final Pattern HEADING = Pattern.compile("^(#{1,3}) (.+)$");
    private static final Pattern ITEM = Pattern.compile("^( *)(?:([-*])|(\\d+)[.)]) (.*)$");
    private static final Pattern CHECKBOX = Pattern.compile("^\\[([ xX])] (.*)$");
    private static final Pattern CODE = Pattern.compile("`([^`]+)`");
    private static final Pattern BOLD = Pattern.compile("\\*\\*(.+?)\\*\\*");
    private static final Pattern ITALIC = Pattern.compile("(?<![\\w])_(.+?)_(?![\\w])");

    private MarkdownToHtml() {}

    public static String convert(String markdown) {
        List<String> lines = markdown.lines().toList();
        StringBuilder html = new StringBuilder();
        int i = 0;
        while (i < lines.size()) {
            String line = lines.get(i);
            Matcher heading = HEADING.matcher(line);
            if (line.isBlank()) {
                i++;
            } else if (heading.matches()) {
                int level = heading.group(1).length();
                html.append("<h").append(level).append(">").append(inline(heading.group(2))).append("</h")
                        .append(level).append(">\n");
                i++;
            } else if (line.strip().equals("---")) {
                html.append("<hr>\n");
                i++;
            } else if (line.startsWith("|")) {
                i = table(lines, i, html);
            } else if (ITEM.matcher(line).matches() && ITEM.matcher(line).replaceAll("$1").isEmpty()) {
                i = list(lines, i, html);
            } else {
                List<String> paragraph = new ArrayList<>();
                while (i < lines.size() && !lines.get(i).isBlank() && !startsBlock(lines.get(i))) {
                    paragraph.add(lines.get(i).strip());
                    i++;
                }
                html.append("<p>").append(inline(String.join(" ", paragraph))).append("</p>\n");
            }
        }
        return html.toString();
    }

    private static boolean startsBlock(String line) {
        return HEADING.matcher(line).matches() || line.startsWith("|") || line.strip().equals("---")
                || (ITEM.matcher(line).matches() && !line.startsWith(" "));
    }

    private static int table(List<String> lines, int start, StringBuilder html) {
        html.append("<table>\n");
        int i = start;
        boolean header = true;
        while (i < lines.size() && lines.get(i).startsWith("|")) {
            String line = lines.get(i++);
            if (line.matches("^\\|[-|: ]+\\|?$")) {
                continue;
            }
            List<String> cells = cells(line);
            String tag = header ? "th" : "td";
            html.append("<tr>");
            cells.forEach(cell -> html.append("<").append(tag).append(">").append(inline(cell)).append("</")
                    .append(tag).append(">"));
            html.append("</tr>\n");
            header = false;
        }
        html.append("</table>\n");
        return i;
    }

    private static List<String> cells(String line) {
        String inner = line.strip();
        inner = inner.substring(1, inner.endsWith("|") && inner.length() > 1 ? inner.length() - 1 : inner.length());
        List<String> cells = new ArrayList<>();
        for (String cell : inner.split("\\|", -1)) {
            cells.add(cell.strip());
        }
        return cells;
    }

    /** A top-level list; indented items and lines belong to the item above them. */
    private static int list(List<String> lines, int start, StringBuilder html) {
        boolean ordered = ITEM.matcher(lines.get(start)).replaceAll("$3").length() > 0;
        html.append(ordered ? "<ol>\n" : "<ul>\n");
        int i = start;
        while (i < lines.size()) {
            Matcher item = ITEM.matcher(lines.get(i));
            if (!item.matches() || !item.group(1).isEmpty()) {
                break;
            }
            html.append("<li>").append(itemText(item.group(4)));
            i++;
            List<String> nested = new ArrayList<>();
            while (i < lines.size() && lines.get(i).startsWith(" ") && !lines.get(i).isBlank()) {
                nested.add(lines.get(i).strip());
                i++;
            }
            if (!nested.isEmpty()) {
                boolean nestedOrdered = ITEM.matcher(nested.get(0)).matches()
                        && !ITEM.matcher(nested.get(0)).replaceAll("$3").isEmpty();
                html.append(nestedOrdered ? "\n<ol>\n" : "\n<ul>\n");
                for (String line : nested) {
                    Matcher sub = ITEM.matcher(line);
                    html.append("<li>").append(sub.matches() ? itemText(sub.group(4)) : inline(line)).append("</li>\n");
                }
                html.append(nestedOrdered ? "</ol>\n" : "</ul>\n");
            }
            html.append("</li>\n");
        }
        html.append(ordered ? "</ol>\n" : "</ul>\n");
        return i;
    }

    private static String itemText(String text) {
        Matcher checkbox = CHECKBOX.matcher(text);
        if (checkbox.matches()) {
            return "<input type=\"checkbox\" disabled" + (checkbox.group(1).isBlank() ? "" : " checked") + "> "
                    + inline(checkbox.group(2));
        }
        return inline(text);
    }

    /** Escapes, then applies code spans (whose content is left alone), bold and italic. */
    static String inline(String text) {
        StringBuilder out = new StringBuilder();
        Matcher code = CODE.matcher(text);
        int last = 0;
        while (code.find()) {
            out.append(emphasis(escape(text.substring(last, code.start()))));
            out.append("<code>").append(escape(code.group(1))).append("</code>");
            last = code.end();
        }
        out.append(emphasis(escape(text.substring(last))));
        return out.toString();
    }

    private static String emphasis(String escaped) {
        String bold = BOLD.matcher(escaped).replaceAll("<strong>$1</strong>");
        return ITALIC.matcher(bold).replaceAll("<em>$1</em>");
    }

    public static String escape(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;")
                .replace("'", "&#39;");
    }
}
