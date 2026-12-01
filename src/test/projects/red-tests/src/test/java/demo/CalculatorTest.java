package demo;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

class CalculatorTest {

    @Test
    void adds() {
        assertEquals(4, 2 + 2);
    }

    @Test
    void failsAnAssertion() {
        assertEquals(5, 2 + 2);
    }

    @Test
    void throwsUnexpectedly() {
        throw new IllegalStateException("boom");
    }

    @Test
    @Disabled("not ready")
    void skipped() {
    }
}
