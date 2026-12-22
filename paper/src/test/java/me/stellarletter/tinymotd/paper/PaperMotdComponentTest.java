package me.stellarletter.tinymotd.paper;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PaperMotdComponentTest {

    private static String plain(Component component) {
        StringBuilder out = new StringBuilder();
        appendPlain(component, out);
        return out.toString();
    }

    private static void appendPlain(Component component, StringBuilder out) {
        if (component instanceof TextComponent text) {
            out.append(text.content());
        }
        for (Component child : component.children()) {
            appendPlain(child, out);
        }
    }

    private static List<Component> children(Component component) {
        return component.children();
    }

    @Test
    void expandsPlaceholders() {
        Component rendered = PaperMotdComponent.render("在线 {online}/{max} | {version}", 3, 20, "Paper 26.4");
        assertEquals("在线 3/20 | Paper 26.4", plain(rendered));
    }

    @Test
    void keepsNewlines() {
        Component rendered = PaperMotdComponent.render("第一行\n第二行", 0, 1, "26.4");
        assertEquals("第一行\n第二行", plain(rendered));
    }

    @Test
    void emptyTextRendersNoRuns() {
        Component rendered = PaperMotdComponent.render("", 0, 1, "26.4");
        assertEquals("", plain(rendered));
        assertTrue(children(rendered).isEmpty());
    }

    @Test
    void appliesLegacyColorAndFormats() {
        Component rendered = PaperMotdComponent.render("&a&lHi", 0, 1, "26.4");
        List<Component> runs = children(rendered);
        assertEquals(1, runs.size());
        Component run = runs.get(0);
        assertEquals("Hi", ((TextComponent) run).content());
        assertEquals(TextColor.color(0x55FF55), run.color());
        assertEquals(TextDecoration.State.TRUE, run.decoration(TextDecoration.BOLD));
    }

    @Test
    void appliesLegacyFormatCodes() {
        Component rendered = PaperMotdComponent.render("&mS&nU&oI&kO", 0, 1, "26.4");
        List<Component> runs = children(rendered);
        assertEquals(4, runs.size());
        assertEquals(TextDecoration.State.TRUE, runs.get(0).decoration(TextDecoration.STRIKETHROUGH));
        assertEquals(TextDecoration.State.TRUE, runs.get(1).decoration(TextDecoration.UNDERLINED));
        assertEquals(TextDecoration.State.TRUE, runs.get(2).decoration(TextDecoration.ITALIC));
        assertEquals(TextDecoration.State.TRUE, runs.get(3).decoration(TextDecoration.OBFUSCATED));
    }

    @Test
    void appliesHexColor() {
        Component rendered = PaperMotdComponent.render("&#FF8800X", 0, 1, "26.4");
        List<Component> runs = children(rendered);
        assertEquals(1, runs.size());
        assertEquals(0xFF8800, ((TextColor) runs.get(0).color()).value());
    }

    @Test
    void appliesGradientColors() {
        Component rendered = PaperMotdComponent.render(
                "<gradient:#ff0000:#0000ff>AB</gradient>", 0, 1, "26.4");
        List<Component> runs = children(rendered);
        assertEquals(2, runs.size());
        assertEquals("A", ((TextComponent) runs.get(0)).content());
        assertEquals(0xFF0000, ((TextColor) runs.get(0).color()).value());
        assertEquals("B", ((TextComponent) runs.get(1)).content());
        assertEquals(0x0000FF, ((TextColor) runs.get(1).color()).value());
    }

    @Test
    void colorCodeResetsFormatting() {
        Component rendered = PaperMotdComponent.render("&l&aA", 0, 1, "26.4");
        List<Component> runs = children(rendered);
        assertEquals(1, runs.size());
        assertEquals(0x55FF55, ((TextColor) runs.get(0).color()).value());
        assertEquals(TextDecoration.State.NOT_SET, runs.get(0).decoration(TextDecoration.BOLD));
    }
}
