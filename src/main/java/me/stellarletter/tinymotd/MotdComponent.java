package me.stellarletter.tinymotd;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;

/** 把 {@link MotdParser} 的样式片段转成 Minecraft 文本组件。 */
public final class MotdComponent {

    private MotdComponent() {
    }

    /**
     * 替换占位符并解析为组件。
     *
     * @param raw     配置中的原始一行/多行 MOTD
     * @param online  当前在线玩家数
     * @param max     最大玩家数
     * @param version 版本显示文本
     */
    public static Component render(String raw, int online, int max, String version) {
        String expanded = MotdText.expand(raw, online, max, version);

        MutableComponent root = Component.empty();
        for (MotdParser.Run run : MotdParser.parseRuns(expanded)) {
            Style style = Style.EMPTY;
            if (run.color() != null) {
                style = style.withColor(TextColor.fromRgb(run.color()));
            }
            if (run.bold()) {
                style = style.withBold(true);
            }
            if (run.italic()) {
                style = style.withItalic(true);
            }
            if (run.underlined()) {
                style = style.withUnderlined(true);
            }
            if (run.strikethrough()) {
                style = style.withStrikethrough(true);
            }
            if (run.obfuscated()) {
                style = style.withObfuscated(true);
            }
            root.append(Component.literal(run.text()).withStyle(style));
        }
        return root;
    }
}
