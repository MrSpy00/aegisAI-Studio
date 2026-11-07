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
import javafx.scene.input.KeyEvent;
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

public class ChatPane extends BorderPane {
    private final ObservableList<MessageViewModel> messageItems = FXCollections.observableArrayList();
    private final ListView<MessageViewModel> messageListView = new ListView<>(messageItems);
    private final Label brainTransplantBanner = new Label();
    private final HBox attachmentsBox = new HBox(8);
    private final TextArea inputArea = new TextArea();
    private final Button sendBtn = new Button("Gönder");
    private final Button stopBtn = new Button("Durdur");
    private final Button regenerateBtn = new Button("Yeniden Üret");
    private final SlashCommandPopup slashPopup;
    private boolean enterToSend = true;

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

        HBox bannerBox = new HBox(10);
        bannerBox.getStyleClass().add("m3-banner-pill");
        bannerBox.setAlignment(Pos.CENTER_LEFT);

        brainTransplantBanner.getStyleClass().add("m3-banner-text");
        HBox.setHgrow(brainTransplantBanner, Priority.ALWAYS);

        Region bannerSpacer = new Region();
        HBox.setHgrow(bannerSpacer, Priority.ALWAYS);

        Button exportMdBtn = new Button("MD Dışa Aktar");
        exportMdBtn.setGraphic(AegisIcons.icon(AegisIcons.EXPORT, 0.72, "#81C995"));
        exportMdBtn.setMinWidth(Region.USE_PREF_SIZE);
        exportMdBtn.setOnAction(e -> onExportMarkdown.run());

        Button exportJsonBtn = new Button("JSON Dışa Aktar");
        exportJsonBtn.setGraphic(AegisIcons.icon(AegisIcons.EXPORT, 0.72, "#81C995"));
        exportJsonBtn.setMinWidth(Region.USE_PREF_SIZE);
        exportJsonBtn.setOnAction(e -> onExportJson.run());

        Button cmdPaletteBtn = new Button("Komutlar (Ctrl+K)");
        cmdPaletteBtn.setGraphic(AegisIcons.icon(AegisIcons.SPARKLES, 0.72, "#81C995"));
        cmdPaletteBtn.setMinWidth(Region.USE_PREF_SIZE);
        cmdPaletteBtn.setOnAction(e -> onOpenCommandPalette.run());

        bannerBox.getChildren().addAll(brainTransplantBanner, bannerSpacer, exportMdBtn, exportJsonBtn, cmdPaletteBtn);
        setTop(bannerBox);

        messageListView.setCellFactory(lv -> new MessageCell());
        BorderPane.setMargin(messageListView, new Insets(10, 0, 10, 0));
        setCenter(messageListView);

        messageItems.addListener((javafx.collections.ListChangeListener<MessageViewModel>) change -> scrollToBottom());

        VBox composerWrapper = new VBox(8);
        composerWrapper.getStyleClass().add("m3-composer-pill");

        this.slashPopup = new SlashCommandPopup(cmd -> {
            if (cmd.syntax() != null && cmd.syntax().contains("<")) {
                inputArea.setText(cmd.command() + " ");
                inputArea.positionCaret(inputArea.getText().length());
            } else {
                inputArea.clear();
                onSendText.accept(cmd.command());
            }
        });

        attachmentsBox.setAlignment(Pos.CENTER_LEFT);
        attachmentsBox.setVisible(false);
        attachmentsBox.setManaged(false);

        inputArea.setPromptText("Mesajınızı yazın veya kaynak kod dosyasını buraya sürükleyin... (Enter gönderir, Shift+Enter yeni satır, / ile komutlar)");
        inputArea.setWrapText(true);
        inputArea.setPrefRowCount(3);

