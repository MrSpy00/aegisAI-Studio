package com.aegissoft.aegisai.ui;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.ScrollBar;
import javafx.scene.control.TextArea;
import javafx.scene.input.Dragboard;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.TransferMode;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.io.File;
import java.nio.file.Path;
import java.util.List;
import java.util.function.Consumer;

public class ChatPane extends BorderPane {
    private final ObservableList<MessageViewModel> messageItems = FXCollections.observableArrayList();
    private final ListView<MessageViewModel> messageListView = new ListView<>(messageItems);
    private final Label brainTransplantBanner = new Label();
    private final FlowPane attachmentsBox = new FlowPane(6, 6);
    private final TextArea inputArea = new TextArea();
    private final Label counterLabel = new Label("0 karakter · ~0 token");
    private final Button clearAttachBtn = new Button("Ekleri Temizle");
    private final Button sendBtn = new Button("Gönder");
    private final Button stopBtn = new Button("Durdur");
    private final Button regenerateBtn = new Button("Yeniden Üret");
    private final Button scrollToBottomFab = new Button("En alta in");
    private final VBox emptyStateBox = new VBox(10);
    private final VBox dropOverlay = new VBox(8);
    private final SlashCommandPopup slashPopup;
    private Consumer<Integer> onRemoveAttachmentIndex;
    private boolean enterToSend = true;
    private boolean userScrolledUp = false;
    private ScrollBar verticalScrollBar;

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
        exportMdBtn.setGraphic(AegisIcons.styledIcon(AegisIcons.EXPORT, 0.72, "m3-icon-primary"));
        exportMdBtn.setMinWidth(Region.USE_PREF_SIZE);
        exportMdBtn.setOnAction(e -> onExportMarkdown.run());

        Button exportJsonBtn = new Button("JSON Dışa Aktar");
        exportJsonBtn.setGraphic(AegisIcons.styledIcon(AegisIcons.EXPORT, 0.72, "m3-icon-primary"));
        exportJsonBtn.setMinWidth(Region.USE_PREF_SIZE);
        exportJsonBtn.setOnAction(e -> onExportJson.run());

        Button cmdPaletteBtn = new Button("Komutlar (Ctrl+K)");
        cmdPaletteBtn.setGraphic(AegisIcons.styledIcon(AegisIcons.COMMAND, 0.72, "m3-icon-primary"));
        cmdPaletteBtn.setMinWidth(Region.USE_PREF_SIZE);
        cmdPaletteBtn.setOnAction(e -> onOpenCommandPalette.run());

        bannerBox.getChildren().addAll(brainTransplantBanner, bannerSpacer, exportMdBtn, exportJsonBtn, cmdPaletteBtn);
        setTop(bannerBox);

        messageListView.setCellFactory(lv -> new MessageCell());
        messageListView.skinProperty().addListener((obs, oldSkin, newSkin) -> attachScrollObserver());

        emptyStateBox.getStyleClass().add("m3-empty-state");
        emptyStateBox.setAlignment(Pos.CENTER);
        emptyStateBox.setMaxWidth(480);
        emptyStateBox.setMaxHeight(Region.USE_PREF_SIZE);
        emptyStateBox.setMouseTransparent(true);
        Label emptyTitle = new Label("Yeni bir sohbete hazır");
        emptyTitle.getStyleClass().add("m3-title-large");
        Label emptySubtitle = new Label(
            "Aşağıdan mesaj yazın, kod dosyası sürükleyip bırakın veya '/' ile hızlı komutları açın. "
            + "Model değişse bile seçili kişinin kimliği ve hafızası korunur."
        );
        emptySubtitle.setWrapText(true);
        emptySubtitle.setAlignment(Pos.CENTER);
        emptySubtitle.getStyleClass().add("m3-label-muted");
        emptyStateBox.getChildren().addAll(new KrakenLogoView(40), emptyTitle, emptySubtitle);

