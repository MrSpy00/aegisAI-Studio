package com.aegissoft.aegisai.ui;

import javafx.animation.PauseTransition;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.ScrollBar;
import javafx.scene.control.TextArea;
import javafx.scene.control.Tooltip;
import javafx.scene.input.Dragboard;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.ScrollEvent;
import javafx.scene.input.TransferMode;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

import java.io.File;
import java.nio.file.Path;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

public class ChatPane extends BorderPane {
    private final ObservableList<MessageViewModel> messageItems = FXCollections.observableArrayList();
    private final ListView<MessageViewModel> messageListView = new ListView<>(messageItems);
    private final Label brainTransplantBanner = new Label();
    private final FlowPane attachmentsBox = new FlowPane(6, 6);
    private final TextArea inputArea = new TextArea();
    private final Label counterLabel = new Label("0 krk · ~0 tok");
    private final Button clearAttachBtn = new Button("Ekleri Temizle");
    private final Button sendBtn = new Button("Gönder");
    private final Button stopBtn = new Button("Durdur");
    private final Button regenerateBtn = new Button("Yeniden");
    private final Button scrollToBottomFab = new Button("En alta in");
    private final VBox emptyStateBox = new VBox(12);
    private final VBox dropOverlay = new VBox(8);
    private final SlashCommandPopup slashPopup;
    private Consumer<Integer> onRemoveAttachmentIndex;
    private boolean enterToSend = true;
    private boolean userScrolledUp = false;
    private boolean autoScrollEnabled = true;
    private boolean programmaticScroll = false;
    private ScrollBar verticalScrollBar;
    private final PauseTransition deferredScrollSettle = new PauseTransition(Duration.millis(48));
    private String userDisplayName = "Sen";
    private String userAvatarPath = "";
    private Supplier<Boolean> markdownEnabledSupplier = () -> true;
    private Supplier<Boolean> telemetryEnabledSupplier = () -> true;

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
        setPadding(new Insets(6, 16, 12, 16));

        HBox bannerBox = new HBox(6);
        bannerBox.getStyleClass().add("m3-context-strip");
        bannerBox.setAlignment(Pos.CENTER_LEFT);

        javafx.scene.shape.Circle ctxDot = new javafx.scene.shape.Circle(3.5);
        ctxDot.getStyleClass().add("m3-status-ready");

        brainTransplantBanner.getStyleClass().add("m3-text-muted");
        brainTransplantBanner.setTextOverrun(javafx.scene.control.OverrunStyle.ELLIPSIS);
        HBox.setHgrow(brainTransplantBanner, Priority.ALWAYS);

        Region bannerSpacer = new Region();
        HBox.setHgrow(bannerSpacer, Priority.ALWAYS);

        Button exportMdBtn = new Button("MD");
        exportMdBtn.setGraphic(AegisIcons.styledIcon(AegisIcons.EXPORT, 0.54));
        exportMdBtn.getStyleClass().add("m3-btn-ghost");
        exportMdBtn.setMinWidth(Region.USE_PREF_SIZE);
        exportMdBtn.setTooltip(new Tooltip("Sohbeti Markdown olarak dışa aktar"));
        exportMdBtn.setOnAction(e -> onExportMarkdown.run());

        Button exportJsonBtn = new Button("JSON");
        exportJsonBtn.setGraphic(AegisIcons.styledIcon(AegisIcons.EXPORT, 0.54));
        exportJsonBtn.getStyleClass().add("m3-btn-ghost");
        exportJsonBtn.setMinWidth(Region.USE_PREF_SIZE);
        exportJsonBtn.setTooltip(new Tooltip("Sohbeti JSON olarak dışa aktar"));
        exportJsonBtn.setOnAction(e -> onExportJson.run());

        Button cmdPaletteBtn = new Button("Komutlar");
        cmdPaletteBtn.setGraphic(AegisIcons.styledIcon(AegisIcons.COMMAND, 0.54));
        cmdPaletteBtn.getStyleClass().add("m3-btn-ghost");
        cmdPaletteBtn.setMinWidth(Region.USE_PREF_SIZE);
        cmdPaletteBtn.setTooltip(new Tooltip("Hızlı Komut Paleti (Ctrl+K)"));
        cmdPaletteBtn.setOnAction(e -> onOpenCommandPalette.run());

        bannerBox.getChildren().addAll(ctxDot, brainTransplantBanner, bannerSpacer, exportMdBtn, exportJsonBtn, cmdPaletteBtn);
        setTop(bannerBox);

