package com.aegissoft.aegisai.ui;

import com.aegissoft.aegisai.model.Conversation;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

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
        newChatBtn.setGraphic(AegisIcons.icon(AegisIcons.PLUS, 0.75, "#FFFFFF"));
        newChatBtn.getStyleClass().add("m3-btn-filled");
        newChatBtn.setMaxWidth(Double.MAX_VALUE);
        newChatBtn.setMinWidth(Region.USE_PREF_SIZE);
        MotionEngine.attachTactilePhysics(newChatBtn);
        newChatBtn.setOnAction(e -> onNewChat.run());

        searchField.setPromptText("Sohbetlerde ara...");
        searchField.textProperty().addListener((obs, oldV, q) -> applyFilter(q));

        Label convHeader = new Label("SOHBET GEÇMİŞİ");
        convHeader.getStyleClass().add("m3-section-header");

        conversationListView.getStyleClass().add("m3-nav-list");
        conversationListView.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(Conversation item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setGraphic(null);
                } else {
                    setText(item.getTitle());
                }
            }
        });
        VBox.setVgrow(conversationListView, Priority.ALWAYS);
        conversationListView.getSelectionModel().selectedItemProperty().addListener((obs, oldC, selected) -> {
            if (selected != null) {
                onSelectConversation.accept(selected);
            }
        });

        Button renameBtn = new Button("Yeniden Adlandır");
        renameBtn.setMaxWidth(Double.MAX_VALUE);
        renameBtn.setMinWidth(Region.USE_PREF_SIZE);
        HBox.setHgrow(renameBtn, Priority.ALWAYS);
        renameBtn.setOnAction(e -> onRenameSelected.run());

        Button deleteBtn = new Button("Sil");
        deleteBtn.getStyleClass().add("m3-btn-danger");
        deleteBtn.setMinWidth(Region.USE_PREF_SIZE);
        deleteBtn.setOnAction(e -> onDeleteSelected.run());

        HBox convActions = new HBox(8, renameBtn, deleteBtn);
        convActions.setAlignment(Pos.CENTER_LEFT);

        Button settingsBtn = new Button("Ayarlar & Sistem Merkezi");
        settingsBtn.setGraphic(AegisIcons.icon(AegisIcons.SETTINGS, 0.78, "#81C995"));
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
            settingsBtn
        );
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
}
