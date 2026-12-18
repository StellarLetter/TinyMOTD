package me.stellarletter.tinymotd;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MotdParserTest {

    private static List<MotdParser.Run> parse(String input) {
        return MotdParser.parseRuns(input);
    }

    @Test
    void plainText() {
        List<MotdParser.Run> runs = parse("Hello");
        assertEquals(1, runs.size());
        assertEquals("Hello", runs.get(0).text());
        assertNull(runs.get(0).color());
        assertFalse(runs.get(0).bold());
    }

    @Test
    void emptyInput() {
        assertTrue(parse("").isEmpty());
        assertTrue(parse(null).isEmpty());
    }

    @Test
    void legacyColorAndReset() {
        List<MotdParser.Run> runs = parse("&aA&lB&rC");
        assertEquals(3, runs.size());

        assertEquals("A", runs.get(0).text());
        assertEquals(0x55FF55, runs.get(0).color());
        assertFalse(runs.get(0).bold());

        assertEquals("B", runs.get(1).text());
        assertEquals(0x55FF55, runs.get(1).color());
        assertTrue(runs.get(1).bold());

        assertEquals("C", runs.get(2).text());
        assertNull(runs.get(2).color());
        assertFalse(runs.get(2).bold());
    }

    @Test
    void colorCodeResetsFormatting() {
        List<MotdParser.Run> runs = parse("&l&aA");
        assertEquals(1, runs.size());
        assertEquals(0x55FF55, runs.get(0).color());
        assertFalse(runs.get(0).bold());
    }

    @Test
    void sectionSignWorksToo() {
        List<MotdParser.Run> runs = parse("§cRed");
        assertEquals(1, runs.size());
        assertEquals("Red", runs.get(0).text());
        assertEquals(0xFF5555, runs.get(0).color());
    }

    @Test
    void legacyHexSixAndThreeDigits() {
        List<MotdParser.Run> six = parse("&#ff8800X");
        assertEquals(1, six.size());
        assertEquals("X", six.get(0).text());
        assertEquals(0xFF8800, six.get(0).color());

        List<MotdParser.Run> three = parse("&#f80Y");
        assertEquals(1, three.size());
        assertEquals("Y", three.get(0).text());
        assertEquals(0xFF8800, three.get(0).color());
    }

    @Test
    void invalidLegacyCodeIsLiteral() {
        List<MotdParser.Run> runs = parse("A &z B");
        assertEquals(1, runs.size());
        assertEquals("A &z B", runs.get(0).text());
        assertNull(runs.get(0).color());
    }

    @Test
    void styleFlagsAccumulate() {
        List<MotdParser.Run> runs = parse("&l&o&n&m&kX");
        assertEquals(1, runs.size());
        MotdParser.Run run = runs.get(0);
        assertEquals("X", run.text());
        assertTrue(run.bold());
        assertTrue(run.italic());
        assertTrue(run.underlined());
        assertTrue(run.strikethrough());
        assertTrue(run.obfuscated());
    }

    @Test
    void gradientTwoChars() {
        List<MotdParser.Run> runs = parse("<gradient:#ff0000:#0000ff>AB</gradient>");
        assertEquals(2, runs.size());
        assertEquals("A", runs.get(0).text());
        assertEquals(0xFF0000, runs.get(0).color());
        assertEquals("B", runs.get(1).text());
        assertEquals(0x0000FF, runs.get(1).color());
    }

    @Test
    void gradientMidpoint() {
        List<MotdParser.Run> runs = parse("<gradient:#ff0000:#0000ff>ABC</gradient>");
        assertEquals(3, runs.size());
        assertEquals(0xFF0000, runs.get(0).color());
        assertEquals(0x800080, runs.get(1).color());
        assertEquals(0x0000FF, runs.get(2).color());
    }

    @Test
    void gradientWithThreeStops() {
        List<MotdParser.Run> runs = parse("<gradient:#000000:#ff0000:#ffffff>ABC</gradient>");
        assertEquals(3, runs.size());
        assertEquals(0x000000, runs.get(0).color());
        assertEquals(0xFF0000, runs.get(1).color());
        assertEquals(0xFFFFFF, runs.get(2).color());
    }

    @Test
    void rainbow() {
        List<MotdParser.Run> runs = parse("<rainbow>ABC</rainbow>");
        assertEquals(3, runs.size());
        assertEquals(0xFF0000, runs.get(0).color());
        assertEquals(0x00FF00, runs.get(1).color());
        assertEquals(0x0000FF, runs.get(2).color());
    }

    @Test
    void formatCodesDoNotCountTowardsGradientLength() {
        List<MotdParser.Run> runs = parse("<gradient:#000000:#ffffff>&lAB</gradient>");
        assertEquals(2, runs.size());
        assertEquals("A", runs.get(0).text());
        assertEquals(0x000000, runs.get(0).color());
        assertTrue(runs.get(0).bold());
        assertEquals("B", runs.get(1).text());
        assertEquals(0xFFFFFF, runs.get(1).color());
        assertTrue(runs.get(1).bold());
    }

    @Test
    void resetInsideGradientReturnsToGradientColor() {
        List<MotdParser.Run> runs = parse("<gradient:#000000:#ffffff>&lAB&rC</gradient>");
        assertEquals(3, runs.size());
        assertEquals("A", runs.get(0).text());
        assertEquals(0x000000, runs.get(0).color());
        assertTrue(runs.get(0).bold());
        assertEquals("B", runs.get(1).text());
        assertEquals(0x808080, runs.get(1).color());
        assertTrue(runs.get(1).bold());
        assertEquals("C", runs.get(2).text());
        assertEquals(0xFFFFFF, runs.get(2).color());
        assertFalse(runs.get(2).bold());
    }

    @Test
    void unclosedGradientIsLiteral() {
        String text = "<gradient:#ff0000:#0000ff>ABC";
        List<MotdParser.Run> runs = parse(text);
        assertEquals(1, runs.size());
        assertEquals(text, runs.get(0).text());
        assertNull(runs.get(0).color());
    }

    @Test
    void gradientAcrossUnicodeCodePoints() {
        List<MotdParser.Run> runs = parse("<gradient:#000000:#ffffff>你好</gradient>");
        assertEquals(2, runs.size());
        assertEquals("你", runs.get(0).text());
        assertEquals(0x000000, runs.get(0).color());
        assertEquals("好", runs.get(1).text());
        assertEquals(0xFFFFFF, runs.get(1).color());
    }

    @Test
    void newlineIsKept() {
        List<MotdParser.Run> runs = parse("A\nB");
        assertEquals(1, runs.size());
        assertEquals("A\nB", runs.get(0).text());
    }

    @Test
    void gradientInsideGradientUsesInnerStops() {
        List<MotdParser.Run> runs = parse(
                "<gradient:#000000:#ffffff>A<gradient:#ff0000:#0000ff>BC</gradient>D</gradient>");
        assertEquals(4, runs.size());
        assertEquals("A", runs.get(0).text());
        assertEquals(0x000000, runs.get(0).color());
        assertEquals("B", runs.get(1).text());
        assertEquals(0xFF0000, runs.get(1).color());
        assertEquals("C", runs.get(2).text());
        assertEquals(0x0000FF, runs.get(2).color());
        assertEquals("D", runs.get(3).text());
        assertNotEquals(0x000000, runs.get(3).color());
    }
}
