package com.aegissoft.aegisai.ui;

import com.aegissoft.aegisai.model.Role;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Custom Material You (M3) ListCell rendering streaming user and persona messages,
 * reasoning traces, attached code pills, and interactive fenced code blocks with 1-click Copy.
 */
public class MessageCell extends ListCell<MessageViewModel> {
    private static final Pattern CODE_BLOCK_PATTERN = Pattern.compile("```([a-zA-Z0-9_-]*)\\n([\\s\\S]*?)```");

    @Override
    protected void updateItem(MessageViewModel item, boolean empty) {
        super.updateItem(item, empty);
        if (empty || item == null) {
            setText(null);
            setGraphic(null);
            return;
        }

        HBox outerRow = new HBox();
        outerRow.setPadding(new Insets(6, 10, 6, 10));
        boolean isUser = item.getRole() == Role.USER;
        outerRow.setAlignment(isUser ? Pos.CENTER_RIGHT : Pos.CENTER_LEFT);

        VBox bubble = new VBox(8);
        bubble.setMaxWidth(760);
        bubble.getStyleClass().add(isUser ? "m3-bubble-user" : "m3-bubble-assistant");

        // Header row: Author, Brain Pill, Latency & Copy All button
        HBox header = new HBox(10);
        header.setAlignment(Pos.CENTER_LEFT);

        Label authorLbl = new Label(item.getAuthorLabel());
        authorLbl.getStyleClass().add("m3-title-md");

        Label brainBadgeLbl = new Label();
        brainBadgeLbl.getStyleClass().add("m3-text-muted");
        brainBadgeLbl.textProperty().bind(item.brainBadgeProperty());
        brainBadgeLbl.visibleProperty().bind(item.brainBadgeProperty().isNotEmpty());
        brainBadgeLbl.managedProperty().bind(item.brainBadgeProperty().isNotEmpty());

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Label latencyLbl = new Label();
        latencyLbl.getStyleClass().add("m3-text-muted");
        item.elapsedMsProperty().addListener((obs, oldV, newV) -> updateLatencyLabel(latencyLbl, newV.longValue(), item.isStreaming()));
        item.streamingProperty().addListener((obs, oldV, newV) -> updateLatencyLabel(latencyLbl, item.getElapsedMs(), newV));
        updateLatencyLabel(latencyLbl, item.getElapsedMs(), item.isStreaming());

        Button copyMsgBtn = new Button("Kopyala");
        copyMsgBtn.setStyle("-fx-font-size: 11px; -fx-padding: 3 10 3 10;");
        copyMsgBtn.setOnAction(e -> {
            ClipboardContent cc = new ClipboardContent();
            cc.putString(item.getContent());
            Clipboard.getSystemClipboard().setContent(cc);
            copyMsgBtn.setText("Kopyalandı");
        });

        header.getChildren().addAll(authorLbl, brainBadgeLbl, spacer, latencyLbl, copyMsgBtn);
        bubble.getChildren().add(header);

        // Attached file chips
        if (!item.getAttachedFiles().isEmpty()) {
            HBox filesRow = new HBox(6);
            filesRow.setAlignment(Pos.CENTER_LEFT);
            for (String fileName : item.getAttachedFiles()) {
                Label chip = new Label("Kod Dosyası: " + fileName);
                chip.getStyleClass().add("m3-banner-pill");
                chip.setStyle("-fx-font-size: 11.5px; -fx-font-weight: 600;");
                filesRow.getChildren().add(chip);
            }
            bubble.getChildren().add(filesRow);
        }

        // Collapsible / Live Reasoning Trace (<think> / cognitive matrix)
        VBox reasoningBox = new VBox(4);
        reasoningBox.getStyleClass().add("m3-reasoning-box");
        Label reasoningTitle = new Label("Bilişsel Düşünme & Hafıza İzi");
        reasoningTitle.getStyleClass().add("m3-section-header");
        Label reasoningBody = new Label();
        reasoningBody.setWrapText(true);
        reasoningBody.getStyleClass().add("m3-text-secondary");
        reasoningBody.textProperty().bind(item.reasoningProperty());
        reasoningBox.getChildren().addAll(reasoningTitle, reasoningBody);
        reasoningBox.visibleProperty().bind(item.reasoningProperty().isNotEmpty());
        reasoningBox.managedProperty().bind(item.reasoningProperty().isNotEmpty());
        bubble.getChildren().add(reasoningBox);

        // Dynamic Body Container supporting mixed prose & interactive code blocks
        VBox contentContainer = new VBox(8);
        renderMarkdownAndCodeBlocks(contentContainer, item.getContent());
        item.contentProperty().addListener((obs, oldText, newText) -> renderMarkdownAndCodeBlocks(contentContainer, newText));
        bubble.getChildren().add(contentContainer);

        outerRow.getChildren().add(bubble);
        setGraphic(outerRow);
        setText(null);
    }

