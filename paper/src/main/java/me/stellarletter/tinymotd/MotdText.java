package me.stellarletter.tinymotd;

/** 占位符替换（纯 Java，无 Minecraft 依赖）。 */
public final class MotdText {

    private MotdText() {
    }

    public static String expand(String raw, int online, int max, String version) {
        return raw
                .replace("{online}", Integer.toString(online))
                .replace("{max}", Integer.toString(max))
                .replace("{version}", version == null ? "" : version);
    }
}
