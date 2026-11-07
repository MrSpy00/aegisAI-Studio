package com.aegissoft.aegisai.ui;

import com.aegissoft.aegisai.model.Role;
import javafx.beans.value.ChangeListener;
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

public class MessageCell extends ListCell<MessageViewModel> {
    private MessageViewModel boundVm;
    private final ChangeListener<String> contentListener = (obs, oldVal, newVal) -> rebuildGraphic();
    private final ChangeListener<Boolean> streamListener = (obs, oldVal, newVal) -> rebuildGraphic();

    @Override
    protected void updateItem(MessageViewModel item, boolean empty) {
        super.updateItem(item, empty);

        if (boundVm != null) {
            boundVm.contentProperty().removeListener(contentListener);
            boundVm.streamingProperty().removeListener(streamListener);
            boundVm = null;
        }

        if (empty || item == null) {
            setText(null);
            setGraphic(null);
            setStyle("-fx-background-color: transparent;");
            return;
        }

        boundVm = item;
        boundVm.contentProperty().addListener(contentListener);
        boundVm.streamingProperty().addListener(streamListener);
        rebuildGraphic();
    }

    private void rebuildGraphic() {
        if (boundVm == null) {
            setGraphic(null);
            return;
        }

        boolean isUser = boundVm.getRole() == Role.USER;
        HBox row = new HBox();
        row.setPadding(new Insets(6, 12, 6, 12));
        row.setAlignment(isUser ? Pos.CENTER_RIGHT : Pos.CENTER_LEFT);

        VBox bubble = new VBox(8);
        bubble.setMaxWidth(820);
        bubble.getStyleClass().add(isUser ? "m3-user-bubble" : "m3-assistant-bubble");

        HBox header = new HBox(8);
        header.setAlignment(Pos.CENTER_LEFT);

        Label author = new Label(boundVm.getAuthorLabel());
        author.getStyleClass().add("m3-title-medium");
        author.setMinWidth(Region.USE_PREF_SIZE);
        header.getChildren().add(author);

        if (!boundVm.getBrainBadge().isBlank()) {
            Label badge = new Label(boundVm.getBrainBadge());
            badge.getStyleClass().add("m3-badge-pill");
            badge.setMinWidth(Region.USE_PREF_SIZE);
            header.getChildren().add(badge);
        }

        if (boundVm.isStreaming()) {
            Label liveBadge = new Label("● Canlı Akış");
            liveBadge.setStyle("-fx-text-fill: -m3-success; -fx-font-size: 11px; -fx-font-weight: 700;");
            liveBadge.setMinWidth(Region.USE_PREF_SIZE);
            header.getChildren().add(liveBadge);
        } else if (boundVm.getElapsedMs() > 0) {
            Label elapsed = new Label(String.format("%.2f sn", boundVm.getElapsedMs() / 1000.0));
            elapsed.getStyleClass().add("m3-label-muted");
            elapsed.setMinWidth(Region.USE_PREF_SIZE);
            header.getChildren().add(elapsed);
        }

        Label timeLabel = new Label(boundVm.getFormattedTime());
        timeLabel.getStyleClass().add("m3-label-muted");
        timeLabel.setStyle("-fx-font-size: 10.5px; -fx-opacity: 0.72;");
        timeLabel.setMinWidth(Region.USE_PREF_SIZE);
        header.getChildren().add(timeLabel);

        Region headerSpacer = new Region();
        HBox.setHgrow(headerSpacer, Priority.ALWAYS);
        header.getChildren().add(headerSpacer);

        if (!isUser && !boundVm.getContent().isBlank()) {
            Button copyAllBtn = new Button("Yanıtı Kopyala");
            copyAllBtn.getStyleClass().add("m3-btn-tonal");
            copyAllBtn.setMinWidth(Region.USE_PREF_SIZE);
            copyAllBtn.setStyle("-fx-font-size: 10.5px; -fx-padding: 2 10 2 10;");
            copyAllBtn.setOnAction(e -> {
                ClipboardContent cc = new ClipboardContent();
                cc.putString(boundVm.getContent());
                Clipboard.getSystemClipboard().setContent(cc);
                copyAllBtn.setText("Kopyalandı ✓");
            });
            header.getChildren().add(copyAllBtn);
        }

        bubble.getChildren().add(header);

        if (!boundVm.getAttachedFiles().isEmpty()) {
            HBox attachRow = new HBox(6);
            attachRow.setAlignment(Pos.CENTER_LEFT);
            for (String f : boundVm.getAttachedFiles()) {
                Label chip = new Label("📎 " + f);
                chip.getStyleClass().add("m3-badge-pill");
                attachRow.getChildren().add(chip);
            }
            bubble.getChildren().add(attachRow);
        }

        VBox renderedBody = MarkdownRenderer.render(boundVm.getContent());
        bubble.getChildren().add(renderedBody);

        row.getChildren().add(bubble);
        setText(null);
        setGraphic(row);
        setStyle("-fx-background-color: transparent;");
    }
}
