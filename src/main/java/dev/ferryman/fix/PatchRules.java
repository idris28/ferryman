package dev.ferryman.fix;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Checks on a model's diff before it touches the worktree. The diff is untrusted input: it may only modify
 * existing text files inside the project.
 */
final class PatchRules {

    private static final Pattern DIFF_GIT = Pattern.compile("^diff --git (\\S+) (\\S+)$");
    private static final List<String> FORBIDDEN_HEADERS = List.of(
            "new file mode", "deleted file mode", "old mode", "new mode", "rename from", "rename to",
            "copy from", "copy to", "similarity index", "GIT binary patch", "Binary files");

    private PatchRules() {}

    /**
     * Gives file headers the {@code a/} and {@code b/} prefixes git expects, for models that leave them out.
     * Only the {@code ---}/{@code +++} pair that starts a file is touched.
     */
    static String normalize(String diff) {
        List<String> lines = new ArrayList<>(List.of(diff.split("\n", -1)));
        for (int i = 0; i + 1 < lines.size(); i++) {
            String minus = lines.get(i);
            String plus = lines.get(i + 1);
            if (minus.startsWith("--- ") && plus.startsWith("+++ ")) {
                lines.set(i, "--- " + prefixed(minus.substring(4).strip(), "a/"));
                lines.set(i + 1, "+++ " + prefixed(plus.substring(4).strip(), "b/"));
                i++;
            }
        }
        return String.join("\n", lines);
    }

    /** Paths the diff changes, relative to the project, or the reason it may not be applied at all. */
    static Result files(String diff) {
        return files(diff, Set.of());
    }

    /**
     * @param creatable paths the patch may create (offered as new files); every other file must exist already, and no
     *                  file may be deleted
     */
    static Result files(String diff, Set<String> creatable) {
        Set<String> files = new LinkedHashSet<>();
        boolean creating = false;
        for (String line : diff.split("\n")) {
            for (String header : FORBIDDEN_HEADERS) {
                if (line.startsWith(header) && !(header.equals("new file mode") && !creatable.isEmpty())) {
                    return Result.rejected("patch may only modify existing text files (found '" + header + "')");
                }
            }
            Matcher diffGit = DIFF_GIT.matcher(line);
            if (diffGit.matches()) {
                String from = strip(diffGit.group(1), "a/");
                String to = strip(diffGit.group(2), "b/");
                if (!from.equals(to)) {
                    return Result.rejected("patch renames " + from + " to " + to);
                }
            }
            if (line.startsWith("--- ") || line.startsWith("+++ ")) {
                String path = line.substring(4).strip();
                if (path.equals("/dev/null")) {
                    if (line.startsWith("--- ") && !creatable.isEmpty()) {
                        creating = true;
                        continue;
                    }
                    return Result.rejected("patch creates or deletes a file");
                }
                String relative = strip(strip(path, "a/"), "b/");
                if (creating) {
                    creating = false;
                    if (!line.startsWith("+++ ") || !creatable.contains(relative)) {
                        return Result.rejected("patch creates " + relative + ", which was not offered as a new file");
                    }
                }
                Optional<String> unsafe = unsafe(relative);
                if (unsafe.isPresent()) {
                    return Result.rejected(unsafe.get());
                }
                files.add(relative);
            }
        }
        if (files.isEmpty()) {
            return Result.rejected("patch changes no files");
        }
        return new Result(List.copyOf(files), Optional.empty());
    }

    /** The files a diff changes, or why it is refused. */
    record Result(List<String> files, Optional<String> rejection) {

        static Result rejected(String reason) {
            return new Result(List.of(), Optional.of(reason));
        }
    }

    private static Optional<String> unsafe(String path) {
        if (path.startsWith("/") || path.contains("\\") || path.matches("^[A-Za-z]:.*")) {
            return Optional.of("patch uses an absolute path: " + path);
        }
        for (String segment : path.split("/")) {
            if (segment.equals("..") || segment.equals(".git")) {
                return Optional.of("patch reaches outside the project: " + path);
            }
        }
        return Optional.empty();
    }

    private static String prefixed(String path, String prefix) {
        if (path.equals("/dev/null") || path.startsWith(prefix)) {
            return path;
        }
        return prefix + path;
    }

    private static String strip(String path, String prefix) {
        return path.startsWith(prefix) ? path.substring(prefix.length()) : path;
    }
}
