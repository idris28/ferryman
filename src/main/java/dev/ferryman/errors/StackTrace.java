package dev.ferryman.errors;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** The parts of a printed Java stack trace that the parser needs. */
record StackTrace(String exception, List<Frame> frames, List<String> causes) {

    /** One {@code at com.example.Foo.bar(Foo.java:12)} line. */
    record Frame(String className, String method, String fileName, Integer line) {

        /** Package-relative source file, e.g. {@code com/example/Foo.java}. */
        String sourcePath() {
            int dot = className.lastIndexOf('.');
            String packagePath = dot < 0 ? "" : className.substring(0, dot).replace('.', '/') + "/";
            return packagePath + fileName;
        }
    }

    private static final Pattern FRAME =
            Pattern.compile("^\\s+at (?:[\\w.$-]+/)*([\\w.$]+)\\.([\\w$<>-]+)\\(([^:)]*)(?::(\\d+))?\\).*$");
    private static final Pattern CAUSE = Pattern.compile("^Caused by: (.*)$");

    /** Frames of these packages are never the app's own code. */
    private static final List<String> LIBRARY_PACKAGES = List.of(
            "java.", "javax.", "jdk.", "sun.", "com.sun.", "jakarta.",
            "org.junit.", "junit.", "org.opentest4j.", "org.assertj.", "org.mockito.", "org.hamcrest.",
            "net.bytebuddy.", "org.apache.maven.", "org.springframework.", "kotlin.", "org.gradle.");

    /**
     * The exception is everything before the first frame or cause, joined into one line: AssertJ and others
     * print multi-line messages with blank lines in them.
     */
    static StackTrace parse(List<String> lines) {
        StringBuilder header = new StringBuilder();
        boolean inHeader = true;
        List<Frame> frames = new ArrayList<>();
        List<String> causes = new ArrayList<>();
        for (String line : lines) {
            Matcher frame = FRAME.matcher(line);
            Matcher cause = CAUSE.matcher(line);
            if (frame.matches() || cause.matches()) {
                inHeader = false;
            }
            if (frame.matches()) {
                frames.add(new Frame(
                        frame.group(1),
                        frame.group(2),
                        frame.group(3),
                        frame.group(4) == null ? null : Integer.valueOf(frame.group(4))));
            } else if (cause.matches()) {
                causes.add(cause.group(1).strip());
            } else if (inHeader && !line.isBlank()) {
                header.append(header.isEmpty() ? "" : " ").append(line.strip());
            }
        }
        return new StackTrace(header.toString(), frames, causes);
    }

    /** The innermost {@code Caused by:}, or the exception itself when there is none. */
    String rootCause() {
        return causes.isEmpty() ? exception : causes.get(causes.size() - 1);
    }

    /**
     * First frame with a source line in one of {@code appPackages}; with no app packages given, the first
     * frame outside well-known libraries.
     */
    Optional<Frame> firstFrameIn(List<String> appPackages) {
        return frames.stream()
                .filter(frame -> frame.line() != null)
                .filter(frame -> appPackages.isEmpty()
                        ? LIBRARY_PACKAGES.stream().noneMatch(frame.className()::startsWith)
                        : appPackages.stream().anyMatch(pkg -> frame.className().startsWith(pkg + ".")))
                .findFirst();
    }
}