        messageListView.setCellFactory(lv -> new MessageCell(
            () -> userDisplayName,
            () -> userAvatarPath,
            () -> markdownEnabledSupplier.get(),
            () -> telemetryEnabledSupplier.get()
        ));
        messageListView.skinProperty().addListener((obs, oldSkin, newSkin) -> attachScrollObserver());
        messageListView.addEventFilter(ScrollEvent.SCROLL, event -> {
            if (event.getDeltaY() > 0.0) {
                userScrolledUp = true;
                setScrollFabVisible(!messageItems.isEmpty());
            } else if (event.getDeltaY() < 0.0 && verticalScrollBar != null
                    && verticalScrollBar.getValue() >= (verticalScrollBar.getMax() - 0.04)) {
                userScrolledUp = false;
                setScrollFabVisible(false);
            }
        });
        deferredScrollSettle.setOnFinished(e -> {
            if (!userScrolledUp && !messageItems.isEmpty()) {
                pinScrollBarToBottom();
            }
        });

        emptyStateBox.getStyleClass().add("m3-empty-state");
        emptyStateBox.setAlignment(Pos.CENTER);
        emptyStateBox.setMaxWidth(600);
        emptyStateBox.setMaxHeight(Region.USE_PREF_SIZE);
        emptyStateBox.setPickOnBounds(false);

        Label emptyTitle = new Label("Bugün ne üzerinde çalışalım?");
        emptyTitle.getStyleClass().add("m3-hero-title");

        Label emptySubtitle = new Label(
            "Mesaj yazın, dosya sürükleyin veya '/' ile araçları çağırın. Model değişse de seçili kişiliğin hafızası korunur."
        );
        emptySubtitle.setWrapText(true);
        emptySubtitle.setMaxWidth(490);
        emptySubtitle.setMinHeight(Region.USE_PREF_SIZE);
        emptySubtitle.setTextAlignment(javafx.scene.text.TextAlignment.CENTER);
        emptySubtitle.getStyleClass().add("m3-hero-subtitle");

        javafx.scene.layout.GridPane starterGrid = new javafx.scene.layout.GridPane();
        starterGrid.setHgap(10);
        starterGrid.setVgap(10);
        starterGrid.setAlignment(Pos.CENTER);
        starterGrid.setPrefWidth(568);
        starterGrid.setMaxWidth(568);
        starterGrid.setMinHeight(Region.USE_PREF_SIZE);
        starterGrid.setMaxHeight(Region.USE_PREF_SIZE);
        javafx.scene.layout.RowConstraints r0 = new javafx.scene.layout.RowConstraints();
        r0.setVgrow(Priority.NEVER);
        r0.setFillHeight(true);
        javafx.scene.layout.RowConstraints r1 = new javafx.scene.layout.RowConstraints();
        r1.setVgrow(Priority.NEVER);
        r1.setFillHeight(true);
        starterGrid.getRowConstraints().addAll(r0, r1);
        VBox.setMargin(starterGrid, new Insets(10, 0, 0, 0));

        Button chipAudit = createStarterChip(
            AegisIcons.SHIELD,
            "Kod & Güvenlik Denetimi",
            "Mimari riskleri, zafiyetleri ve çözümleri incele",
            () -> {
                inputArea.setText("Bu kodu veya tasarımı güvenlik, mimari ve performans açısından ayrıntılı incele: ");
                inputArea.requestFocus();
                inputArea.positionCaret(inputArea.getText().length());
            }
        );
        Button chipArch = createStarterChip(
            AegisIcons.SPARKLES,
            "Mimari Tasarım Tartış",
            "Sistem bileşenlerini ve tradeoff'ları planla",
            () -> {
                inputArea.setText("Şu sistem mimarisi için en temiz yaklaşımı seçenekleriyle tartışalım: ");
                inputArea.requestFocus();
                inputArea.positionCaret(inputArea.getText().length());
            }
        );
        Button chipSlash = createStarterChip(
            AegisIcons.TERMINAL,
            "Hızlı Komutları Aç (/)",
            "Dosya okuma, arama ve persona araçları",
            () -> {
                inputArea.setText("/");
                inputArea.requestFocus();
                inputArea.positionCaret(1);
            }
        );
        Button chipCmd = createStarterChip(
            AegisIcons.COMMAND,
            "Komut Paleti (Ctrl+K)",
            "Tüm eylemler, konsey, ayarlar ve kısayollar",
            onOpenCommandPalette
        );

