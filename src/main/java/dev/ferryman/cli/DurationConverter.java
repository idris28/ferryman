package dev.ferryman.cli;

import java.time.Duration;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import picocli.CommandLine.ITypeConverter;
import picocli.CommandLine.TypeConversionException;

/**
 * Converts human-friendly durations such as {@code 90s}, {@code 15m} or {@code 1h} into a {@link Duration}.
 * Only a single positive whole number followed by {@code s}, {@code m} or {@code h} is accepted.
 */
public final class DurationConverter implements ITypeConverter<Duration> {

    private static final Pattern FORMAT = Pattern.compile("(\\d+)([smh])");

    @Override
    public Duration convert(String value) {
        Matcher matcher = FORMAT.matcher(value == null ? "" : value.trim().toLowerCase());
        if (!matcher.matches()) {
            throw invalid(value);
        }
        long amount;
        try {
            amount = Long.parseLong(matcher.group(1));
        } catch (NumberFormatException e) {
            throw invalid(value);
        }
        if (amount <= 0) {
            throw new TypeConversionException("'" + value + "' must be greater than zero");
        }
        return switch (matcher.group(2)) {
            case "s" -> Duration.ofSeconds(amount);
            case "m" -> Duration.ofMinutes(amount);
            case "h" -> Duration.ofHours(amount);
            default -> throw invalid(value);
        };
    }

    private static TypeConversionException invalid(String value) {
        return new TypeConversionException(
                "'" + value + "' is not a valid duration; use a number followed by s, m or h, e.g. 90s, 15m, 1h");
    }
}
