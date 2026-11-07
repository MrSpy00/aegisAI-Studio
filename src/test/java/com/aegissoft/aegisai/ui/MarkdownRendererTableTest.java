package com.aegissoft.aegisai.ui;

import javafx.application.Platform;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

class MarkdownRendererTableTest {

    @BeforeAll
    static void initJavaFX() throws Exception {
        try {
            CountDownLatch latch = new CountDownLatch(1);
            Platform.startup(latch::countDown);
            assertTrue(latch.await(5, TimeUnit.SECONDS));
        } catch (IllegalStateException ignored) {
        }
    }

    @Test
    @DisplayName("MarkdownRenderer correctly parses markdown table into ScrollPane and GridPane with ColumnConstraints")
    void rendersMarkdownTableWithColumnConstraints() {
        String md = """
                | Kategori | Bilgi (Web-Arama Ciktilarindan Dogrudan) |
                |---|---|
                | Kimligi | aegisSoft (MrSpy00) siber guvenlik arastirmacisi |
                | Uzmanlik | Linux, ofansif guvenlik |
                """;
        VBox rendered = MarkdownRenderer.render(md);
        assertNotNull(rendered);
        assertFalse(rendered.getChildren().isEmpty());

        boolean hasTable = rendered.getChildren().stream()
                .anyMatch(n -> n instanceof ScrollPane sp && sp.getContent() instanceof GridPane gp && gp.getColumnConstraints().size() == 2);
        assertTrue(hasTable, "MarkdownRenderer should produce a ScrollPane containing a GridPane with column constraints");
    }
}