        javafx.scene.layout.ColumnConstraints c1 = new javafx.scene.layout.ColumnConstraints();
        c1.setPercentWidth(50);
        javafx.scene.layout.ColumnConstraints c2 = new javafx.scene.layout.ColumnConstraints();
        c2.setPercentWidth(50);
        starterGrid.getColumnConstraints().addAll(c1, c2);

        starterGrid.add(chipAudit, 0, 0);
        starterGrid.add(chipArch, 1, 0);
        starterGrid.add(chipSlash, 0, 1);
        starterGrid.add(chipCmd, 1, 1);

        emptyStateBox.getChildren().addAll(new KrakenLogoView(38), emptyTitle, emptySubtitle, starterGrid);

        dropOverlay.getStyleClass().add("m3-drop-overlay");
        dropOverlay.setAlignment(Pos.CENTER);
        dropOverlay.setMouseTransparent(true);
        dropOverlay.setVisible(false);
        dropOverlay.setManaged(false);
        Label dropTitle = new Label("Dosyaları bağlama eklemek için bırakın");
        dropTitle.getStyleClass().add("m3-title-large");
        dropOverlay.getChildren().addAll(
            AegisIcons.styledIcon(AegisIcons.ATTACHMENT, 1.15, "m3-icon-primary"),
            dropTitle
        );

        scrollToBottomFab.getStyleClass().add("m3-scroll-bottom-fab");
        scrollToBottomFab.setGraphic(AegisIcons.styledIcon(AegisIcons.ARROW_DOWN, 0.62, "m3-icon-primary"));
        scrollToBottomFab.setVisible(false);
        scrollToBottomFab.setManaged(false);
        StackPane.setAlignment(scrollToBottomFab, Pos.BOTTOM_RIGHT);
        StackPane.setMargin(scrollToBottomFab, new Insets(0, 14, 12, 0));
        MotionEngine.attachTactilePhysics(scrollToBottomFab);
        scrollToBottomFab.setOnAction(e -> forceScrollToBottom());

        StackPane centerStack = new StackPane(messageListView, emptyStateBox, dropOverlay, scrollToBottomFab);
        BorderPane.setMargin(centerStack, new Insets(6, 0, 8, 0));
        setCenter(centerStack);

        messageItems.addListener((javafx.collections.ListChangeListener<MessageViewModel>) change -> {
            updateEmptyStateVisibility();
            scrollToBottom();
        });
        updateEmptyStateVisibility();

        VBox composerWrapper = new VBox(6);
        composerWrapper.getStyleClass().add("m3-composer-pill");
        composerWrapper.setMaxWidth(820);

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

        inputArea.setPromptText("Mesajınızı yazın veya dosya sürükleyin... (/ ile komutlar)");
        inputArea.setWrapText(true);
        inputArea.setPrefRowCount(2);
        inputArea.setMinHeight(44);
        inputArea.setMaxHeight(140);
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
            String safeVal = newVal != null ? newVal : "";
            int chars = safeVal.length();
            int estTokens = (chars + 3) / 4;
            counterLabel.setText(String.format("%d krk · ~%d tok", chars, estTokens));

            int lineCount = safeVal.isEmpty() ? 1 : safeVal.split("\n", -1).length;
            int approxWrapped = Math.max(lineCount, (chars / 72) + 1);
            int rows = Math.max(2, Math.min(6, approxWrapped));
            if (inputArea.getPrefRowCount() != rows) {
                inputArea.setPrefRowCount(rows);
            }

