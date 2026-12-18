package me.stellarletter.tinymotd;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MotdTextTest {

    @Test
    void expandsAllPlaceholders() {
        assertEquals("3/20 26.4 (3/20)",
                MotdText.expand("{online}/{max} {version} ({online}/{max})", 3, 20, "26.4"));
    }

    @Test
    void nullVersionBecomesEmpty() {
        assertEquals(">", MotdText.expand(">{version}", 0, 1, null));
    }
}
