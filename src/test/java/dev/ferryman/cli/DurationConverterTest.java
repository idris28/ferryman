package dev.ferryman.cli;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import picocli.CommandLine.TypeConversionException;

class DurationConverterTest {

    private final DurationConverter converter = new DurationConverter();

    @Test
    void convertsSecondsMinutesAndHours() {
        assertThat(converter.convert("90s")).isEqualTo(Duration.ofSeconds(90));
        assertThat(converter.convert("15m")).isEqualTo(Duration.ofMinutes(15));
        assertThat(converter.convert("1h")).isEqualTo(Duration.ofHours(1));
    }

    @Test
    void ignoresCaseAndSurroundingWhitespace() {
        assertThat(converter.convert(" 15M ")).isEqualTo(Duration.ofMinutes(15));
    }

    @Test
    void rejectsZero() {
        assertThatThrownBy(() -> converter.convert("0m"))
                .isInstanceOf(TypeConversionException.class)
                .hasMessageContaining("greater than zero");
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "15", "m", "-5m", "1.5h", "15 m", "1h30m", "PT15M", "15d", "99999999999999999999s"})
    void rejectsInvalidFormats(String value) {
        assertThatThrownBy(() -> converter.convert(value)).isInstanceOf(TypeConversionException.class);
    }
}
