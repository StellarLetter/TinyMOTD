package com.cosmos.tinymotd;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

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
    }

    @Test
    void acceptsSingleString() throws Exception {
        MotdConfig config = MotdConfig.load(write("{\"motd\":\"Hello\"}"));
        assertTrue(config.enabled());
        assertTrue(config.random());
        assertEquals(java.util.List.of("Hello"), config.motds());
    }

    @Test
    void parsesArrayAndFlags() throws Exception {
        MotdConfig config = MotdConfig.load(write(
                "{\"enabled\":false,\"random\":false,\"motd\":[\"A\",\"B\"]}"));
        assertFalse(config.enabled());
        assertFalse(config.random());
        assertEquals(java.util.List.of("A", "B"), config.motds());
    }

    @Test
    void toleratesUtf8Bom() throws Exception {
        MotdConfig config = MotdConfig.load(write("\uFEFF{\"motd\":\"Hi\"}"));
        assertEquals(java.util.List.of("Hi"), config.motds());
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
    void defaultJsonRoundTrips() throws Exception {
        MotdConfig config = MotdConfig.load(write(MotdConfig.defaultJson()));
        assertEquals(2, config.motds().size());
        assertTrue(config.enabled());
        assertTrue(config.random());
    }
}
