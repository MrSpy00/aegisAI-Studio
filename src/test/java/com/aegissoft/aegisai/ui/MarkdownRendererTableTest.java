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

    @Test
    @DisplayName("MarkdownRenderer wraps inline code and clips cells inside 3-column tables to prevent column overlap")
    void clipsAndConstrainsMultiColumnInlineCodeTableCells() {
        String md = """
                | Oneri | Aciklama | Etki |
                |---|---|---|
                | HSTS + CSP | `Strict-Transport-Security: max-age=31536000; includeSubDomains` ve `Content-Security-Policy: default-src 'self'` ekle. | Man-in-the-Middle ve XSS risklerini buyuk olcude azaltir. |
                """;
        VBox rendered = MarkdownRenderer.render(md);
        ScrollPane sp = rendered.getChildren().stream()
                .filter(n -> n instanceof ScrollPane)
                .map(n -> (ScrollPane) n)
                .findFirst()
                .orElseThrow();
        GridPane gp = (GridPane) sp.getContent();
        assertEquals(3, gp.getColumnConstraints().size());
        assertFalse(gp.getChildren().isEmpty());
        for (var node : gp.getChildren()) {
            assertInstanceOf(VBox.class, node);
            assertNotNull(node.getClip(), "Each table cell must clip its children against horizontal bleed");
        }
    }
}