        dropOverlay.getStyleClass().add("m3-drop-overlay");
        dropOverlay.setAlignment(Pos.CENTER);
        dropOverlay.setMouseTransparent(true);
        dropOverlay.setVisible(false);
        dropOverlay.setManaged(false);
        Label dropTitle = new Label("Dosyaları bağlama eklemek için bırakın");
        dropTitle.getStyleClass().add("m3-title-large");
        dropOverlay.getChildren().addAll(
            AegisIcons.styledIcon(AegisIcons.ATTACHMENT, 1.4, "m3-icon-primary"),
            dropTitle
        );

        scrollToBottomFab.getStyleClass().add("m3-scroll-bottom-fab");
        scrollToBottomFab.setGraphic(AegisIcons.styledIcon(AegisIcons.ARROW_DOWN, 0.72, "m3-icon-primary"));
        scrollToBottomFab.setVisible(false);
        scrollToBottomFab.setManaged(false);
        StackPane.setAlignment(scrollToBottomFab, Pos.BOTTOM_RIGHT);
        StackPane.setMargin(scrollToBottomFab, new Insets(0, 18, 16, 0));
        MotionEngine.attachTactilePhysics(scrollToBottomFab);
        scrollToBottomFab.setOnAction(e -> forceScrollToBottom());

        StackPane centerStack = new StackPane(messageListView, emptyStateBox, dropOverlay, scrollToBottomFab);
        BorderPane.setMargin(centerStack, new Insets(10, 0, 10, 0));
        setCenter(centerStack);

        messageItems.addListener((javafx.collections.ListChangeListener<MessageViewModel>) change -> {
            updateEmptyStateVisibility();
            scrollToBottom();
        });
        updateEmptyStateVisibility();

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
        inputArea.focusedProperty().addListener((obs, wasFocused, isFocused) -> {
            if (Boolean.TRUE.equals(isFocused)) {
                if (!composerWrapper.getStyleClass().contains("m3-composer-pill-focused")) {
                    composerWrapper.getStyleClass().add("m3-composer-pill-focused");
                }
            } else {
                composerWrapper.getStyleClass().remove("m3-composer-pill-focused");
            }
        });

        counterLabel.getStyleClass().add("m3-composer-counter");

