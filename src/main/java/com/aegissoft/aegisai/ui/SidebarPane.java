package com.aegissoft.aegisai.ui;

import com.aegissoft.aegisai.model.Conversation;
import com.aegissoft.aegisai.service.ExportService;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.MenuItem;
import javafx.scene.control.SeparatorMenuItem;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.shape.SVGPath;
import javafx.stage.Window;

import java.util.List;
import java.util.function.Consumer;

public class SidebarPane extends VBox {
    private final ObservableList<Conversation> displayedConversations = FXCollections.observableArrayList();
    private final ListView<Conversation> conversationListView = new ListView<>(displayedConversations);
    private final TextField searchField = new TextField();
    private List<Conversation> allConversations = List.of();

    public SidebarPane(
        Runnable onNewChat,
        Consumer<Conversation> onSelectConversation,
        Runnable onRenameSelected,
        Runnable onDeleteSelected,
        Runnable onOpenSettings,
        Runnable onOpenProfiles,
        Runnable onOpenPersonas,
        Runnable onExportPersonaCapsule,
        Runnable onImportPersonaCapsule
    ) {
        super(10);
        getStyleClass().add("m3-sidebar");
        setPrefWidth(275);
        setMinWidth(250);

        Button newChatBtn = new Button("Yeni Sohbet Başlat");
        newChatBtn.setGraphic(AegisIcons.styledIcon(AegisIcons.PLUS, 0.75, "m3-icon-on-primary"));
        newChatBtn.getStyleClass().add("m3-btn-filled");
        newChatBtn.setMaxWidth(Double.MAX_VALUE);
        newChatBtn.setMinWidth(Region.USE_PREF_SIZE);
        MotionEngine.attachTactilePhysics(newChatBtn);
        newChatBtn.setOnAction(e -> onNewChat.run());

        searchField.setPromptText("Sohbetlerde ara...");
        searchField.textProperty().addListener((obs, oldV, q) -> applyFilter(q));

        Label convHeader = new Label("SOHBET GEÇMİŞİ");
        convHeader.getStyleClass().add("m3-section-header");

        VBox placeholderBox = new VBox(6);
        placeholderBox.setAlignment(Pos.CENTER);
        placeholderBox.setPadding(new Insets(18));
        Label placeholderText = new Label("Henüz eşleşen sohbet yok");
        placeholderText.getStyleClass().add("m3-label-muted");
        placeholderBox.getChildren().addAll(
            AegisIcons.styledIcon(AegisIcons.MESSAGE, 1.0, "m3-icon-muted"),
            placeholderText
        );
        conversationListView.setPlaceholder(placeholderBox);

        conversationListView.getStyleClass().add("m3-nav-list");
        conversationListView.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(Conversation item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setGraphic(null);
                    setContextMenu(null);
                    return;
                }

                HBox row = new HBox(8);
                row.setAlignment(Pos.CENTER_LEFT);
                row.setPadding(new Insets(3, 4, 3, 4));

                SVGPath msgIcon = AegisIcons.styledIcon(AegisIcons.MESSAGE, 0.62, "m3-icon-muted");

                VBox textBox = new VBox(2);
                HBox.setHgrow(textBox, Priority.ALWAYS);

                Label titleLabel = new Label(item.getTitle());
                titleLabel.getStyleClass().add("m3-conv-title");
                titleLabel.setMaxWidth(160);
                titleLabel.setTextOverrun(javafx.scene.control.OverrunStyle.ELLIPSIS);

                HBox metaRow = new HBox(6);
                metaRow.setAlignment(Pos.CENTER_LEFT);

                int msgCount = item.getMessages() != null ? item.getMessages().size() : 0;
                Label countBadge = new Label(msgCount + " msj");
                countBadge.getStyleClass().add("m3-conv-badge");

                String timeStr = formatTime(item.getUpdatedAtEpochMs());
                Label timeLabel = new Label(timeStr);
                timeLabel.getStyleClass().add("m3-conv-subtitle");

                metaRow.getChildren().addAll(countBadge, timeLabel);
                textBox.getChildren().addAll(titleLabel, metaRow);

                row.getChildren().addAll(msgIcon, textBox);

                ContextMenu menu = new ContextMenu();

                MenuItem renameItem = new MenuItem("Yeniden Adlandır");
                renameItem.setOnAction(e -> {
                    conversationListView.getSelectionModel().select(item);
                    onRenameSelected.run();
                });

                MenuItem copyTitleItem = new MenuItem("Başlığı Kopyala");
                copyTitleItem.setOnAction(e -> {
                    javafx.scene.input.ClipboardContent cc = new javafx.scene.input.ClipboardContent();
                    cc.putString(item.getTitle());
                    javafx.scene.input.Clipboard.getSystemClipboard().setContent(cc);
                });

                MenuItem exportMdItem = new MenuItem("Markdown Olarak Dışa Aktar (.md)");
                exportMdItem.setOnAction(e -> exportConversationSafely(item, true));

                MenuItem exportJsonItem = new MenuItem("JSON Olarak Dışa Aktar (.json)");
                exportJsonItem.setOnAction(e -> exportConversationSafely(item, false));

                MenuItem deleteItem = new MenuItem("Sil");
                deleteItem.setOnAction(e -> {
                    conversationListView.getSelectionModel().select(item);
                    confirmAndDelete(item, onDeleteSelected);
                });

                menu.getItems().addAll(
                    renameItem,
                    copyTitleItem,
                    new SeparatorMenuItem(),
                    exportMdItem,
                    exportJsonItem,
                    new SeparatorMenuItem(),
                    deleteItem
                );

                setContextMenu(menu);
                setText(null);
                setGraphic(row);
            }
        });
        VBox.setVgrow(conversationListView, Priority.ALWAYS);

        Button renameBtn = new Button("Adlandır");
        renameBtn.setGraphic(AegisIcons.styledIcon(AegisIcons.EDIT, 0.68));
        renameBtn.setMaxWidth(Double.MAX_VALUE);
        renameBtn.setMinWidth(Region.USE_PREF_SIZE);
        HBox.setHgrow(renameBtn, Priority.ALWAYS);
        renameBtn.setDisable(true);
        renameBtn.setOnAction(e -> onRenameSelected.run());

        Button deleteBtn = new Button("Sil");
        deleteBtn.setGraphic(AegisIcons.styledIcon(AegisIcons.TRASH, 0.68, "m3-icon-on-primary"));
        deleteBtn.getStyleClass().add("m3-btn-danger");
        deleteBtn.setMinWidth(Region.USE_PREF_SIZE);
        deleteBtn.setDisable(true);
        deleteBtn.setOnAction(e -> confirmAndDelete(getSelectedConversation(), onDeleteSelected));

        conversationListView.getSelectionModel().selectedItemProperty().addListener((obs, oldC, selected) -> {
            boolean hasSel = selected != null;
            renameBtn.setDisable(!hasSel);
            deleteBtn.setDisable(!hasSel);
            if (selected != null) {
                onSelectConversation.accept(selected);
            }
        });

        HBox convActions = new HBox(8, renameBtn, deleteBtn);
        convActions.setAlignment(Pos.CENTER_LEFT);

        Label studioHeader = new Label("HIZLI ARAÇLAR");
        studioHeader.getStyleClass().add("m3-section-header");

        Button profilesQuickBtn = new Button("Profiller");
        profilesQuickBtn.setGraphic(AegisIcons.styledIcon(AegisIcons.PLUG, 0.68, "m3-icon-primary"));
        profilesQuickBtn.getStyleClass().add("m3-btn-outlined");
        profilesQuickBtn.setMaxWidth(Double.MAX_VALUE);
        profilesQuickBtn.setTooltip(new Tooltip("Sağlayıcı ve API profillerini yönet"));
        HBox.setHgrow(profilesQuickBtn, Priority.ALWAYS);
        profilesQuickBtn.setOnAction(e -> onOpenProfiles.run());

        Button personasQuickBtn = new Button("Kişilikler");
        personasQuickBtn.setGraphic(AegisIcons.styledIcon(AegisIcons.BRAIN, 0.68, "m3-icon-primary"));
        personasQuickBtn.getStyleClass().add("m3-btn-outlined");
        personasQuickBtn.setMaxWidth(Double.MAX_VALUE);
        personasQuickBtn.setTooltip(new Tooltip("Persona ve sistem karakterlerini düzenle"));
        HBox.setHgrow(personasQuickBtn, Priority.ALWAYS);
        personasQuickBtn.setOnAction(e -> onOpenPersonas.run());

        HBox studioRow = new HBox(8, profilesQuickBtn, personasQuickBtn);
        studioRow.setAlignment(Pos.CENTER_LEFT);

        Button exportCapsuleBtn = new Button("Kapsül Ver");
        exportCapsuleBtn.setGraphic(AegisIcons.styledIcon(AegisIcons.EXPORT, 0.68));
        exportCapsuleBtn.getStyleClass().add("m3-btn-outlined");
        exportCapsuleBtn.setMaxWidth(Double.MAX_VALUE);
        exportCapsuleBtn.setTooltip(new Tooltip("Kişilik hafıza kapsülünü dışa aktar (.aegis-persona.json)"));
        HBox.setHgrow(exportCapsuleBtn, Priority.ALWAYS);
        exportCapsuleBtn.setOnAction(e -> onExportPersonaCapsule.run());

        Button importCapsuleBtn = new Button("Kapsül Al");
        importCapsuleBtn.setGraphic(AegisIcons.styledIcon(AegisIcons.IMPORT, 0.68));
        importCapsuleBtn.getStyleClass().add("m3-btn-outlined");
        importCapsuleBtn.setMaxWidth(Double.MAX_VALUE);
        importCapsuleBtn.setTooltip(new Tooltip("Kişilik hafıza kapsülünü içe aktar"));
        HBox.setHgrow(importCapsuleBtn, Priority.ALWAYS);
        importCapsuleBtn.setOnAction(e -> onImportPersonaCapsule.run());

        HBox capsuleRow = new HBox(8, exportCapsuleBtn, importCapsuleBtn);
        capsuleRow.setAlignment(Pos.CENTER_LEFT);

        Button settingsBtn = new Button("Ayarlar & Sistem Merkezi");
        settingsBtn.setGraphic(AegisIcons.styledIcon(AegisIcons.SETTINGS, 0.78, "m3-icon-primary"));
        settingsBtn.getStyleClass().add("m3-btn-tonal");
        settingsBtn.setMaxWidth(Double.MAX_VALUE);
        settingsBtn.setMinWidth(Region.USE_PREF_SIZE);
        MotionEngine.attachTactilePhysics(settingsBtn);
        settingsBtn.setOnAction(e -> onOpenSettings.run());

        getChildren().addAll(
            newChatBtn,
            searchField,
            convHeader,
            conversationListView,
            convActions,
            studioHeader,
            studioRow,
            capsuleRow,
            settingsBtn
        );
    }

    private void confirmAndDelete(Conversation target, Runnable onDeleteSelected) {
        if (target == null) return;
        Window owner = getScene() != null ? getScene().getWindow() : null;
        boolean ok = MaterialDialog.showConfirm(
            owner,
            "Sohbeti Sil",
            "\"" + target.getTitle() + "\" silinsin mi?",
            "Bu sohbet ve içindeki mesaj geçmişi kalıcı olarak kaldırılacak."
        );
        if (ok) {
            onDeleteSelected.run();
        }
    }

    public void setConversations(List<Conversation> conversations, Conversation selected) {
        this.allConversations = conversations != null ? List.copyOf(conversations) : List.of();
        applyFilter(searchField.getText());
        if (selected != null) {
            for (Conversation c : displayedConversations) {
                if (c.getId().equals(selected.getId())) {
                    conversationListView.getSelectionModel().select(c);
                    break;
                }
            }
        }
    }

    public Conversation getSelectedConversation() {
        return conversationListView.getSelectionModel().getSelectedItem();
    }

    private void applyFilter(String query) {
        if (query == null || query.isBlank()) {
            displayedConversations.setAll(allConversations);
            return;
        }
        String lower = query.trim().toLowerCase();
        displayedConversations.setAll(
            allConversations.stream()
                .filter(c -> c.getTitle().toLowerCase().contains(lower))
                .toList()
        );
    }

    private void exportConversationSafely(Conversation conversation, boolean isMarkdown) {
        if (conversation == null) {
            return;
        }
        javafx.stage.FileChooser chooser = new javafx.stage.FileChooser();
        String safeTitle = conversation.getTitle().replaceAll("[^a-zA-Z0-9_-]", "_");
        if (safeTitle.isBlank()) {
            safeTitle = "sohbet";
        }
        chooser.setInitialFileName(safeTitle + (isMarkdown ? ".md" : ".json"));
        chooser.getExtensionFilters().add(
            isMarkdown
                ? new javafx.stage.FileChooser.ExtensionFilter("Markdown Dosyası (*.md)", "*.md")
                : new javafx.stage.FileChooser.ExtensionFilter("JSON Dosyası (*.json)", "*.json")
        );
        Window owner = getScene() != null ? getScene().getWindow() : null;
        java.io.File dest = chooser.showSaveDialog(owner);
        if (dest != null) {
            try {
                ExportService exportService = new ExportService();
                if (isMarkdown) {
                    exportService.exportToMarkdownFile(conversation, dest.toPath());
                } else {
                    exportService.exportToJsonFile(conversation, dest.toPath());
                }
            } catch (Exception ex) {
                MaterialDialog.showError(owner, "Dışa Aktarma Hatası", "Sohbet dışa aktarılamadı", ex.getMessage());
            }
        }
    }

    private static String formatTime(long epochMs) {
        if (epochMs <= 0) {
            return "";
        }
        java.time.Instant instant = java.time.Instant.ofEpochMilli(epochMs);
        java.time.ZonedDateTime dt = instant.atZone(java.time.ZoneId.systemDefault());
        java.time.LocalDate today = java.time.LocalDate.now();
        if (dt.toLocalDate().equals(today)) {
            return dt.format(java.time.format.DateTimeFormatter.ofPattern("HH:mm"));
        } else {
            return dt.format(java.time.format.DateTimeFormatter.ofPattern("dd MMM"));
        }
    }
}
