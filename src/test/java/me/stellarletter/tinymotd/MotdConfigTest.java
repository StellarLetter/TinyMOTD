package me.stellarletter.tinymotd;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MotdConfigTest {

    @TempDir
    Path dir;

    private Path write(String json) throws Exception {
        Path file = dir.resolve(MotdConfig.FILE_NAME);
        Files.writeString(file, json, StandardCharsets.UTF_8);
        return file;
    }

    @Test
    void createsDefaultFileWhenMissing() throws Exception {
        Path file = dir.resolve("nested").resolve(MotdConfig.FILE_NAME);
        MotdConfig config = MotdConfig.load(file);
        assertTrue(Files.exists(file));
        assertTrue(config.enabled());
        assertTrue(config.random());
        assertEquals(2, config.motds().size());
        assertTrue(config.motds().get(0).contains("COSMOS SMP"));
        assertTrue(config.motds().get(0).contains("\n"));
        assertTrue(config.icons().isEmpty());
        assertTrue(config.randomIcons());
    }

    @Test
    void acceptsSingleString() throws Exception {
        MotdConfig config = MotdConfig.load(write("{\"motd\":\"Hello\"}"));
        assertTrue(config.enabled());
        assertTrue(config.random());
        assertEquals(List.of("Hello"), config.motds());
        assertTrue(config.icons().isEmpty());
        assertTrue(config.randomIcons());
    }

    @Test
    void parsesArrayAndFlags() throws Exception {
        MotdConfig config = MotdConfig.load(write(
                "{\"enabled\":false,\"random\":false,\"motd\":[\"A\",\"B\"]}"));
        assertFalse(config.enabled());
        assertFalse(config.random());
        assertEquals(List.of("A", "B"), config.motds());
        assertTrue(config.icons().isEmpty());
    }

    @Test
    void parsesIconsAndRandomIcons() throws Exception {
        MotdConfig config = MotdConfig.load(write(
                "{\"motd\":\"A\",\"icons\":[\"icons/a.png\",\"icons/b.png\"],\"randomIcons\":false}"));
        assertEquals(List.of("icons/a.png", "icons/b.png"), config.icons());
        assertFalse(config.randomIcons());
    }

    @Test
    void acceptsSingleIconString() throws Exception {
        MotdConfig config = MotdConfig.load(write(
                "{\"motd\":\"A\",\"icons\":\"server-icon.png\"}"));
        assertEquals(List.of("server-icon.png"), config.icons());
        assertTrue(config.randomIcons());
    }

    @Test
    void toleratesUtf8Bom() throws Exception {
        MotdConfig config = MotdConfig.load(write("\uFEFF{\"motd\":\"Hi\"}"));
        assertEquals(List.of("Hi"), config.motds());
    }

    @Test
    void rejectsMissingMotd() throws Exception {
        assertThrows(IllegalArgumentException.class,
                () -> MotdConfig.load(write("{\"enabled\":true}")));
    }

    @Test
    void rejectsEmptyArray() throws Exception {
        assertThrows(IllegalArgumentException.class,
                () -> MotdConfig.load(write("{\"motd\":[]}")));
    }

    @Test
    void rejectsNonStringEntry() throws Exception {
        assertThrows(IllegalArgumentException.class,
                () -> MotdConfig.load(write("{\"motd\":[\"A\",1]}")));
    }

    @Test
    void rejectsBlankEntry() throws Exception {
        assertThrows(IllegalArgumentException.class,
                () -> MotdConfig.load(write("{\"motd\":[\"A\",\"   \"]}")));
    }

    @Test
    void rejectsTooLongEntry() throws Exception {
        String longMotd = "a".repeat(MotdConfig.MAX_LENGTH + 1);
        assertThrows(IllegalArgumentException.class,
                () -> MotdConfig.load(write("{\"motd\":[\"" + longMotd + "\"]}")));
    }

    @Test
    void rejectsInvalidJson() throws Exception {
        assertThrows(IllegalArgumentException.class,
                () -> MotdConfig.load(write("{")));
    }

    @Test
    void rejectsNonBooleanEnabled() throws Exception {
        assertThrows(IllegalArgumentException.class,
                () -> MotdConfig.load(write("{\"enabled\":\"yes\",\"motd\":\"A\"}")));
    }

    @Test
    void rejectsInvalidIconsField() throws Exception {
        assertThrows(IllegalArgumentException.class,
                () -> MotdConfig.load(write("{\"motd\":\"A\",\"icons\":123}")));
    }

    @Test
    void rejectsNonStringIconEntry() throws Exception {
        assertThrows(IllegalArgumentException.class,
                () -> MotdConfig.load(write("{\"motd\":\"A\",\"icons\":[\"a.png\",1]}")));
    }

    @Test
    void rejectsBlankIconPath() throws Exception {
        assertThrows(IllegalArgumentException.class,
                () -> MotdConfig.load(write("{\"motd\":\"A\",\"icons\":[\"a.png\",\"  \"]}")));
    }

    @Test
    void rejectsTooLongIconPath() throws Exception {
        String longPath = "i".repeat(MotdConfig.MAX_ICON_PATH_LENGTH + 1);
        assertThrows(IllegalArgumentException.class,
                () -> MotdConfig.load(write("{\"motd\":\"A\",\"icons\":[\"" + longPath + "\"]}")));
    }

    @Test
    void rejectsTooManyIcons() throws Exception {
        StringBuilder json = new StringBuilder("{\"motd\":\"A\",\"icons\":[");
        for (int i = 0; i <= MotdConfig.MAX_ICON_ENTRIES; i++) {
            if (i > 0) {
                json.append(',');
            }
            json.append("\"icon").append(i).append(".png\"");
        }
        json.append("]}");
        assertThrows(IllegalArgumentException.class,
                () -> MotdConfig.load(write(json.toString())));
    }

    @Test
    void rejectsNonBooleanRandomIcons() throws Exception {
        assertThrows(IllegalArgumentException.class,
                () -> MotdConfig.load(write("{\"motd\":\"A\",\"randomIcons\":\"yes\"}")));
    }

    @Test
    void defaultJsonRoundTrips() throws Exception {
        MotdConfig config = MotdConfig.load(write(MotdConfig.defaultJson()));
        assertEquals(2, config.motds().size());
        assertTrue(config.enabled());
        assertTrue(config.random());
        assertTrue(config.icons().isEmpty());
        assertTrue(config.randomIcons());
    }
}