    private static void updateLatencyLabel(Label label, long elapsedMs, boolean streaming) {
        if (streaming) {
            label.setText("Akış devam ediyor...");
        } else if (elapsedMs > 0) {
            label.setText(elapsedMs + " ms");
        } else {
            label.setText("");
        }
    }

    private void renderMarkdownAndCodeBlocks(VBox container, String rawText) {
        container.getChildren().clear();
        if (rawText == null || rawText.isEmpty()) {
            Label waiting = new Label("Yanıt hazırlanıyor...");
            waiting.getStyleClass().add("m3-text-muted");
            container.getChildren().add(waiting);
            return;
        }

        Matcher matcher = CODE_BLOCK_PATTERN.matcher(rawText);
        int lastEnd = 0;
        while (matcher.find()) {
            if (matcher.start() > lastEnd) {
                String prose = rawText.substring(lastEnd, matcher.start()).trim();
                if (!prose.isEmpty()) {
                    container.getChildren().add(createProseLabel(prose));
                }
            }
            String lang = matcher.group(1) != null && !matcher.group(1).isBlank()
                ? matcher.group(1).toUpperCase()
                : "CODE";
            String code = matcher.group(2).trim();
            container.getChildren().add(createCodeCard(lang, code));
            lastEnd = matcher.end();
        }

        if (lastEnd < rawText.length()) {
            String remaining = rawText.substring(lastEnd).trim();
            if (!remaining.isEmpty()) {
                container.getChildren().add(createProseLabel(remaining));
            }
        }
    }

    private Label createProseLabel(String text) {
        Label lbl = new Label(text);
        lbl.setWrapText(true);
        lbl.setMaxWidth(720);
        lbl.setStyle("-fx-line-spacing: 2.5px;");
        return lbl;
    }

    private VBox createCodeCard(String language, String codeContent) {
        VBox codeCard = new VBox(6);
        codeCard.getStyleClass().add("m3-code-card");

        HBox topBar = new HBox(8);
        topBar.setAlignment(Pos.CENTER_LEFT);
        Label langLbl = new Label(language);
        langLbl.getStyleClass().add("m3-section-header");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button copyCodeBtn = new Button("Kodu Kopyala");
        copyCodeBtn.setStyle("-fx-font-size: 11px; -fx-padding: 3 10 3 10;");
        copyCodeBtn.setOnAction(e -> {
            ClipboardContent cc = new ClipboardContent();
            cc.putString(codeContent);
            Clipboard.getSystemClipboard().setContent(cc);
            copyCodeBtn.setText("Kopyalandı ✓");
        });

        topBar.getChildren().addAll(langLbl, spacer, copyCodeBtn);

        Label codeLbl = new Label(codeContent);
        codeLbl.setWrapText(true);
        codeLbl.setMaxWidth(700);
        codeLbl.getStyleClass().add("m3-mono");

        codeCard.getChildren().addAll(topBar, codeLbl);
        return codeCard;
    }
}
