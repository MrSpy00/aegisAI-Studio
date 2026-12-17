package com.aegissoft.aegisai.ui;

import com.aegissoft.aegisai.model.Role;
import javafx.animation.Animation;
import javafx.animation.PauseTransition;
import javafx.beans.value.ChangeListener;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Circle;
import javafx.scene.shape.SVGPath;
import javafx.util.Duration;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

public class MessageCell extends ListCell<MessageViewModel> {
    private static final Duration STREAM_RENDER_INTERVAL = Duration.millis(75);
    private static final Duration COPY_FEEDBACK_DURATION = Duration.seconds(2);
    private static final Map<String, Image> AVATAR_CACHE = new ConcurrentHashMap<>();

    private final Supplier<String> userDisplayNameSupplier;
    private final Supplier<String> userAvatarPathSupplier;
    private final Supplier<Boolean> markdownEnabledSupplier;
    private final Supplier<Boolean> telemetryEnabledSupplier;
    private MessageViewModel boundVm;

    private final VBox bodyContainer = new VBox();
    private final VBox reasoningContainer = new VBox();
    private final FlowPane attachRow = new FlowPane(5, 5);
    private final VBox bubble = new VBox(6);
    private final HBox lane = new HBox();
    private final HBox row = new HBox();
    private final HBox header = new HBox(6);

    private final HBox liveBadge = new HBox(4);
    private final Label elapsedLabel = new Label();
    private final Label timeLabel = new Label();
    private final Button copyAllBtn = new Button("Kopyala");

    private final PauseTransition streamRenderThrottle = new PauseTransition(STREAM_RENDER_INTERVAL);
    private final PauseTransition copyResetTimer = new PauseTransition(COPY_FEEDBACK_DURATION);

    private Label reasoningSubtitleLabel;
    private boolean pendingBodyRender;
    private boolean pendingReasoningRender;
    private String lastRenderedContent;
    private Boolean lastRenderedMarkdownMode;
    private String lastRenderedReasoning;
    private Boolean lastRenderedReasoningExpanded;
    private Boolean lastRenderedStreaming;

    private final ChangeListener<String> contentListener = (obs, oldVal, newVal) -> {
        if (boundVm == null) return;
        updateHeaderActions();
        if (boundVm.isStreaming()) {
            pendingBodyRender = true;
            scheduleCoalescedRender();
        } else {
            renderBodyNow();
        }
    };

    private final ChangeListener<String> reasoningListener = (obs, oldVal, newVal) -> {
        if (boundVm == null) return;
        if (boundVm.isStreaming()) {
            pendingReasoningRender = true;
            scheduleCoalescedRender();
        } else {
            renderReasoningNow();
        }
    };

    private final ChangeListener<Boolean> streamListener = (obs, oldVal, isStreaming) -> {
        if (boundVm == null) return;
        updateHeaderStatus();
        updateHeaderActions();
        if (Boolean.FALSE.equals(isStreaming)) {
            streamRenderThrottle.stop();
            pendingBodyRender = false;
            pendingReasoningRender = false;
            renderReasoningNow();
            renderBodyNow();
        }
    };

    private final ChangeListener<Boolean> expandListener = (obs, oldVal, newVal) -> {
        if (boundVm == null) return;
        renderReasoningNow();
    };

    public MessageCell() {
        this(() -> "Sen", () -> "", () -> true, () -> true);
    }

    public MessageCell(Supplier<String> userDisplayNameSupplier, Supplier<String> userAvatarPathSupplier) {
        this(userDisplayNameSupplier, userAvatarPathSupplier, () -> true, () -> true);
    }

