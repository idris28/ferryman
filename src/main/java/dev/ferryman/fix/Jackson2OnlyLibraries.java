package dev.ferryman.fix;

import dev.ferryman.errors.BuildError;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Finds compile errors caused by a library that only accepts Jackson 2 types (JACKSON2_ONLY_LIBRARY), without
 * asking the model: a Jackson 2/3 type mismatch ({@code tools.jackson} against {@code com.fasterxml.jackson}, or
 * a library method that won't take a {@code tools.jackson} argument) in a file that imports a library listed in
 * {@value #RESOURCE}. Moving such a call site to Jackson 3 isn't possible, so a person has to choose.
 */
public final class Jackson2OnlyLibraries {

    public static final String CLASS = "JACKSON2_ONLY_LIBRARY";
    static final String RESOURCE = "/jackson2-only-libraries.txt";

    private static final Pattern IMPORT = Pattern.compile("(?m)^\\s*import\\s+(?:static\\s+)?([\\w.]+)");

    /** Package prefix to library name, in file order. */
    private final Map<String, String> libraries;

    private Jackson2OnlyLibraries(Map<String, String> libraries) {
        this.libraries = Map.copyOf(libraries);
    }

    public static Jackson2OnlyLibraries bundled() {
        try (InputStream in = Jackson2OnlyLibraries.class.getResourceAsStream(RESOURCE)) {
            if (in == null) {
                throw new IllegalStateException(RESOURCE + " is missing from the classpath");
            }
            return parse(new String(in.readAllBytes(), StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    static Jackson2OnlyLibraries parse(String text) {
        Map<String, String> libraries = new LinkedHashMap<>();
        for (String line : text.lines().map(String::strip).toList()) {
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }
            String[] parts = line.split("\\s+", 2);
            if (parts.length < 2) {
                throw new IllegalArgumentException("Expected '<package> <name>': " + line);
            }
            libraries.put(parts[0], parts[1].strip());
        }
        return new Jackson2OnlyLibraries(libraries);
    }

    /**
     * The library behind {@code error}, if it is a Jackson 2/3 mismatch in {@code source} (the failing file) and
     * that file imports a listed library.
     */
    public Optional<String> library(BuildError error, String source) {
        if (error.kind() != BuildError.Kind.COMPILE || source == null || !isJacksonMismatch(error.message())) {
            return Optional.empty();
        }
        Matcher imports = IMPORT.matcher(source);
        while (imports.find()) {
            String imported = imports.group(1);
            for (Map.Entry<String, String> library : libraries.entrySet()) {
                if (imported.equals(library.getKey()) || imported.startsWith(library.getKey() + ".")) {
                    return Optional.of(library.getValue());
                }
            }
        }
        return Optional.empty();
    }

    /**
     * {@code incompatible types: tools.jackson.databind.JsonNode cannot be converted to com.fasterxml...} or
     * {@code no suitable method found for fromJson(String,tools.jackson.databind.ObjectMapper)}.
     */
    static boolean isJacksonMismatch(String message) {
        if (message == null || !message.contains("tools.jackson")) {
            return false;
        }
        return message.contains("com.fasterxml.jackson") || message.contains("no suitable method")
                || message.contains("incompatible types") || message.contains("cannot be applied");
    }
}
