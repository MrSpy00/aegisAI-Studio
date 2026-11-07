package com.aegissoft.aegisai.ui;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TextArea;
import javafx.scene.input.Dragboard;
import javafx.scene.input.KeyCode;
import javafx.scene.input.TransferMode;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.io.File;
import java.nio.file.Path;
import java.util.List;
import java.util.function.Consumer;

/**
 * Center Chat Workspace built with Material You (M3) floating composer geometry,
 * Brain Transplant banner, drag-and-drop source code attachment support, and smooth streaming list.
 */
public class ChatPane extends BorderPane {
    private final ObservableList<MessageViewModel> messageItems = FXCollections.observableArrayList();
    private final ListView<MessageViewModel> messageListView = new ListView<>(messageItems);
    private final Label brainTransplantBanner = new Label();
    private final HBox attachmentsBox = new HBox(8);
    private final TextArea inputArea = new TextArea();
    private final Button sendBtn = new Button("Gönder");
    private final Button stopBtn = new Button("Durdur");
    private final Button regenerateBtn = new Button("Yeniden Üret");

    public ChatPane(
        Consumer<String> onSendText,
        Runnable onStopStream,
        Runnable onRegenerateLast,
        Runnable onChooseAttachment,
        Consumer<List<Path>> onFilesDropped,
        Runnable onClearAttachments,
        Runnable onExportMarkdown,
        Runnable onExportJson,
        Runnable onOpenCommandPalette
    ) {
        setPadding(new Insets(12, 16, 14, 16));

        // Top Brain Transplant Continuity Banner
        HBox bannerBox = new HBox(10);
        bannerBox.getStyleClass().add("m3-banner-pill");
        bannerBox.setAlignment(Pos.CENTER_LEFT);
        brainTransplantBanner.setText("Kişi Kalır, Model Değişir — Kalıcı Persona Varlığı Aktif");
        brainTransplantBanner.setStyle("-fx-font-weight: 600;");

        Region bannerSpacer = new Region();
        HBox.setHgrow(bannerSpacer, Priority.ALWAYS);

        Button exportMdBtn = new Button("MD Dışa Aktar");
        exportMdBtn.setOnAction(e -> onExportMarkdown.run());

        Button exportJsonBtn = new Button("JSON Dışa Aktar");
        exportJsonBtn.setOnAction(e -> onExportJson.run());

        Button cmdPaletteBtn = new Button("Komutlar (Ctrl+K)");
        cmdPaletteBtn.setOnAction(e -> onOpenCommandPalette.run());

        bannerBox.getChildren().addAll(brainTransplantBanner, bannerSpacer, exportMdBtn, exportJsonBtn, cmdPaletteBtn);
        setTop(bannerBox);

        // Center Message ListView
        messageListView.setCellFactory(lv -> new MessageCell());
        BorderPane.setMargin(messageListView, new Insets(10, 0, 10, 0));
        setCenter(messageListView);

        // Bottom Floating M3 Composer Pill
        VBox composerWrapper = new VBox(8);
        composerWrapper.getStyleClass().add("m3-composer-pill");

        attachmentsBox.setAlignment(Pos.CENTER_LEFT);
        attachmentsBox.setVisible(false);
        attachmentsBox.setManaged(false);

        inputArea.setPromptText("Mesajınızı yazın veya kaynak kod dosyasını buraya sürükleyin... (Ctrl+Enter gönderir)");
        inputArea.setWrapText(true);
        inputArea.setPrefRowCount(3);

        inputArea.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.ENTER && e.isControlDown()) {
                e.consume();
                triggerSend(onSendText);
            } else if (e.getCode() == KeyCode.K && e.isControlDown()) {
                e.consume();
                onOpenCommandPalette.run();
            }
        });

        // Drag and Drop file support
        setOnDragOver(event -> {
            if (event.getGestureSource() != this && event.getDragboard().hasFiles()) {
                event.acceptTransferModes(TransferMode.COPY);
            }
            event.consume();
        });
        setOnDragDropped(event -> {
            Dragboard db = event.getDragboard();
            boolean success = false;
            if (db.hasFiles()) {
                List<Path> paths = db.getFiles().stream().map(File::toPath).toList();
                onFilesDropped.accept(paths);
                success = true;
            }
            event.setDropCompleted(success);
            event.consume();
        });

        Button attachBtn = new Button("+ Kod / Dosya Ekle");
        attachBtn.getStyleClass().add("m3-btn-tonal");
        MotionEngine.attachTactilePhysics(attachBtn);
        attachBtn.setOnAction(e -> onChooseAttachment.run());

        Button clearAttachBtn = new Button("Ekleri Temizle");
        clearAttachBtn.setOnAction(e -> onClearAttachments.run());

        regenerateBtn.setOnAction(e -> onRegenerateLast.run());

        Region actionSpacer = new Region();
        HBox.setHgrow(actionSpacer, Priority.ALWAYS);

        stopBtn.getStyleClass().add("m3-btn-danger");
        stopBtn.setDisable(true);
        MotionEngine.attachTactilePhysics(stopBtn);
        stopBtn.setOnAction(e -> onStopStream.run());

        sendBtn.getStyleClass().add("m3-btn-filled");
        MotionEngine.attachTactilePhysics(sendBtn);
        sendBtn.setOnAction(e -> triggerSend(onSendText));

        HBox actionRow = new HBox(8, attachBtn, clearAttachBtn, regenerateBtn, actionSpacer, stopBtn, sendBtn);
        actionRow.setAlignment(Pos.CENTER_LEFT);

        composerWrapper.getChildren().addAll(attachmentsBox, inputArea, actionRow);
        setBottom(composerWrapper);
    }

    private void triggerSend(Consumer<String> onSendText) {
        String text = inputArea.getText();
        if (text != null && !text.isBlank()) {
            inputArea.clear();
            onSendText.accept(text.trim());
        }
    }

    public ObservableList<MessageViewModel> getMessageItems() {
        return messageItems;
    }

    public void scrollToBottom() {
        if (!messageItems.isEmpty()) {
            messageListView.scrollTo(messageItems.size() - 1);
        }
    }

    public void setStreamingState(boolean streaming) {
        sendBtn.setDisable(streaming);
        regenerateBtn.setDisable(streaming);
        stopBtn.setDisable(!streaming);
    }

    public void updateBrainTransplantBanner(String personaName, int generation, String brainName, String modelName, boolean isLocal) {
        String privacyBadge = isLocal ? "[Yerel Beyin · Tam Mahremiyet]" : "[Bulut Beyin · Sistem Bağlamı Aktarılır]";
        brainTransplantBanner.setText(String.format(
            "Aktif Kişi: %s (Nesil #%d)   ⇄   Takılı Beyin: %s (%s)   %s",
            personaName, generation, brainName, modelName, privacyBadge
        ));
    }

    public void updateAttachmentChips(List<String> fileBadges) {
        attachmentsBox.getChildren().clear();
        if (fileBadges == null || fileBadges.isEmpty()) {
            attachmentsBox.setVisible(false);
            attachmentsBox.setManaged(false);
            return;
        }
        for (String badge : fileBadges) {
            Label chip = new Label("Ekli Kod: " + badge);
            chip.getStyleClass().add("m3-banner-pill");
            attachmentsBox.getChildren().add(chip);
        }
        attachmentsBox.setVisible(true);
        attachmentsBox.setManaged(true);
    }
}