    public MessageCell(
        Supplier<String> userDisplayNameSupplier,
        Supplier<String> userAvatarPathSupplier,
        Supplier<Boolean> markdownEnabledSupplier,
        Supplier<Boolean> telemetryEnabledSupplier
    ) {
        this.userDisplayNameSupplier = userDisplayNameSupplier != null ? userDisplayNameSupplier : () -> "Sen";
        this.userAvatarPathSupplier = userAvatarPathSupplier != null ? userAvatarPathSupplier : () -> "";
        this.markdownEnabledSupplier = markdownEnabledSupplier != null ? markdownEnabledSupplier : () -> true;
        this.telemetryEnabledSupplier = telemetryEnabledSupplier != null ? telemetryEnabledSupplier : () -> true;
        row.setPadding(new Insets(4, 8, 4, 8));
        row.setAlignment(Pos.CENTER);
        lane.setMaxWidth(820);
        bubble.setMinWidth(0);
        bodyContainer.setMinWidth(0);
        HBox.setHgrow(lane, Priority.ALWAYS);
        header.setAlignment(Pos.CENTER_LEFT);
        attachRow.setAlignment(Pos.CENTER_LEFT);

        Circle liveDot = new Circle(3.0);
        liveDot.getStyleClass().add("m3-status-ready");
        Label liveText = new Label("Akış");
        liveText.getStyleClass().add("m3-label-success");
        liveText.setStyle("-fx-font-size: 10.5px;");
        liveDot.setManaged(true);
        liveBadge.setAlignment(Pos.CENTER_LEFT);
        liveBadge.setMinWidth(Region.USE_PREF_SIZE);
        liveBadge.getChildren().addAll(liveDot, liveText);

        elapsedLabel.getStyleClass().add("m3-label-muted");
        elapsedLabel.setStyle("-fx-font-size: 10.5px;");
        elapsedLabel.setMinWidth(Region.USE_PREF_SIZE);

        timeLabel.getStyleClass().add("m3-label-muted");
        timeLabel.setStyle("-fx-font-size: 10px; -fx-opacity: 0.70;");
        timeLabel.setMinWidth(Region.USE_PREF_SIZE);

        copyAllBtn.getStyleClass().add("m3-btn-ghost");
        copyAllBtn.setMinWidth(Region.USE_PREF_SIZE);
        copyAllBtn.setStyle("-fx-font-size: 10.5px; -fx-padding: 2 7 2 7;");
        resetCopyButton();
        copyAllBtn.setOnAction(e -> {
            if (boundVm == null || boundVm.getContent().isBlank()) return;
            ClipboardContent cc = new ClipboardContent();
            cc.putString(boundVm.getContent());
            Clipboard.getSystemClipboard().setContent(cc);
            copyAllBtn.setText("Kopyalandı");
            copyAllBtn.setGraphic(AegisIcons.styledIcon(AegisIcons.CHECK, 0.56, "m3-icon-success"));
            copyResetTimer.playFromStart();
        });

        copyResetTimer.setOnFinished(e -> resetCopyButton());

        streamRenderThrottle.setOnFinished(e -> {
            if (boundVm == null) return;
            if (pendingReasoningRender) {
                pendingReasoningRender = false;
                renderReasoningNow();
            }
            if (pendingBodyRender) {
                pendingBodyRender = false;
                renderBodyNow();
            }
        });
    }

    private void resetCopyButton() {
        copyAllBtn.setText("Kopyala");
        copyAllBtn.setGraphic(AegisIcons.styledIcon(AegisIcons.COPY, 0.56));
    }

    private void scheduleCoalescedRender() {
        if (streamRenderThrottle.getStatus() != Animation.Status.RUNNING) {
            streamRenderThrottle.playFromStart();
        }
    }

