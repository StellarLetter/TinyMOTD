package me.stellarletter.tinymotd.paper;

import com.destroystokyo.paper.event.server.PaperServerListPingEvent;
import me.stellarletter.tinymotd.MotdConfig;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.util.CachedServerIcon;

import java.util.concurrent.ThreadLocalRandom;
import java.util.random.RandomGenerator;

/**
 * 通过 Paper 的 Server List Ping 事件替换 MOTD 与 favicon（不再使用 Mixin）。
 *
 * <p>Paper 在网络线程中触发该事件，可能与其它线程并发；处理器只读取不可变的
 * {@link MotdSnapshot}、在内存中渲染并选取已缓存的图标，不做文件 I/O，也不访问
 * 世界或玩家实体。原版生成的人数、版本、安全聊天、contact 等字段保持不动。</p>
 */
public final class ServerListPingListener implements Listener {

    private final TinyMOTDPlugin plugin;

    public ServerListPingListener(TinyMOTDPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.NORMAL)
    public void onServerListPing(PaperServerListPingEvent event) {
        apply(event, plugin.snapshot(), ThreadLocalRandom.current());
    }

    /**
     * 把配置应用到一次 Ping：{@code enabled=false} 时完全不改事件；
     * 没有配置图标时保留事件原有的 favicon。
     */
    static void apply(PaperServerListPingEvent event, MotdSnapshot snapshot, RandomGenerator random) {
        MotdConfig config = snapshot.config();
        if (!config.enabled()) {
            return;
        }

        String raw = MotdSelection.pickMotd(config, random);
        event.motd(PaperMotdComponent.render(
                raw, event.getNumPlayers(), event.getMaxPlayers(), event.getVersion()));

        CachedServerIcon icon = MotdSelection.pickIcon(snapshot.icons(), config.randomIcons(), random);
        if (icon != null) {
            event.setServerIcon(icon);
        }
    }
}