        inputArea.textProperty().addListener((obs, oldVal, newVal) -> {
            int chars = newVal != null ? newVal.length() : 0;
            int estTokens = (chars + 3) / 4;
            counterLabel.setText(String.format("%d karakter · ~%d token", chars, estTokens));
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
                dropOverlay.setVisible(true);
                dropOverlay.setManaged(true);
            }
            event.consume();
        });
        setOnDragExited(event -> {
            dropOverlay.setVisible(false);
            dropOverlay.setManaged(false);
            event.consume();
        });
        setOnDragDropped(event -> {
            dropOverlay.setVisible(false);
            dropOverlay.setManaged(false);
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
        attachBtn.setGraphic(AegisIcons.styledIcon(AegisIcons.ATTACHMENT, 0.75, "m3-icon-primary"));
        attachBtn.getStyleClass().add("m3-btn-tonal");
        attachBtn.setMinWidth(Region.USE_PREF_SIZE);
        MotionEngine.attachTactilePhysics(attachBtn);
        attachBtn.setOnAction(e -> onChooseAttachment.run());

        clearAttachBtn.setGraphic(AegisIcons.styledIcon(AegisIcons.TRASH, 0.72, "m3-icon-danger"));
        clearAttachBtn.setMinWidth(Region.USE_PREF_SIZE);
        clearAttachBtn.setDisable(true);
        clearAttachBtn.setOnAction(e -> onClearAttachments.run());

        regenerateBtn.setText("Yeniden Üret");
        regenerateBtn.setGraphic(AegisIcons.styledIcon(AegisIcons.REFRESH, 0.72, "m3-icon-primary"));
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

        HBox actionRow = new HBox(8, attachBtn, clearAttachBtn, regenerateBtn, actionSpacer, counterLabel, stopBtn, sendBtn);
        actionRow.setAlignment(Pos.CENTER_LEFT);

        composerWrapper.getChildren().addAll(slashPopup, attachmentsBox, inputArea, actionRow);
        setBottom(composerWrapper);
    }

    private void attachScrollObserver() {
        javafx.application.Platform.runLater(() -> {
            if (verticalScrollBar != null) return;
            var node = messageListView.lookup(".scroll-bar:vertical");
            if (node instanceof ScrollBar sb) {
                verticalScrollBar = sb;
                sb.valueProperty().addListener((obs, oldVal, newVal) -> updateScrollTracking(sb));
                sb.maxProperty().addListener((obs, oldVal, newVal) -> updateScrollTracking(sb));
            }
        });
    }

    private void updateScrollTracking(ScrollBar sb) {
        if (sb.getMax() <= sb.getMin()) {
            userScrolledUp = false;
            setScrollFabVisible(false);
            return;
        }
        boolean atBottom = sb.getValue() >= (sb.getMax() - 0.06);
        userScrolledUp = !atBottom;
        setScrollFabVisible(userScrolledUp && !messageItems.isEmpty());
    }

    private void setScrollFabVisible(boolean visible) {
        scrollToBottomFab.setVisible(visible);
        scrollToBottomFab.setManaged(visible);
    }

    private void updateEmptyStateVisibility() {
        boolean empty = messageItems.isEmpty();
        emptyStateBox.setVisible(empty);
        emptyStateBox.setManaged(empty);
        if (empty) {
            userScrolledUp = false;
            setScrollFabVisible(false);
        }
    }

    public void focusInput() {
        inputArea.requestFocus();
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
            forceScrollToBottom();
            onSendText.accept(text.trim());
        }
    }

    public ObservableList<MessageViewModel> getMessageItems() {
        return messageItems;
    }

    public void scrollToBottom() {
        if (userScrolledUp) {
            return;
        }
        forceScrollToBottom();
    }

    public void forceScrollToBottom() {
        userScrolledUp = false;
        setScrollFabVisible(false);
        if (messageItems.isEmpty()) {
            return;
        }
        int lastIndex = messageItems.size() - 1;
        messageListView.scrollTo(lastIndex);
        javafx.application.Platform.runLater(() -> {
            attachScrollObserver();
            if (verticalScrollBar != null) {
                verticalScrollBar.setValue(verticalScrollBar.getMax());
            } else {
                messageListView.scrollTo(lastIndex);
            }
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
            "Aktif Kişi: %s (Nesil #%d)  •  Takılı Beyin: %s (%s)  %s",
            personaName, generation, brainName, modelName, privacyBadge
        ));
    }

    public void setOnRemoveAttachmentIndex(Consumer<Integer> onRemoveAttachmentIndex) {
        this.onRemoveAttachmentIndex = onRemoveAttachmentIndex;
    }

    public void updateAttachmentChips(List<String> fileBadges) {
        attachmentsBox.getChildren().clear();
        if (fileBadges == null || fileBadges.isEmpty()) {
            attachmentsBox.setVisible(false);
            attachmentsBox.setManaged(false);
            clearAttachBtn.setDisable(true);
            return;
        }
        clearAttachBtn.setDisable(false);
        for (int i = 0; i < fileBadges.size(); i++) {
            final int index = i;
            String badge = fileBadges.get(i);
            HBox chip = new HBox(6);
            chip.setAlignment(Pos.CENTER_LEFT);
            chip.getStyleClass().add("m3-attachment-chip");

            Label nameLabel = new Label(badge);
            nameLabel.setGraphic(AegisIcons.styledIcon(AegisIcons.ATTACHMENT, 0.62, "m3-icon-muted"));
            nameLabel.setGraphicTextGap(5);
            nameLabel.setStyle("-fx-font-size: 11px;");

            Button removeBtn = new Button();
            removeBtn.setGraphic(AegisIcons.styledIcon(AegisIcons.CLOSE, 0.56));
            removeBtn.getStyleClass().add("m3-attachment-chip-remove");
            removeBtn.setOnAction(e -> {
                if (onRemoveAttachmentIndex != null) {
                    onRemoveAttachmentIndex.accept(index);
                }
            });

            chip.getChildren().addAll(nameLabel, removeBtn);
            attachmentsBox.getChildren().add(chip);
        }
        attachmentsBox.setVisible(true);
        attachmentsBox.setManaged(true);
    }
}