    @Override
    protected void updateItem(MessageViewModel item, boolean empty) {
        super.updateItem(item, empty);

        streamRenderThrottle.stop();
        copyResetTimer.stop();
        pendingBodyRender = false;
        pendingReasoningRender = false;
        lastRenderedContent = null;
        lastRenderedMarkdownMode = null;
        lastRenderedReasoning = null;
        lastRenderedReasoningExpanded = null;
        lastRenderedStreaming = null;

        if (boundVm != null) {
            boundVm.contentProperty().removeListener(contentListener);
            boundVm.reasoningProperty().removeListener(reasoningListener);
            boundVm.streamingProperty().removeListener(streamListener);
            boundVm.reasoningExpandedProperty().removeListener(expandListener);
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
        boundVm.reasoningProperty().addListener(reasoningListener);
        boundVm.streamingProperty().addListener(streamListener);
        boundVm.reasoningExpandedProperty().addListener(expandListener);

        initializeSkeleton();
        renderReasoningNow();
        renderBodyNow();
    }

    private void initializeSkeleton() {
        boolean isUser = boundVm.getRole() == Role.USER;
        lane.setAlignment(isUser ? Pos.CENTER_RIGHT : Pos.CENTER_LEFT);
        bubble.setMaxWidth(isUser ? 620 : 800);

        bubble.getStyleClass().removeAll("m3-user-bubble", "m3-assistant-bubble");
        bubble.getStyleClass().add(isUser ? "m3-user-bubble" : "m3-assistant-bubble");

        header.getChildren().clear();
        header.getChildren().add(buildAvatar(boundVm.getRole()));

        String rawAuthor = boundVm.getAuthorLabel();
        String authorText = rawAuthor;
        if (boundVm.getRole() == Role.USER) {
            String customNick = userDisplayNameSupplier.get();
            if (customNick != null && !customNick.isBlank()
                    && (rawAuthor == null || rawAuthor.isBlank() || "Sen".equals(rawAuthor) || "Kullanıcı".equals(rawAuthor))) {
                authorText = customNick.trim();
            }
        }
        Label author = new Label(authorText);
        author.getStyleClass().add("m3-title-medium");
        author.setMinWidth(Region.USE_PREF_SIZE);
        header.getChildren().add(author);

        if (!boundVm.getBrainBadge().isBlank()) {
            Label badge = new Label(boundVm.getBrainBadge());
            badge.getStyleClass().add("m3-badge-pill");
            badge.setMinWidth(Region.USE_PREF_SIZE);
            header.getChildren().add(badge);
        }

        timeLabel.setText(boundVm.getFormattedTime());
        header.getChildren().addAll(liveBadge, elapsedLabel, timeLabel);

        Region headerSpacer = new Region();
        HBox.setHgrow(headerSpacer, Priority.ALWAYS);
        header.getChildren().add(headerSpacer);
        header.getChildren().add(copyAllBtn);

        resetCopyButton();
        updateHeaderStatus();
        updateHeaderActions();

        bubble.getChildren().clear();
        bubble.getChildren().add(header);
        bubble.getChildren().add(reasoningContainer);

        attachRow.getChildren().clear();
        if (!boundVm.getAttachedFiles().isEmpty()) {
            for (String f : boundVm.getAttachedFiles()) {
                Label chip = new Label(f);
                chip.setGraphic(AegisIcons.styledIcon(AegisIcons.ATTACHMENT, 0.62, "m3-icon-muted"));
                chip.setGraphicTextGap(5);
                chip.getStyleClass().add("m3-badge-pill");
                attachRow.getChildren().add(chip);
            }
            attachRow.setManaged(true);
            attachRow.setVisible(true);
            bubble.getChildren().add(attachRow);
        } else {
            attachRow.setManaged(false);
            attachRow.setVisible(false);
        }

        bubble.getChildren().add(bodyContainer);

        lane.getChildren().setAll(bubble);
        row.getChildren().setAll(lane);
        setText(null);
        setGraphic(row);
        setStyle("-fx-background-color: transparent;");
    }

    private void updateHeaderStatus() {
        if (boundVm == null) return;
        boolean streaming = boundVm.isStreaming();
        liveBadge.setManaged(streaming);
        liveBadge.setVisible(streaming);

        boolean showTelemetry = telemetryEnabledSupplier.get();
        if (!streaming && showTelemetry && boundVm.getElapsedMs() > 0) {
            int estTokens = Math.max(1, (boundVm.getContent().length() + 3) / 4);
            elapsedLabel.setText(String.format("%.2f sn · ~%d tok", boundVm.getElapsedMs() / 1000.0, estTokens));
            elapsedLabel.setManaged(true);
            elapsedLabel.setVisible(true);
        } else {
            elapsedLabel.setManaged(false);
            elapsedLabel.setVisible(false);
        }
    }

    private void updateHeaderActions() {
        if (boundVm == null) return;
        boolean showCopy = boundVm.getRole() != Role.USER && !boundVm.getContent().isBlank();
        copyAllBtn.setManaged(showCopy);
        copyAllBtn.setVisible(showCopy);
    }

    private void renderBodyNow() {
        if (boundVm == null) return;
        String content = boundVm.getContent();
        boolean useMarkdown = markdownEnabledSupplier.get();
        if (content.equals(lastRenderedContent) && Boolean.valueOf(useMarkdown).equals(lastRenderedMarkdownMode)) {
            return;
        }
        lastRenderedContent = content;
        lastRenderedMarkdownMode = useMarkdown;
        if (useMarkdown) {
            VBox renderedBody = MarkdownRenderer.render(content);
            bodyContainer.getChildren().setAll(renderedBody.getChildren());
        } else {
            Label plain = new Label(content.isBlank() ? "Yanıt üretiliyor..." : content);
            plain.setWrapText(true);
            plain.setMinHeight(Region.USE_PREF_SIZE);
            plain.getStyleClass().add("md-text");
            plain.setStyle("-fx-text-fill: -m3-text-primary;");
            bodyContainer.getChildren().setAll(plain);
        }
    }

    private void renderReasoningNow() {
        if (boundVm == null || boundVm.getReasoning().isBlank()) {
            lastRenderedReasoning = null;
            reasoningContainer.getChildren().clear();
            reasoningContainer.setManaged(false);
            reasoningContainer.setVisible(false);
            return;
        }
        String reasoning = boundVm.getReasoning();
        boolean expanded = boundVm.isReasoningExpanded();
        boolean streaming = boundVm.isStreaming();
        if (reasoning.equals(lastRenderedReasoning)
            && Boolean.valueOf(expanded).equals(lastRenderedReasoningExpanded)
            && Boolean.valueOf(streaming).equals(lastRenderedStreaming)) {
            return;
        }
        lastRenderedReasoning = reasoning;
        lastRenderedReasoningExpanded = expanded;
        lastRenderedStreaming = streaming;
        reasoningContainer.setManaged(true);
        reasoningContainer.setVisible(true);
        reasoningContainer.getChildren().setAll(buildReasoningAccordion(boundVm));
    }

    private Node buildAvatar(Role role) {
        if (role == Role.USER) {
            String avatarPath = userAvatarPathSupplier.get();
            Image loaded = loadAvatarImage(avatarPath);
            if (loaded != null) {
                ImageView iv = new ImageView(loaded);
                iv.setFitWidth(24);
                iv.setFitHeight(24);
                iv.setPreserveRatio(false);
                iv.setSmooth(true);
                iv.setClip(new Circle(12, 12, 12));
                StackPane sp = new StackPane(iv);
                sp.getStyleClass().addAll("msg-avatar", "msg-avatar-user");
                return sp;
            }
            String nick = userDisplayNameSupplier.get();
            if (nick != null && !nick.isBlank() && !"Sen".equalsIgnoreCase(nick.trim()) && !"Kullanıcı".equalsIgnoreCase(nick.trim())) {
                String clean = nick.trim();
                String initials = clean.substring(0, Math.min(2, clean.length())).toUpperCase();
                Label initLabel = new Label(initials);
                initLabel.setStyle("-fx-font-size: 10px; -fx-font-weight: 800; -fx-text-fill: -m3-on-primary;");
                StackPane sp = new StackPane(initLabel);
                sp.getStyleClass().addAll("msg-avatar", "msg-avatar-user");
                return sp;
            }
            SVGPath userIcon = AegisIcons.styledIcon(AegisIcons.USER_AVATAR, 0.56);
            StackPane sp = new StackPane(userIcon);
            sp.getStyleClass().addAll("msg-avatar", "msg-avatar-user");
            return sp;
        } else if (role == Role.COUNCIL_MEMBER) {
            SVGPath councilIcon = AegisIcons.styledIcon(AegisIcons.COUNCIL, 0.56, "m3-icon-tertiary");
            StackPane sp = new StackPane(councilIcon);
            sp.getStyleClass().addAll("msg-avatar", "msg-avatar-ai");
            return sp;
        } else {
            return new KrakenLogoView(20);
        }
    }

    private static Image loadAvatarImage(String pathStr) {
        if (pathStr == null || pathStr.isBlank()) {
            return null;
        }
        return AVATAR_CACHE.computeIfAbsent(pathStr.trim(), p -> {
            try {
                Path path = Path.of(p);
                if (!Files.isRegularFile(path)) {
                    return null;
                }
                Image img = new Image(path.toUri().toString(), 48, 48, true, true, false);
                return img.isError() ? null : img;
            } catch (Exception ex) {
                return null;
            }
        });
    }

    private VBox buildReasoningAccordion(MessageViewModel vm) {
        VBox card = new VBox(4);
        card.getStyleClass().add("m3-reasoning-card");

        boolean expanded = vm.isReasoningExpanded();
        HBox accordionHeader = new HBox(8);
        accordionHeader.setAlignment(Pos.CENTER_LEFT);
        accordionHeader.getStyleClass().add("m3-reasoning-header");

        SVGPath chevron = AegisIcons.styledIcon(
            expanded ? AegisIcons.CHEVRON_DOWN : AegisIcons.CHEVRON_RIGHT,
            0.65,
            "m3-icon-primary"
        );

        Label title = new Label("Düşünce Süreci");
        title.getStyleClass().add("m3-reasoning-title");

        Node subtitleNode;
        if (vm.isStreaming()) {
            HBox liveReason = new HBox(4);
            liveReason.setAlignment(Pos.CENTER_LEFT);
            Circle dot = new Circle(3);
            dot.getStyleClass().add("m3-status-ready");
            reasoningSubtitleLabel = new Label("Canlı akıl yürütülüyor...");
            reasoningSubtitleLabel.getStyleClass().add("m3-reasoning-subtitle");
            liveReason.getChildren().addAll(dot, reasoningSubtitleLabel);
            subtitleNode = liveReason;
        } else {
            int estTokens = Math.max(1, (vm.getReasoning().length() + 3) / 4);
            reasoningSubtitleLabel = new Label("(~" + estTokens + " token)");
            reasoningSubtitleLabel.getStyleClass().add("m3-reasoning-subtitle");
            subtitleNode = reasoningSubtitleLabel;
        }

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Label toggleLabel = new Label(expanded ? "Gizle" : "Göster");
        toggleLabel.getStyleClass().add("m3-label-muted");
        toggleLabel.setStyle("-fx-font-size: 10.5px;");

        accordionHeader.getChildren().addAll(chevron, title, subtitleNode, spacer, toggleLabel);
        accordionHeader.setOnMouseClicked(e -> vm.setReasoningExpanded(!expanded));

        card.getChildren().add(accordionHeader);

        if (expanded) {
            Label reasoningText = new Label(vm.getReasoning().trim());
            reasoningText.setWrapText(true);
            reasoningText.setMinHeight(Region.USE_PREF_SIZE);
            reasoningText.getStyleClass().add("m3-reasoning-body");
            card.getChildren().add(reasoningText);
        }

        return card;
    }
}
