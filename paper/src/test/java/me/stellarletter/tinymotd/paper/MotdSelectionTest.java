package me.stellarletter.tinymotd.paper;

import me.stellarletter.tinymotd.MotdConfig;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.random.RandomGenerator;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class MotdSelectionTest {

    private static MotdConfig config(boolean random, List<String> motds, boolean randomIcons, List<String> icons) {
        return new MotdConfig(true, random, motds, icons, randomIcons);
    }

    private static RandomGenerator fixed(int value) {
        return new RandomGenerator() {
            @Override
            public long nextLong() {
                return value;
            }

            @Override
            public int nextInt(int bound) {
                return Math.floorMod(value, bound);
            }
        };
    }

    private static RandomGenerator sequence(int... values) {
        Iterator<Integer> iterator = Arrays.stream(values).boxed().iterator();
        return new RandomGenerator() {
            @Override
            public long nextLong() {
                return 0;
            }

            @Override
            public int nextInt(int bound) {
                return Math.floorMod(iterator.next(), bound);
            }
        };
    }

    @Test
    void fixedMotdAlwaysUsesFirstEntry() {
        MotdConfig config = config(false, List.of("A", "B", "C"), false, List.of());
        assertEquals("A", MotdSelection.pickMotd(config, fixed(0)));
        assertEquals("A", MotdSelection.pickMotd(config, fixed(2)));
    }

    @Test
    void randomMotdUsesRandomIndex() {
        MotdConfig config = config(true, List.of("A", "B", "C"), false, List.of());
        assertEquals("A", MotdSelection.pickMotd(config, fixed(0)));
        assertEquals("B", MotdSelection.pickMotd(config, fixed(1)));
        assertEquals("C", MotdSelection.pickMotd(config, fixed(2)));
    }

    @Test
    void singleMotdIgnoresRandomness() {
        MotdConfig config = config(true, List.of("Only"), false, List.of());
        assertEquals("Only", MotdSelection.pickMotd(config, fixed(0)));
    }

    @Test
    void emptyMotdListFallsBackToEmptyString() {
        MotdConfig config = config(true, List.of(), false, List.of());
        assertEquals("", MotdSelection.pickMotd(config, fixed(0)));
    }

    @Test
    void noIconsReturnsNull() {
        assertNull(MotdSelection.pickIcon(List.of(), true, fixed(0)));
    }

    @Test
    void singleIconIgnoresRandomness() {
        assertEquals("a", MotdSelection.pickIcon(List.of("a"), true, fixed(0)));
    }

    @Test
    void fixedIconAlwaysUsesFirstEntry() {
        assertEquals("a", MotdSelection.pickIcon(List.of("a", "b", "c"), false, fixed(2)));
    }

    @Test
    void randomIconUsesRandomIndex() {
        List<String> icons = List.of("a", "b", "c");
        assertEquals("a", MotdSelection.pickIcon(icons, true, fixed(0)));
        assertEquals("b", MotdSelection.pickIcon(icons, true, fixed(1)));
        assertEquals("c", MotdSelection.pickIcon(icons, true, fixed(2)));
    }

    @Test
    void drawsAreIndependent() {
        MotdConfig config = config(true, List.of("A", "B"), true, List.of("a.png", "b.png"));
        RandomGenerator random = sequence(1, 0);
        assertEquals("B", MotdSelection.pickMotd(config, random));
        assertEquals("a.png", MotdSelection.pickIcon(config.icons(), config.randomIcons(), random));
    }
}
