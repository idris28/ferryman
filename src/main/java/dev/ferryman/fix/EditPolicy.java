package dev.ferryman.fix;

import dev.ferryman.fix.FailureClasses.FailureClass;
import java.nio.file.Path;
import java.util.Optional;

/**
 * Which files a fix may change. Shared by {@link ContextBuilder} (what the agent is offered) and
 * {@link PatchVerifier} (what a patch may touch), so the two can't drift apart.
 *
 * <ul>
 *   <li>Never: {@code .env} files, anything under {@code .mvn/} ({@code maven.config} can add -DskipTests).</li>
 *   <li>Only with {@code --allow-build-edits}: {@code .github/} and {@code src/test/resources/} (expected-output
 *       files and test properties).</li>
 *   <li>Test sources: allowed; every change must pass {@link TestGuard}.</li>
 *   <li>pom.xml: by default only the narrow changes {@link PomGuard} allows; wider changes need the flag.</li>
 * </ul>
 */
public final class EditPolicy {

    public static final String POM = "pom.xml";

    private final boolean allowBuildEdits;

    public EditPolicy(boolean allowBuildEdits) {
        this.allowBuildEdits = allowBuildEdits;
    }

    public boolean allowBuildEdits() {
        return allowBuildEdits;
    }

    /** Why {@code path} (relative to the project) may not be edited, or empty when it may. */
    public Optional<String> refusal(String path) {
        String name = Path.of(path).getFileName().toString();
        if (name.equals(".env") || name.startsWith(".env.")) {
            return Optional.of(path + ": .env files are never edited or sent to the model");
        }
        if (hasSegment(path, ".mvn")) {
            return Optional.of(path + ": .mvn/ is never edited (maven.config can skip tests)");
        }
        if (!allowBuildEdits && hasSegment(path, ".github")) {
            return Optional.of(path + ": .github/ changes need --allow-build-edits");
        }
        if (!allowBuildEdits && (path.startsWith("src/test/resources/") || path.contains("/src/test/resources/"))) {
            return Optional.of(path + ": src/test/resources/ changes need --allow-build-edits");
        }
        return Optional.empty();
    }

    /** May the file be sent to the model at all (also read-only)? Never for .env files. */
    public static boolean maySend(String path) {
        String name = Path.of(path).getFileName().toString();
        return !(name.equals(".env") || name.startsWith(".env."));
    }

    /** pom.xml is offered for editing when the class needs pom edits or wider build edits are allowed. */
    public boolean pomEditable(FailureClass failureClass) {
        return allowBuildEdits || failureClass.pomEditAllowed();
    }

    /** May an existing dependency's version change? Only for DEPENDENCY_VERSION, or with the flag. */
    public boolean versionChangesAllowed(FailureClass failureClass) {
        return allowBuildEdits || failureClass.name().equals("DEPENDENCY_VERSION");
    }

    /** The fix prompt's "pom.xml edits allowed" text. */
    public String pomRule(FailureClass failureClass) {
        if (!pomEditable(failureClass)) {
            return "None";
        }
        if (allowBuildEdits) {
            return "Any build change (--allow-build-edits is on), except: changing the Spring Boot parent, adding "
                    + "spring-boot-jackson2, or skipping, excluding or narrowing tests in any way. "
                    + "For this class: " + failureClass.pomRule();
        }
        return "Only these changes: add a spring-boot-starter-* dependency without a version; remove the "
                + "spring-boot-jackson2 dependency"
                + (versionChangesAllowed(failureClass) ? "; change the version of an existing dependency" : "")
                + ". Anything else in pom.xml is rejected. For this class: " + failureClass.pomRule();
    }

    private static boolean hasSegment(String path, String segment) {
        for (String part : path.split("/")) {
            if (part.equals(segment)) {
                return true;
            }
        }
        return false;
    }
}
