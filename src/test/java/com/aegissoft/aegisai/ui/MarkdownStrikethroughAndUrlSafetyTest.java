package com.aegissoft.aegisai.ui;

import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.layout.VBox;
import javafx.scene.text.Text;
import javafx.scene.text.TextFlow;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

class MarkdownStrikethroughAndUrlSafetyTest {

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
    @DisplayName("MarkdownRenderer renders strikethrough spans with md-strikethrough class")
    void rendersStrikethroughInline() {
        VBox rendered = MarkdownRenderer.render("Bu metin ~~eski yontem~~ yerine yenisini kullanir.");
        assertNotNull(rendered);

        List<Text> textNodes = new ArrayList<>();
        collectTexts(rendered, textNodes);

        boolean hasStrikethrough = textNodes.stream()
            .anyMatch(t -> "eski yontem".equals(t.getText()) && t.getStyleClass().contains("md-strikethrough"));
        assertTrue(hasStrikethrough);
    }

    @Test
    @DisplayName("MarkdownRenderer validates external URLs and rejects unsafe schemes or shell chars")
    void validatesExternalUrlsSafely() {
        assertTrue(MarkdownRenderer.isSafeExternalUrl("https://github.com/MrSpy00/aegisai"));
        assertTrue(MarkdownRenderer.isSafeExternalUrl("http://127.0.0.1:8080/health"));

        assertFalse(MarkdownRenderer.isSafeExternalUrl(null));
        assertFalse(MarkdownRenderer.isSafeExternalUrl(""));
        assertFalse(MarkdownRenderer.isSafeExternalUrl("javascript:alert(1)"));
        assertFalse(MarkdownRenderer.isSafeExternalUrl("file:///C:/Windows/System32/calc.exe"));
        assertFalse(MarkdownRenderer.isSafeExternalUrl("https://example.com/?q=test|calc"));
        assertFalse(MarkdownRenderer.isSafeExternalUrl("https://example.com/`whoami`"));
    }

    private static void collectTexts(Node node, List<Text> out) {
        if (node instanceof Text t) {
            out.add(t);
        } else if (node instanceof TextFlow tf) {
            for (Node child : tf.getChildren()) {
                collectTexts(child, out);
            }
        } else if (node instanceof javafx.scene.Parent p) {
            for (Node child : p.getChildrenUnmodifiable()) {
                collectTexts(child, out);
            }
        }
    }
}