        inputArea.textProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null && newVal.startsWith("/")) {
                slashPopup.filter(newVal);
            } else {
                slashPopup.hide();
            }
        });

        inputArea.addEventFilter(KeyEvent.KEY_PRESSED, e -> {
            if (slashPopup.handleKeyNavigation(e)) {
                return;
            }
            if (e.getCode() == KeyCode.ENTER) {
                if (e.isShiftDown()) {
                    e.consume();
                    int caret = inputArea.getCaretPosition();
                    inputArea.insertText(caret, "\n");
                    inputArea.positionCaret(caret + 1);
                } else if (enterToSend || e.isControlDown()) {
                    e.consume();
                    triggerSend(onSendText);
                }
            } else if (e.getCode() == KeyCode.K && e.isControlDown()) {
                e.consume();
                onOpenCommandPalette.run();
            }
        });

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

        Button attachBtn = new Button("Kod / Dosya Ekle");
        attachBtn.setGraphic(AegisIcons.icon(AegisIcons.ATTACHMENT, 0.75, "#81C995"));
        attachBtn.getStyleClass().add("m3-btn-tonal");
        attachBtn.setMinWidth(Region.USE_PREF_SIZE);
        MotionEngine.attachTactilePhysics(attachBtn);
        attachBtn.setOnAction(e -> onChooseAttachment.run());

        Button clearAttachBtn = new Button("Ekleri Temizle");
        clearAttachBtn.setGraphic(AegisIcons.icon(AegisIcons.TRASH, 0.72, "#FFB4AB"));
        clearAttachBtn.setMinWidth(Region.USE_PREF_SIZE);
        clearAttachBtn.setOnAction(e -> onClearAttachments.run());

        regenerateBtn.setText("Yeniden Üret");
        regenerateBtn.setGraphic(AegisIcons.icon(AegisIcons.REFRESH, 0.72, "#81C995"));
        regenerateBtn.setMinWidth(Region.USE_PREF_SIZE);
        regenerateBtn.setOnAction(e -> onRegenerateLast.run());

        Region actionSpacer = new Region();
        HBox.setHgrow(actionSpacer, Priority.ALWAYS);

        stopBtn.setGraphic(AegisIcons.filledIcon(AegisIcons.STOP, 0.75, "#FFFFFF"));
        stopBtn.getStyleClass().add("m3-btn-danger");
        stopBtn.setMinWidth(Region.USE_PREF_SIZE);
        stopBtn.setDisable(true);
        MotionEngine.attachTactilePhysics(stopBtn);
        stopBtn.setOnAction(e -> onStopStream.run());

        sendBtn.setGraphic(AegisIcons.filledIcon(AegisIcons.SEND, 0.75, "#FFFFFF"));
        sendBtn.getStyleClass().add("m3-btn-filled");
        sendBtn.setMinWidth(Region.USE_PREF_SIZE);
        MotionEngine.attachTactilePhysics(sendBtn);
        sendBtn.setOnAction(e -> triggerSend(onSendText));

        HBox actionRow = new HBox(8, attachBtn, clearAttachBtn, regenerateBtn, actionSpacer, stopBtn, sendBtn);
        actionRow.setAlignment(Pos.CENTER_LEFT);

        composerWrapper.getChildren().addAll(slashPopup, attachmentsBox, inputArea, actionRow);
        setBottom(composerWrapper);
    }

    public void registerSlashCommands(List<SlashCommand> commands) {
        slashPopup.registerCommands(commands);
    }

    public void setEnterToSend(boolean enterToSend) {
        this.enterToSend = enterToSend;
        if (enterToSend) {
            inputArea.setPromptText("Mesajınızı yazın veya kaynak kod dosyasını buraya sürükleyin... (Enter gönderir, Shift+Enter yeni satır, / ile komutlar)");
        } else {
            inputArea.setPromptText("Mesajınızı yazın veya kaynak kod dosyasını buraya sürükleyin... (Ctrl+Enter gönderir, / ile komutlar)");
        }
    }

    private void triggerSend(Consumer<String> onSendText) {
        String text = inputArea.getText();
        if (text != null && !text.isBlank()) {
            inputArea.clear();
            slashPopup.hide();
            onSendText.accept(text.trim());
        }
    }

    public ObservableList<MessageViewModel> getMessageItems() {
        return messageItems;
    }

    public void scrollToBottom() {
        if (messageItems.isEmpty()) {
            return;
        }
        int lastIndex = messageItems.size() - 1;
        messageListView.scrollTo(lastIndex);
        javafx.application.Platform.runLater(() -> {
            var node = messageListView.lookup(".scroll-bar:vertical");
            if (node instanceof javafx.scene.control.ScrollBar sb) {
                sb.setValue(sb.getMax());
            } else {
                messageListView.scrollTo(lastIndex);
            }
            javafx.application.Platform.runLater(() -> {
                var sb2 = messageListView.lookup(".scroll-bar:vertical");
                if (sb2 instanceof javafx.scene.control.ScrollBar sb) {
                    sb.setValue(sb.getMax());
                }
            });
        });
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
