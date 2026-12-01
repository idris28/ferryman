package demo.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class SlugsTest {

    @Test
    void lowercases() {
        assertEquals("abc", Slugs.slug("ABC"));
    }

    @Test
    void replacesSpaces() {
        assertEquals("a-b", Slugs.slug("a b"));
    }

    @Test
    void trims() {
        assertEquals("a", Slugs.slug("  a  "));
    }
}
