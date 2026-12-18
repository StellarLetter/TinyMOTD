package me.stellarletter.tinymotd;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * 服务器图标的读取与校验（纯 Java，无 Minecraft 依赖）。
 *
 * <p>相对路径以服务端根目录（{@code server-icon.png} 所在目录）为基准；
 * 每个图标必须是 64x64 的 PNG，单文件不超过 1 MB。</p>
 */
public final class MotdIcons {

    public static final int ICON_SIZE = 64;
    public static final long MAX_ICON_BYTES = 1024L * 1024L;

    private static final byte[] PNG_SIGNATURE = {
            (byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A
    };

    private MotdIcons() {
    }

    /**
     * 按配置顺序读取并校验图标文件。路径不合法、文件缺失/过大、不是 64x64 PNG
     * 都会抛 {@link IllegalArgumentException}。
     */
    public static List<byte[]> load(Path gameDir, List<String> paths) throws IOException {
        if (paths.isEmpty()) {
            return List.of();
        }
        Path base = gameDir.toAbsolutePath().normalize();
        List<byte[]> icons = new ArrayList<>(paths.size());

        for (int i = 0; i < paths.size(); i++) {
            String raw = paths.get(i);
            Path configured;
            try {
                configured = Path.of(raw);
            } catch (RuntimeException e) {
                throw new IllegalArgumentException("icons[" + i + "] 路径非法：" + raw, e);
            }
            Path file = (configured.isAbsolute() ? configured : base.resolve(configured)).normalize();
            if (!Files.isRegularFile(file)) {
                throw new IllegalArgumentException("icons[" + i + "] 文件不存在或不是普通文件：" + file);
            }
            long size = Files.size(file);
            if (size > MAX_ICON_BYTES) {
                throw new IllegalArgumentException("icons[" + i + "] 文件过大（上限 1 MB）：" + file);
            }
            byte[] bytes = Files.readAllBytes(file);
            validatePng(bytes, i, file);
            icons.add(bytes);
        }
        return List.copyOf(icons);
    }

    private static void validatePng(byte[] bytes, int index, Path file) {
        String label = "icons[" + index + "] ";
        if (bytes.length < 24 || !startsWith(bytes, PNG_SIGNATURE)) {
            throw new IllegalArgumentException(label + "不是 PNG 文件：" + file);
        }
        if (!(bytes[12] == 'I' && bytes[13] == 'H' && bytes[14] == 'D' && bytes[15] == 'R')) {
            throw new IllegalArgumentException(label + "缺少 PNG IHDR 块：" + file);
        }
        int width = readInt(bytes, 16);
        int height = readInt(bytes, 20);
        if (width != ICON_SIZE || height != ICON_SIZE) {
            throw new IllegalArgumentException(
                    label + "必须是 64x64 的 PNG（当前 " + width + "x" + height + "）：" + file);
        }
        try {
            BufferedImage image = ImageIO.read(new ByteArrayInputStream(bytes));
            if (image == null) {
                throw new IllegalArgumentException(label + "PNG 无法解码：" + file);
            }
            if (image.getWidth() != ICON_SIZE || image.getHeight() != ICON_SIZE) {
                throw new IllegalArgumentException(label + "PNG 解码后尺寸不是 64x64：" + file);
            }
        } catch (IOException e) {
            throw new IllegalArgumentException(label + "PNG 解码失败：" + e.getMessage(), e);
        }
    }

    private static boolean startsWith(byte[] data, byte[] prefix) {
        for (int i = 0; i < prefix.length; i++) {
            if (data[i] != prefix[i]) {
                return false;
            }
        }
        return true;
    }

    private static int readInt(byte[] data, int offset) {
        return ((data[offset] & 0xFF) << 24)
                | ((data[offset + 1] & 0xFF) << 16)
                | ((data[offset + 2] & 0xFF) << 8)
                | (data[offset + 3] & 0xFF);
    }
}
