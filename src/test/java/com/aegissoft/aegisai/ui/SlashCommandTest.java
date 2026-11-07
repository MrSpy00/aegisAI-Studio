package com.aegissoft.aegisai.ui;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.*;

class SlashCommandTest {

    @Test
    @DisplayName("SlashCommand matches queries by command, description, and category case-insensitively")
    void slashCommandMatchesFlexibleQueries() {
        AtomicBoolean executed = new AtomicBoolean(false);
        SlashCommand cmd = new SlashCommand("/compress", "/compress", "Sohbet bağlamını sıkıştırır", "HAFIZA", args -> executed.set(true));

        assertTrue(cmd.matches("/compress"));
        assertTrue(cmd.matches("compress"));
        assertTrue(cmd.matches("COMPRESS"));
        assertTrue(cmd.matches("bağlam"));
        assertTrue(cmd.matches("hafiza"));
        assertFalse(cmd.matches("xyz123random"));

        cmd.action().accept("");
        assertTrue(executed.get());
    }

    @Test
    @DisplayName("SlashCommand rejects null command or description")
    void slashCommandValidatesInput() {
        assertThrows(NullPointerException.class, () -> new SlashCommand(null, "/test", "Açıklama", "GENEL", args -> {}));
        assertThrows(NullPointerException.class, () -> new SlashCommand("/test", "/test", null, "GENEL", args -> {}));
    }
}
