package dev.ferryman.errors;

import java.util.List;
import java.util.TreeSet;
import java.util.stream.Collectors;

/** A {@link BuildError} while it is still being assembled from output lines. */
final class Draft {

    BuildError.Kind kind;
    String file;
    Integer line;
    Integer column;
    String symbol;
    String message;

    /** Indexes of the output lines that belong to this error; the excerpt keeps them in output order. */
    final TreeSet<Integer> lines = new TreeSet<>();

    /** Set when this draft's lines were merged into another error, so it is not reported itself. */
    Draft absorbedInto;

    Draft(BuildError.Kind kind, String message) {
        this.kind = kind;
        this.message = message;
    }

    void absorbInto(Draft target) {
        target.lines.addAll(lines);
        lines.clear();
        absorbedInto = target;
    }

    BuildError build(List<String> output) {
        String excerpt = lines.stream().map(output::get).collect(Collectors.joining("\n"));
        return new BuildError(kind, file, line, column, symbol, message, excerpt);
    }
}
