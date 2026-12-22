package me.stellarletter.tinymotd.paper;

import me.stellarletter.tinymotd.MotdConfig;

import java.util.List;
import java.util.random.RandomGenerator;

/** 每次 Ping 的 MOTD 与图标随机选取（纯逻辑，便于单元测试）。 */
public final class MotdSelection {

    private MotdSelection() {
    }

    /**
     * 从配置中选一套 MOTD：{@code random=true} 且有多套时随机，否则固定第一套。
     * 配置校验保证 {@code motds} 非空，这里仍对空列表做兜底。
     */
    public static String pickMotd(MotdConfig config, RandomGenerator random) {
        List<String> motds = config.motds();
        if (motds.isEmpty()) {
            return "";
        }
        if (!config.random() || motds.size() == 1) {
            return motds.get(0);
        }
        return motds.get(random.nextInt(motds.size()));
    }

    /**
     * 选一张已缓存图标：没有图标返回 {@code null}（沿用原版 favicon）；
     * {@code randomIcons=true} 且有多张时随机，否则固定第一张。
     */
    public static <T> T pickIcon(List<T> icons, boolean randomIcons, RandomGenerator random) {
        if (icons.isEmpty()) {
            return null;
        }
        if (!randomIcons || icons.size() == 1) {
            return icons.get(0);
        }
        return icons.get(random.nextInt(icons.size()));
    }
}
