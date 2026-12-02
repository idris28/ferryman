package dev.ferryman.fix;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Gives a model's diff the line endings of the files it changes. The model writes LF; {@code git apply} then
 * refuses a file with CRLF lines because the context doesn't match. Each context and removed line gets the ending
 * of the line it matches in the file (files can mix CRLF and LF), and each added line the ending of the line next
 * to it, so CRLF files stay CRLF. Files with only LF lines, and files not found, are left alone.
 */
public final class LineEndings {

    private static final Pattern HUNK = Pattern.compile("^@@ -(\\d+)(?:,\\d+)? \\+\\d+(?:,\\d+)? @@.*$");

    private LineEndings() {}

    /**
     * @param patch    a unified diff with LF line ends ({@code PatchRules.normalize} output)
     * @param contents a file's current content by its path in the patch (without {@code a/} or {@code b/})
     */
    public static String adapt(String patch, Function<String, Optional<String>> contents) {
        List<String> out = new ArrayList<>();
        List<String> lines = List.of(patch.split("\n", -1));
        List<Line> file = null;
        int i = 0;
        while (i < lines.size()) {
            String line = lines.get(i);
            if (line.startsWith("--- ")) {
                file = null;
                out.add(line);
                i++;
                continue;
            }
            if (line.startsWith("+++ ")) {
                String path = line.substring(4).split("\t")[0].strip().replaceFirst("^b/", "");
                file = contents.apply(path).filter(text -> text.contains("\r\n")).map(LineEndings::lines).orElse(null);
                out.add(line);
                i++;
                continue;
            }
            Matcher hunk = HUNK.matcher(line);
            if (!hunk.matches() || file == null) {
                out.add(line);
                i++;
                continue;
            }
            out.add(line);
            int end = i + 1;
            // The empty string after the patch's final newline is not a hunk line.
            while (end < lines.size() && isBody(lines.get(end)) && !isFinalEmptyLine(lines, end)) {
                end++;
            }
            out.addAll(adaptHunk(lines.subList(i + 1, end), file, Integer.parseInt(hunk.group(1))));
            i = end;
        }
        return String.join("\n", out);
    }

    private static boolean isFinalEmptyLine(List<String> lines, int index) {
        return index == lines.size() - 1 && lines.get(index).isEmpty();
    }

    private static boolean isBody(String line) {
        return line.startsWith(" ") || line.startsWith("-") && !line.startsWith("--- ")
                || line.startsWith("+") && !line.startsWith("+++ ") || line.startsWith("\\") || line.isEmpty();
    }

    /** A file line without its ending, and whether it ends with CRLF. */
    record Line(String text, boolean crlf) {}

    static List<Line> lines(String content) {
        List<Line> lines = new ArrayList<>();
        for (String raw : content.split("\n", -1)) {
            lines.add(raw.endsWith("\r") ? new Line(raw.substring(0, raw.length() - 1), true) : new Line(raw, false));
        }
        return lines;
    }

    private static List<String> adaptHunk(List<String> body, List<Line> file, int hintStart) {
        // An empty line in a hunk body is a context line whose leading space got lost.
        List<String> old = new ArrayList<>();
        for (String line : body) {
            if (line.startsWith(" ") || line.startsWith("-") || line.isEmpty()) {
                old.add(line.isEmpty() ? "" : line.substring(1));
            }
        }
        int start = find(old, file, hintStart - 1);
        boolean majorityCrlf = file.stream().filter(Line::crlf).count() * 2 >= file.size() - 1;

        List<String> out = new ArrayList<>();
        int at = start;
        boolean previous = majorityCrlf;
        for (int k = 0; k < body.size(); k++) {
            String line = body.get(k);
            boolean crlf;
            if (line.startsWith("\\")) {
                out.add(line);
                continue;
            } else if (line.startsWith("+")) {
                crlf = start >= 0 ? nextOldEnding(body, k, file, at, previous) : majorityCrlf;
            } else {
                crlf = start >= 0 && at < file.size() ? file.get(at).crlf() : majorityCrlf;
                at++;
                previous = crlf;
            }
            out.add(crlf ? line + "\r" : line);
        }
        return out;
    }

    /** An added line takes the ending of the line before it, or the next old line's at the top of a hunk. */
    private static boolean nextOldEnding(List<String> body, int k, List<Line> file, int at, boolean previous) {
        boolean atTop = body.subList(0, k).stream().noneMatch(l -> l.startsWith(" ") || l.startsWith("-") || l.isEmpty());
        if (atTop && at < file.size()) {
            return file.get(at).crlf();
        }
        return previous;
    }

    /** Where the hunk's old lines are in the file: nearest match to the header's line number, or -1. */
    static int find(List<String> old, List<Line> file, int hint) {
        if (old.isEmpty()) {
            return -1;
        }
        int best = -1;
        for (int start = 0; start + old.size() <= file.size(); start++) {
            if (matches(old, file, start) && (best < 0 || Math.abs(start - hint) < Math.abs(best - hint))) {
                best = start;
            }
        }
        return best;
    }

    private static boolean matches(List<String> old, List<Line> file, int start) {
        for (int k = 0; k < old.size(); k++) {
            if (!file.get(start + k).text().stripTrailing().equals(old.get(k).stripTrailing())) {
                return false;
            }
        }
        return true;
    }
}