            if (safeVal.startsWith("/") && !safeVal.contains(" ") && !safeVal.contains("\n")) {
                slashPopup.filter(safeVal);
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

        Button attachBtn = new Button("Dosya Ekle");
        attachBtn.setGraphic(AegisIcons.styledIcon(AegisIcons.ATTACHMENT, 0.58, "m3-icon-primary"));
        attachBtn.getStyleClass().add("m3-btn-ghost");
        attachBtn.setMinWidth(Region.USE_PREF_SIZE);
        attachBtn.setTooltip(new Tooltip("Kaynak kod veya metin dosyası ekle"));
        MotionEngine.attachTactilePhysics(attachBtn);
        attachBtn.setOnAction(e -> onChooseAttachment.run());

        clearAttachBtn.setGraphic(AegisIcons.styledIcon(AegisIcons.TRASH, 0.56, "m3-icon-danger"));
        clearAttachBtn.getStyleClass().add("m3-btn-ghost");
        clearAttachBtn.setMinWidth(Region.USE_PREF_SIZE);
        clearAttachBtn.setVisible(false);
        clearAttachBtn.setManaged(false);
        clearAttachBtn.setOnAction(e -> onClearAttachments.run());

        regenerateBtn.setGraphic(AegisIcons.styledIcon(AegisIcons.REFRESH, 0.56));
        regenerateBtn.getStyleClass().add("m3-btn-ghost");
        regenerateBtn.setMinWidth(Region.USE_PREF_SIZE);
        regenerateBtn.setTooltip(new Tooltip("Son asistan yanıtını yeniden üret"));
        regenerateBtn.setOnAction(e -> onRegenerateLast.run());

        Region actionSpacer = new Region();
        HBox.setHgrow(actionSpacer, Priority.ALWAYS);

        stopBtn.setGraphic(AegisIcons.filledIcon(AegisIcons.STOP, 0.62, "#FFFFFF"));
        stopBtn.getStyleClass().add("m3-btn-danger");
        stopBtn.setMinWidth(Region.USE_PREF_SIZE);
        stopBtn.setVisible(false);
        stopBtn.setManaged(false);
        MotionEngine.attachTactilePhysics(stopBtn);
        stopBtn.setOnAction(e -> onStopStream.run());

        sendBtn.setGraphic(AegisIcons.filledIcon(AegisIcons.SEND, 0.62, "#FFFFFF"));
        sendBtn.getStyleClass().add("m3-btn-filled");
        sendBtn.setMinWidth(Region.USE_PREF_SIZE);
        MotionEngine.attachTactilePhysics(sendBtn);
        sendBtn.setOnAction(e -> triggerSend(onSendText));

        HBox actionRow = new HBox(4, attachBtn, clearAttachBtn, regenerateBtn, actionSpacer, counterLabel, stopBtn, sendBtn);
        actionRow.setAlignment(Pos.CENTER_LEFT);

        composerWrapper.getChildren().addAll(slashPopup, attachmentsBox, inputArea, actionRow);

        HBox composerHost = new HBox(composerWrapper);
        composerHost.setAlignment(Pos.CENTER);
        HBox.setHgrow(composerWrapper, Priority.ALWAYS);
        setBottom(composerHost);
    }

    private Button createStarterChip(String iconPath, String title, String subtitle, Runnable action) {
        StackPane iconBadge = new StackPane(AegisIcons.styledIcon(iconPath, 0.64, "m3-icon-primary"));
        iconBadge.getStyleClass().add("m3-starter-icon-badge");

        Label titleLbl = new Label(title);
        titleLbl.getStyleClass().add("m3-starter-title");
        titleLbl.setMinHeight(Region.USE_PREF_SIZE);

        Label subLbl = new Label(subtitle);
        subLbl.getStyleClass().add("m3-starter-sub");
        subLbl.setWrapText(true);
        subLbl.setMinWidth(0);
        subLbl.setPrefWidth(208);
        subLbl.setMaxWidth(214);
        subLbl.setMinHeight(Region.USE_PREF_SIZE);

        VBox textCol = new VBox(3, titleLbl, subLbl);
        textCol.setFillWidth(true);
        textCol.setMinWidth(0);
        textCol.setMinHeight(Region.USE_PREF_SIZE);
        HBox.setHgrow(textCol, Priority.ALWAYS);

        HBox row = new HBox(10, iconBadge, textCol);
        row.setAlignment(Pos.TOP_LEFT);
        row.setMinHeight(Region.USE_PREF_SIZE);
        row.setMaxHeight(Region.USE_PREF_SIZE);

        Button chip = new Button();
        chip.getStyleClass().add("m3-starter-chip");
        chip.setGraphic(row);
        chip.setPrefWidth(279);
        chip.setMaxWidth(Double.MAX_VALUE);
        chip.setMinHeight(Region.USE_PREF_SIZE);
        chip.setPrefHeight(Region.USE_COMPUTED_SIZE);
        chip.setMaxHeight(Double.MAX_VALUE);
        javafx.scene.layout.GridPane.setValignment(chip, javafx.geometry.VPos.TOP);
        javafx.scene.layout.GridPane.setFillHeight(chip, true);
        MotionEngine.attachTactilePhysics(chip);
        chip.setOnAction(e -> action.run());
        return chip;
    }

