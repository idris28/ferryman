package demo.app;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

class AppTest {

    @Test
    void starts() {
        assertTrue(true);
    }

    @Test
    @Disabled("slow")
    void slow() {
    }
}
