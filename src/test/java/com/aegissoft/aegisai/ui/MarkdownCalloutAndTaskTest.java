package com.aegissoft.aegisai.ui;

import javafx.application.Platform;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

class MarkdownCalloutAndTaskTest {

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
    @DisplayName("MarkdownRenderer builds styled alert callouts for GitHub and Obsidian syntax")
    void rendersAlertCallouts() {
        String md = """
                > [!NOTE]
                > Bu bir bilgilendirme notudur.
                
                > [!WARNING]
                > Bu bir kritik sistem uyarısıdır.
                
                > [!TIP]
                > Bu bir optimizasyon ipucudur.
                """;

        VBox rendered = MarkdownRenderer.render(md);
        assertNotNull(rendered);
        assertFalse(rendered.getChildren().isEmpty());

        boolean hasNote = rendered.getChildren().stream()
                .anyMatch(n -> n.getStyleClass().contains("md-callout-note"));
        assertTrue(hasNote, "VBox should contain md-callout-note node");

        boolean hasWarning = rendered.getChildren().stream()
                .anyMatch(n -> n.getStyleClass().contains("md-callout-warning"));
        assertTrue(hasWarning, "VBox should contain md-callout-warning node");

        boolean hasTip = rendered.getChildren().stream()
                .anyMatch(n -> n.getStyleClass().contains("md-callout-tip"));
        assertTrue(hasTip, "VBox should contain md-callout-tip node");
    }

    @Test
    @DisplayName("MarkdownRenderer builds interactive task list checkboxes")
    void rendersTaskListCheckboxes() {
        String md = """
                - [ ] Bekleyen görev 1
                - [x] Tamamlanmış görev 2
                """;

        VBox rendered = MarkdownRenderer.render(md);
        assertNotNull(rendered);
        assertFalse(rendered.getChildren().isEmpty());

        long taskItemCount = rendered.getChildren().stream()
                .filter(n -> n.getStyleClass().contains("md-task-item"))
                .count();
        assertEquals(2, taskItemCount);

        boolean hasCompletedTask = rendered.getChildren().stream()
                .filter(n -> n instanceof HBox)
                .map(n -> (HBox) n)
                .anyMatch(box -> box.getChildren().stream()
                        .anyMatch(child -> child instanceof Label lbl && lbl.getStyleClass().contains("md-task-box-checked")));
        assertTrue(hasCompletedTask, "Rendered output should contain md-task-box-checked label for completed task");
    }

    @Test
    @DisplayName("MarkdownRenderer builds code container with header and syntax highlighting")
    void rendersSyntaxHighlightedCodeBlock() {
        String md = """
                ```java
                public class Hello {
                    private final String msg = "aegisAI";
                }
                ```
                """;

        VBox rendered = MarkdownRenderer.render(md);
        assertNotNull(rendered);

        boolean hasCodeContainer = rendered.getChildren().stream()
                .anyMatch(n -> n.getStyleClass().contains("code-block-container"));
        assertTrue(hasCodeContainer, "Rendered output should contain code-block-container");

        VBox codeBox = rendered.getChildren().stream()
                .filter(n -> n.getStyleClass().contains("code-block-container"))
                .map(n -> (VBox) n)
                .findFirst()
                .orElse(null);
        assertNotNull(codeBox);

        boolean hasCopyBtn = codeBox.getChildren().stream()
                .filter(n -> n instanceof HBox)
                .map(n -> (HBox) n)
                .anyMatch(h -> h.getChildren().stream().anyMatch(c -> c instanceof Button btn && btn.getText().equals("Kopyala")));
        assertTrue(hasCopyBtn, "Code block should have Kopyala button");
    }
}