    private void attachScrollObserver() {
        javafx.application.Platform.runLater(() -> {
            if (verticalScrollBar != null) {
                return;
            }
            var node = messageListView.lookup(".scroll-bar:vertical");
            if (node instanceof ScrollBar sb) {
                verticalScrollBar = sb;
                sb.valueProperty().addListener((obs, oldVal, newVal) -> {
                    if (programmaticScroll) {
                        return;
                    }
                    updateScrollTracking(sb);
                });
                sb.maxProperty().addListener((obs, oldVal, newVal) -> {
                    if (!userScrolledUp && autoScrollEnabled && !messageItems.isEmpty()) {
                        javafx.application.Platform.runLater(this::pinScrollBarToBottom);
                    } else {
                        updateScrollTracking(sb);
                    }
                });
                sb.visibleAmountProperty().addListener((obs, oldVal, newVal) -> {
                    if (!userScrolledUp && autoScrollEnabled && !messageItems.isEmpty()) {
                        javafx.application.Platform.runLater(this::pinScrollBarToBottom);
                    }
                });
            }
        });
    }

    private void updateScrollTracking(ScrollBar sb) {
        if (!sb.isVisible() || sb.getMax() <= sb.getMin()) {
            userScrolledUp = false;
            setScrollFabVisible(false);
            return;
        }
        boolean atBottom = sb.getValue() >= (sb.getMax() - 0.04);
        if (atBottom) {
            userScrolledUp = false;
            setScrollFabVisible(false);
        } else if (sb.isPressed() || sb.isHover()) {
            userScrolledUp = true;
            setScrollFabVisible(!messageItems.isEmpty());
        } else {
            setScrollFabVisible(userScrolledUp && !messageItems.isEmpty());
        }
    }

    private void pinScrollBarToBottom() {
        if (messageItems.isEmpty()) {
            return;
        }
        attachScrollObserver();
        int lastIndex = messageItems.size() - 1;
        programmaticScroll = true;
        try {
            if (verticalScrollBar != null && verticalScrollBar.isVisible()) {
                verticalScrollBar.setValue(verticalScrollBar.getMax());
            } else {
                messageListView.scrollTo(lastIndex);
            }
        } finally {
            programmaticScroll = false;
        }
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
            inputArea.setPromptText("Mesajınızı yazın veya dosya sürükleyin... (/ ile komutlar)");
        } else {
            inputArea.setPromptText("Mesajınızı yazın veya dosya sürükleyin... (Ctrl+Enter gönderir, / ile komutlar)");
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

    public void setAutoScrollEnabled(boolean autoScrollEnabled) {
        this.autoScrollEnabled = autoScrollEnabled;
    }

    public void setUserIdentity(String displayName, String avatarPath) {
        this.userDisplayName = (displayName != null && !displayName.isBlank()) ? displayName.trim() : "Sen";
        this.userAvatarPath = avatarPath != null ? avatarPath.trim() : "";
        messageListView.refresh();
    }

    public void setMarkdownAndTelemetrySuppliers(Supplier<Boolean> markdownSupplier, Supplier<Boolean> telemetrySupplier) {
        this.markdownEnabledSupplier = markdownSupplier != null ? markdownSupplier : () -> true;
        this.telemetryEnabledSupplier = telemetrySupplier != null ? telemetrySupplier : () -> true;
        messageListView.refresh();
    }

    public void scrollToBottom() {
        if (!autoScrollEnabled || userScrolledUp) {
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
        programmaticScroll = true;
        try {
            messageListView.scrollTo(lastIndex);
        } finally {
            programmaticScroll = false;
        }
        javafx.application.Platform.runLater(() -> {
            if (!userScrolledUp) {
                pinScrollBarToBottom();
            }
        });
        deferredScrollSettle.playFromStart();
    }

    public void setStreamingState(boolean streaming) {
        sendBtn.setDisable(streaming);
        sendBtn.setVisible(!streaming);
        sendBtn.setManaged(!streaming);
        regenerateBtn.setDisable(streaming);
        stopBtn.setDisable(!streaming);
        stopBtn.setVisible(streaming);
        stopBtn.setManaged(streaming);
    }

    public void updateBrainTransplantBanner(String personaName, int generation, String brainName, String modelName, boolean isLocal) {
        String privacyBadge = isLocal ? "Yerel · Tam Mahremiyet" : "Bulut · Maskeli Bağlam";
        brainTransplantBanner.setText(String.format(
            "%s (#%d)  ·  %s / %s  ·  %s",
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
            clearAttachBtn.setVisible(false);
            clearAttachBtn.setManaged(false);
            return;
        }
        clearAttachBtn.setDisable(false);
        clearAttachBtn.setVisible(true);
        clearAttachBtn.setManaged(true);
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
