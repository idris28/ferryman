package dev.ferryman.fix;

import dev.ferryman.errors.BuildError;
import dev.ferryman.fix.FailureClasses.FailureClass;
import dev.ferryman.runstore.Attempt;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Everything the fix agent gets for one error.
 *
 * @param error            the error to fix
 * @param errorKey         its identity, for the run store
 * @param failureClass     its class, with guidance and pom rule
 * @param editableFiles    path relative to the project -> content; the only files a patch may change
 *                         (includes pom.xml when the class allows pom edits)
 * @param relatedFiles     path -> content of project files the failing file uses; read-only
 * @param previousAttempts earlier fix attempts for this error that were not kept
 * @param pomRule          what the agent may change in pom.xml, from {@link EditPolicy#pomRule}
 * @param secretsMasked    how many values {@link SecretMasker} replaced in the file contents
 * @param newFiles         editable files that don't exist yet and that a patch may create
 */
public record FixContext(
        BuildError error,
        String errorKey,
        FailureClass failureClass,
        Map<String, String> editableFiles,
        Map<String, String> relatedFiles,
        List<Attempt> previousAttempts,
        String pomRule,
        int secretsMasked,
        Set<String> newFiles) {

    /** A context whose files held no secrets. */
    public FixContext(BuildError error, String errorKey, FailureClass failureClass, Map<String, String> editableFiles,
            Map<String, String> relatedFiles, List<Attempt> previousAttempts, String pomRule) {
        this(error, errorKey, failureClass, editableFiles, relatedFiles, previousAttempts, pomRule, 0, Set.of());
    }

    /** A context without new files. */
    public FixContext(BuildError error, String errorKey, FailureClass failureClass, Map<String, String> editableFiles,
            Map<String, String> relatedFiles, List<Attempt> previousAttempts, String pomRule, int secretsMasked) {
        this(error, errorKey, failureClass, editableFiles, relatedFiles, previousAttempts, pomRule, secretsMasked,
                Set.of());
    }

    public FixContext {
        Objects.requireNonNull(error, "error");
        Objects.requireNonNull(errorKey, "errorKey");
        Objects.requireNonNull(failureClass, "failureClass");
        editableFiles = Collections.unmodifiableMap(new LinkedHashMap<>(editableFiles));
        relatedFiles = Collections.unmodifiableMap(new LinkedHashMap<>(relatedFiles));
        previousAttempts = List.copyOf(previousAttempts);
        Objects.requireNonNull(pomRule, "pomRule");
        newFiles = newFiles == null ? Set.of() : Set.copyOf(newFiles);
        if (!editableFiles.keySet().containsAll(newFiles)) {
            throw new IllegalArgumentException("New files must be editable: " + newFiles);
        }
    }

    /** Paths a patch may touch. */
    public Set<String> allowedFiles() {
        return Collections.unmodifiableSet(new LinkedHashSet<>(editableFiles.keySet()));
    }

    /** Every file whose content goes into the prompt, for the run store. */
    public List<String> filesSent() {
        List<String> files = new ArrayList<>(editableFiles.keySet());
        files.addAll(relatedFiles.keySet());
        return files;
    }
}
