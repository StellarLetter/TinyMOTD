package me.stellarletter.tinymotd.paper;

import me.stellarletter.tinymotd.MotdConfig;
import org.bukkit.util.CachedServerIcon;

import java.util.List;

/**
 * 一次加载得到的配置与已缓存的图标。整体不可变并作为快照替换，
 * 保证服务器列表 Ping 线程不会看到半新半旧的状态。
 */
public record MotdSnapshot(MotdConfig config, List<CachedServerIcon> icons) {

    public MotdSnapshot {
        icons = List.copyOf(icons);
    }

    /** 内置默认值（不含自定义图标）；配置损坏时兜底使用。 */
    public static MotdSnapshot defaults() {
        return new MotdSnapshot(MotdConfig.defaults(), List.of());
    }
}
