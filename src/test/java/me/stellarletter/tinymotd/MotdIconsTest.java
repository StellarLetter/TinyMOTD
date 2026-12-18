package me.stellarletter.tinymotd;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MotdIconsTest {

    @TempDir
    Path dir;

    private Path writeIcon(String relative, int width, int height) throws Exception {
        Path file = dir.resolve(relative);
        Files.createDirectories(file.toAbsolutePath().getParent());
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = image.createGraphics();
        graphics.setColor(new Color(200, 30, 30));
        graphics.fillRect(0, 0, width, height);
        graphics.dispose();
        assertTrue(ImageIO.write(image, "png", file.toFile()));
        return file;
    }

    @Test
    void emptyListLoadsNothing() throws Exception {
        assertTrue(MotdIcons.load(dir, List.of()).isEmpty());
    }

    @Test
    void loadsRelativeAndAbsolutePaths() throws Exception {
        Path first = writeIcon("icons/red.png", 64, 64);
        Path second = writeIcon("other/blue.png", 64, 64);

        List<byte[]> icons = MotdIcons.load(dir, List.of("icons/red.png", second.toAbsolutePath().toString()));

        assertEquals(2, icons.size());
        assertArrayEquals(Files.readAllBytes(first), icons.get(0));
        assertArrayEquals(Files.readAllBytes(second), icons.get(1));
    }

    @Test
    void rejectsMissingFile() {
        assertThrows(IllegalArgumentException.class,
                () -> MotdIcons.load(dir, List.of("icons/missing.png")));
    }

    @Test
    void rejectsNonPngFile() throws Exception {
        Path file = dir.resolve("icons/not-a-png.png");
        Files.createDirectories(file.getParent());
        Files.writeString(file, "not a png", StandardCharsets.UTF_8);
        assertThrows(IllegalArgumentException.class,
                () -> MotdIcons.load(dir, List.of("icons/not-a-png.png")));
    }

    @Test
    void rejectsWrongDimensions() throws Exception {
        writeIcon("icons/small.png", 32, 32);
        assertThrows(IllegalArgumentException.class,
                () -> MotdIcons.load(dir, List.of("icons/small.png")));
    }

    @Test
    void rejectsRectangularIcon() throws Exception {
        writeIcon("icons/wide.png", 64, 32);
        assertThrows(IllegalArgumentException.class,
                () -> MotdIcons.load(dir, List.of("icons/wide.png")));
    }

    @Test
    void rejectsTruncatedPng() throws Exception {
        Path valid = writeIcon("icons/valid.png", 64, 64);
        byte[] bytes = Files.readAllBytes(valid);
        Path truncated = dir.resolve("icons/truncated.png");
        Files.write(truncated, java.util.Arrays.copyOf(bytes, 24));
        assertThrows(IllegalArgumentException.class,
                () -> MotdIcons.load(dir, List.of("icons/truncated.png")));
    }

    @Test
    void rejectsTooLargeFile() throws Exception {
        Path file = dir.resolve("icons/huge.png");
        Files.createDirectories(file.getParent());
        Files.write(file, new byte[(int) MotdIcons.MAX_ICON_BYTES + 1]);
        assertThrows(IllegalArgumentException.class,
                () -> MotdIcons.load(dir, List.of("icons/huge.png")));
    }

    @Test
    void rejectsDirectory() throws Exception {
        Path dirPath = dir.resolve("icons/folder.png");
        Files.createDirectories(dirPath);
        assertThrows(IllegalArgumentException.class,
                () -> MotdIcons.load(dir, List.of("icons/folder.png")));
    }
}
