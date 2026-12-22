package me.stellarletter.tinymotd.paper;

import me.stellarletter.tinymotd.MotdParser;
import me.stellarletter.tinymotd.MotdText;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.Style;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;

/**
 * 把 {@link MotdParser} 的样式片段转成 Adventure {@link Component}
 * （Paper 侧替代 Fabric 的 {@code MotdComponent}）。
 */
public final class PaperMotdComponent {

    private PaperMotdComponent() {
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

        Component root = Component.empty();
        for (MotdParser.Run run : MotdParser.parseRuns(expanded)) {
            Style.Builder style = Style.style();
            if (run.color() != null) {
                style.color(TextColor.color(run.color()));
            }
            if (run.bold()) {
                style.decorate(TextDecoration.BOLD);
            }
            if (run.italic()) {
                style.decorate(TextDecoration.ITALIC);
            }
            if (run.underlined()) {
                style.decorate(TextDecoration.UNDERLINED);
            }
            if (run.strikethrough()) {
                style.decorate(TextDecoration.STRIKETHROUGH);
            }
            if (run.obfuscated()) {
                style.decorate(TextDecoration.OBFUSCATED);
            }
            root = root.append(Component.text(run.text(), style.build()));
        }
        return root;
    }
}
