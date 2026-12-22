package me.stellarletter.tinymotd.paper;

import com.destroystokyo.paper.event.server.PaperServerListPingEvent;
import com.destroystokyo.paper.network.StatusClient;
import me.stellarletter.tinymotd.MotdConfig;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import org.bukkit.util.CachedServerIcon;
import org.junit.jupiter.api.Test;

import java.net.InetSocketAddress;
import java.net.SocketAddress;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.random.RandomGenerator;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

class ServerListPingListenerTest {

    private static final CachedServerIcon ORIGINAL_ICON = () -> "vanilla-icon";
    private static final CachedServerIcon ICON_A = () -> "icon-a";
    private static final CachedServerIcon ICON_B = () -> "icon-b";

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

    private static PaperServerListPingEvent event(Component motd, CachedServerIcon icon,
                                                 int online, int max, String version) {
        return new PaperServerListPingEvent(new FakeClient(), motd, online, max, version, 778,
                icon, "contact@example");
    }

    private static MotdSnapshot snapshot(boolean enabled, boolean random, List<String> motds,
                                         boolean randomIcons, List<CachedServerIcon> icons) {
        return new MotdSnapshot(new MotdConfig(enabled, random, motds, List.of(), randomIcons), icons);
    }

    @Test
    void replacesMotdWithPlaceholdersAndKeepsOtherFields() {
        PaperServerListPingEvent event = event(Component.text("Vanilla MOTD"), ORIGINAL_ICON,
                5, 20, "Paper 26.4");
        MotdSnapshot snapshot = snapshot(true, false, List.of("{online}/{max} {version}"),
                false, List.of());

        ServerListPingListener.apply(event, snapshot, fixed(0));

        assertEquals("5/20 Paper 26.4", plain(event.motd()));
        assertEquals(5, event.getNumPlayers());
        assertEquals(20, event.getMaxPlayers());
        assertEquals("Paper 26.4", event.getVersion());
        assertEquals(778, event.getProtocolVersion());
        assertEquals("contact@example", event.getContact());
        assertSame(ORIGINAL_ICON, event.getServerIcon(), "未配置图标时应沿用原版 favicon");
    }

    @Test
    void disabledConfigLeavesPingUntouched() {
        PaperServerListPingEvent event = event(Component.text("Vanilla MOTD"), ORIGINAL_ICON,
                2, 30, "Paper 26.4");
        MotdSnapshot snapshot = snapshot(false, false, List.of("&cCustom"), false, List.of(ICON_A));

        ServerListPingListener.apply(event, snapshot, fixed(0));

        assertEquals("Vanilla MOTD", plain(event.motd()));
        assertSame(ORIGINAL_ICON, event.getServerIcon());
    }

    @Test
    void fixedMotdAndFixedIcon() {
        PaperServerListPingEvent event = event(Component.text("Vanilla MOTD"), ORIGINAL_ICON,
                0, 20, "Paper 26.4");
        MotdSnapshot snapshot = snapshot(true, false, List.of("A", "B"), false, List.of(ICON_A, ICON_B));

        ServerListPingListener.apply(event, snapshot, fixed(1));

        assertEquals("A", plain(event.motd()));
        assertSame(ICON_A, event.getServerIcon());
    }

    @Test
    void randomMotdAndRandomIconUseIndependentDraws() {
        PaperServerListPingEvent event = event(Component.text("Vanilla MOTD"), ORIGINAL_ICON,
                0, 20, "Paper 26.4");
        MotdSnapshot snapshot = snapshot(true, true, List.of("A", "B"), true, List.of(ICON_A, ICON_B));

        ServerListPingListener.apply(event, snapshot, sequence(1, 0));

        assertEquals("B", plain(event.motd()));
        assertSame(ICON_A, event.getServerIcon());
    }

    @Test
    void styledMotdBecomesComponentWithColors() {
        PaperServerListPingEvent event = event(Component.text("Vanilla MOTD"), ORIGINAL_ICON,
                0, 20, "Paper 26.4");
        MotdSnapshot snapshot = snapshot(true, false, List.of("&a&lHi"), false, List.of());

        ServerListPingListener.apply(event, snapshot, fixed(0));

        Component motd = event.motd();
        assertEquals("Hi", plain(motd));
        assertEquals(1, motd.children().size());
        Component run = motd.children().get(0);
        assertEquals(0x55FF55, ((net.kyori.adventure.text.format.TextColor) run.color()).value());
        assertEquals(net.kyori.adventure.text.format.TextDecoration.State.TRUE,
                run.decoration(net.kyori.adventure.text.format.TextDecoration.BOLD));
    }

    private static final class FakeClient implements StatusClient {
        @Override
        public SocketAddress getSocketAddress() {
            return new InetSocketAddress("127.0.0.1", 25565);
        }

        @Override
        public InetSocketAddress getAddress() {
            return new InetSocketAddress("127.0.0.1", 25565);
        }

        @Override
        public int getProtocolVersion() {
            return 778;
        }

        @Override
        public InetSocketAddress getVirtualHost() {
            return null;
        }
    }
}
