package dev.ferryman.errors;

import dev.ferryman.errors.BuildError.Kind;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Groups {@link BuildError}s that come from the same root cause:
 *
 * <ul>
 *   <li>compile: same message and symbol, e.g. {@code package X does not exist} in several files</li>
 *   <li>test: same Spring test context (later tests only report "failure threshold exceeded" for it), otherwise
 *       the same innermost {@code Caused by:}</li>
 *   <li>dependency: same artifact</li>
 *   <li>other: same message</li>
 * </ul>
 */
public final class ErrorGrouper {

    private static final Pattern TEST_CONTEXT = Pattern.compile("\\b(\\w*ContextConfiguration@[0-9a-f]+)");

    public List<ErrorGroup> group(List<BuildError> errors) {
        Map<String, List<BuildError>> byKey = new LinkedHashMap<>();
        for (BuildError error : errors) {
            byKey.computeIfAbsent(key(error), k -> new ArrayList<>()).add(error);
        }
        return byKey.values().stream().map(members -> new ErrorGroup(rootCause(members), members)).toList();
    }

    static String key(BuildError error) {
        return switch (error.kind()) {
            case COMPILE -> "compile:" + error.message() + "|" + error.symbol();
            case TEST -> {
                Matcher context = TEST_CONTEXT.matcher(error.message());
                yield context.find() ? "context:" + context.group(1) : "cause:" + trace(error).rootCause();
            }
            case DEPENDENCY -> "dependency:" + (error.symbol() != null ? error.symbol() : error.message());
            case OTHER -> "other:" + error.message();
        };
    }

    private static String rootCause(List<BuildError> members) {
        BuildError first = members.get(0);
        if (first.kind() == Kind.TEST) {
            // The innermost cause any member reports; a context's later failures carry no cause of their own.
            return members.stream()
                    .map(ErrorGrouper::trace)
                    .filter(trace -> !trace.causes().isEmpty())
                    .map(StackTrace::rootCause)
                    .findFirst()
                    .orElse(first.message());
        }
        if (first.kind() == Kind.COMPILE && first.symbol() != null && !first.message().contains(first.symbol())) {
            return first.message() + ": " + first.symbol();
        }
        return first.message();
    }

    /** The stack trace part of a test error's excerpt (Maven's own [ERROR] lines left out). */
    private static StackTrace trace(BuildError error) {
        return StackTrace.parse(error.rawExcerpt().lines().filter(line -> !line.startsWith("[")).toList());
    }
}
