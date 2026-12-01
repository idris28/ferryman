package dev.ferryman.errors;

import java.util.List;
import java.util.Objects;

/**
 * Errors that share one root cause, e.g. the same missing package in several files, or several tests failing
 * on the same broken application context.
 *
 * @param rootCause what all errors in the group come down to
 * @param errors    the errors, in output order; never empty
 */
public record ErrorGroup(String rootCause, List<BuildError> errors) {

    public ErrorGroup {
        Objects.requireNonNull(rootCause, "rootCause");
        errors = List.copyOf(errors);
        if (errors.isEmpty()) {
            throw new IllegalArgumentException("a group has at least one error");
        }
    }

    public BuildError.Kind kind() {
        return errors.get(0).kind();
    }

    public int size() {
        return errors.size();
    }
}
