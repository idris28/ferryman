package dev.ferryman.process;

import java.io.PrintWriter;
import java.util.regex.Pattern;

/**
 * Writes {@code ~} instead of the user's home folder, so console output, logs and published results don't show
 * the user name. Only a whole path part is replaced: with home {@code /Users/ann}, {@code /Users/ann/x} becomes
 * {@code ~/x}, but {@code /Users/anne} stays as it is.
 */
public final class HomeFolder {

    private HomeFolder() {}

    /** {@code text} with the home folder ({@code user.home}) written as {@code ~}. */
    public static String shorten(String text) {
        return shorten(text, System.getProperty("user.home"));
    }

    static String shorten(String text, String home) {
        if (text == null || home == null || home.isBlank() || home.equals("/") || !text.contains(home)) {
            return text;
        }
        String trimmed = home.endsWith("/") ? home.substring(0, home.length() - 1) : home;
        return Pattern.compile(Pattern.quote(trimmed) + "(?![\\w.-])").matcher(text).replaceAll("~");
    }

    /** A writer that passes everything to {@code target} with the home folder written as {@code ~}. */
    public static PrintWriter shortening(PrintWriter target) {
        return new PrintWriter(target) {
            @Override
            public void write(String s, int off, int len) {
                target.write(shorten(s.substring(off, off + len)));
            }

            @Override
            public void write(char[] buf, int off, int len) {
                target.write(shorten(new String(buf, off, len)));
            }
        };
    }
}
