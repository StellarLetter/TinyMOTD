package me.stellarletter.tinymotd;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * {@code config/tinymotd.json} 的读取与校验（纯 Java，无 Minecraft 依赖）。
 *
 * <pre>{@code
 * {
 *   "enabled": true,
 *   "random": true,
 *   "motd": ["第一套", "第二套"],
 *   "icons": ["icons/event.png"],
 *   "randomIcons": true
 * }
 * }</pre>
 */
public record MotdConfig(boolean enabled, boolean random, List<String> motds,
                         List<String> icons, boolean randomIcons) {

    public static final String FILE_NAME = "tinymotd.json";
    public static final int MAX_ENTRIES = 64;
    public static final int MAX_LENGTH = 512;
    public static final int MAX_ICON_ENTRIES = 32;
    public static final int MAX_ICON_PATH_LENGTH = 512;
    public static final long MAX_FILE_BYTES = 64L * 1024L;

    private static final List<String> DEFAULT_MOTDS = List.of(
            "<gradient:#4facfe:#00f2fe>COSMOS SMP</gradient>\n&7欢迎回来，&f{online}&7/&f{max}&7 人在线",
            "&6&lCOSMOS SMP\n&7搭个友好的小窝，一起玩吧"
    );

    private static final String DEFAULT_JSON = """
            {
              "enabled": true,
              "random": true,
              "motd": [
                "<gradient:#4facfe:#00f2fe>COSMOS SMP</gradient>\\n&7欢迎回来，&f{online}&7/&f{max}&7 人在线",
                "&6&lCOSMOS SMP\\n&7搭个友好的小窝，一起玩吧"
              ],
              "icons": [],
              "randomIcons": true
            }
            """;

    public MotdConfig {
        motds = List.copyOf(motds);
        icons = List.copyOf(icons);
    }

    /** 内置默认值（不读文件）；配置损坏时兜底使用。 */
    public static MotdConfig defaults() {
        return new MotdConfig(true, true, DEFAULT_MOTDS, List.of(), true);
    }

    public static String defaultJson() {
        return DEFAULT_JSON;
    }

    /**
     * 读取配置；文件不存在时写出默认配置。语法或字段不合法时抛
     * {@link IllegalArgumentException}（文件保持原样，不覆盖）。
     */
    public static MotdConfig load(Path file) throws IOException {
        if (!Files.exists(file)) {
            Path parent = file.toAbsolutePath().getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            Files.writeString(file, DEFAULT_JSON, StandardCharsets.UTF_8);
        }
        if (Files.size(file) > MAX_FILE_BYTES) {
            throw new IllegalArgumentException("配置文件过大（上限 " + MAX_FILE_BYTES / 1024 + " KB）");
        }

        String text = Files.readString(file, StandardCharsets.UTF_8);
        if (!text.isEmpty() && text.charAt(0) == '\uFEFF') {
            text = text.substring(1);
        }

        final JsonObject root;
        try {
            JsonElement element = JsonParser.parseString(text);
            if (!element.isJsonObject()) {
                throw new IllegalArgumentException("配置根节点必须是 JSON 对象");
            }
            root = element.getAsJsonObject();
        } catch (JsonParseException e) {
            throw new IllegalArgumentException("JSON 语法错误：" + e.getMessage(), e);
        }

        boolean enabled = bool(root, "enabled", true);
        boolean random = bool(root, "random", true);
        List<String> motds = readMotds(root);
        List<String> icons = readIcons(root);
        boolean randomIcons = bool(root, "randomIcons", true);
        return new MotdConfig(enabled, random, motds, icons, randomIcons);
    }

    private static boolean bool(JsonObject root, String key, boolean fallback) {
        JsonElement element = root.get(key);
        if (element == null || element.isJsonNull()) {
            return fallback;
        }
        if (!element.isJsonPrimitive() || !element.getAsJsonPrimitive().isBoolean()) {
            throw new IllegalArgumentException(key + " 必须是 true 或 false");
        }
        return element.getAsBoolean();
    }

    private static List<String> readMotds(JsonObject root) {
        JsonElement element = root.get("motd");
        if (element == null || element.isJsonNull()) {
            throw new IllegalArgumentException("缺少 motd 字段");
        }

        List<String> raw = new ArrayList<>();
        if (element.isJsonPrimitive() && element.getAsJsonPrimitive().isString()) {
            raw.add(element.getAsString());
        } else if (element.isJsonArray()) {
            for (JsonElement item : element.getAsJsonArray()) {
                if (!item.isJsonPrimitive() || !item.getAsJsonPrimitive().isString()) {
                    throw new IllegalArgumentException("motd 数组只能包含字符串");
                }
                raw.add(item.getAsString());
            }
        } else {
            throw new IllegalArgumentException("motd 必须是字符串或字符串数组");
        }

        if (raw.isEmpty()) {
            throw new IllegalArgumentException("motd 不能为空数组");
        }
        if (raw.size() > MAX_ENTRIES) {
            throw new IllegalArgumentException("motd 条目过多（上限 " + MAX_ENTRIES + "）");
        }

        List<String> result = new ArrayList<>(raw.size());
        for (int i = 0; i < raw.size(); i++) {
            String motd = raw.get(i);
            if (motd == null || motd.isBlank()) {
                throw new IllegalArgumentException("motd[" + i + "] 不能为空");
            }
            if (motd.length() > MAX_LENGTH) {
                throw new IllegalArgumentException("motd[" + i + "] 过长（上限 " + MAX_LENGTH + " 字符）");
            }
            result.add(motd);
        }
        return result;
    }

    private static List<String> readIcons(JsonObject root) {
        JsonElement element = root.get("icons");
        if (element == null || element.isJsonNull()) {
            return List.of();
        }

        List<String> raw = new ArrayList<>();
        if (element.isJsonPrimitive() && element.getAsJsonPrimitive().isString()) {
            raw.add(element.getAsString());
        } else if (element.isJsonArray()) {
            for (JsonElement item : element.getAsJsonArray()) {
                if (!item.isJsonPrimitive() || !item.getAsJsonPrimitive().isString()) {
                    throw new IllegalArgumentException("icons 数组只能包含字符串");
                }
                raw.add(item.getAsString());
            }
        } else {
            throw new IllegalArgumentException("icons 必须是字符串或字符串数组");
        }

        if (raw.size() > MAX_ICON_ENTRIES) {
            throw new IllegalArgumentException("icons 条目过多（上限 " + MAX_ICON_ENTRIES + "）");
        }

        List<String> result = new ArrayList<>(raw.size());
        for (int i = 0; i < raw.size(); i++) {
            String icon = raw.get(i);
            if (icon == null || icon.isBlank()) {
                throw new IllegalArgumentException("icons[" + i + "] 不能为空");
            }
            if (icon.length() > MAX_ICON_PATH_LENGTH) {
                throw new IllegalArgumentException("icons[" + i + "] 路径过长（上限 " + MAX_ICON_PATH_LENGTH + " 字符）");
            }
            result.add(icon);
        }
        return result;
    }
}
