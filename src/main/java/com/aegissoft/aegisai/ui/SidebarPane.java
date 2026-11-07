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

        Button newChatBtn = new Button("+ Yeni Sohbet Başlat");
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

        Label mgmtHeader = new Label("YÖNETİM & TAŞINABİLİRLİK");
        mgmtHeader.getStyleClass().add("m3-section-header");
        mgmtHeader.setPadding(new Insets(6, 0, 0, 0));

        Button settingsBtn = new Button("⚙ Ayarlar & 42 Sağlayıcı Merkezi");
        settingsBtn.getStyleClass().add("m3-btn-tonal");
        settingsBtn.setMaxWidth(Double.MAX_VALUE);
        settingsBtn.setMinWidth(Region.USE_PREF_SIZE);
        MotionEngine.attachTactilePhysics(settingsBtn);
        settingsBtn.setOnAction(e -> onOpenSettings.run());

        Button profilesBtn = new Button("Beyin Profilleri & Kasa");
        profilesBtn.getStyleClass().add("m3-btn-tonal");
        profilesBtn.setMaxWidth(Double.MAX_VALUE);
        profilesBtn.setMinWidth(Region.USE_PREF_SIZE);
        MotionEngine.attachTactilePhysics(profilesBtn);
        profilesBtn.setOnAction(e -> onOpenProfiles.run());

        Button personasBtn = new Button("Persona Varlıkları");
        personasBtn.getStyleClass().add("m3-btn-tonal");
        personasBtn.setMaxWidth(Double.MAX_VALUE);
        personasBtn.setMinWidth(Region.USE_PREF_SIZE);
        MotionEngine.attachTactilePhysics(personasBtn);
        personasBtn.setOnAction(e -> onOpenPersonas.run());

        Button exportAegisBtn = new Button(".aegis Dışa Aktar");
        exportAegisBtn.setMaxWidth(Double.MAX_VALUE);
        exportAegisBtn.setMinWidth(Region.USE_PREF_SIZE);
        HBox.setHgrow(exportAegisBtn, Priority.ALWAYS);
        exportAegisBtn.setOnAction(e -> onExportPersonaCapsule.run());

        Button importAegisBtn = new Button(".aegis İçe Al");
        importAegisBtn.setMaxWidth(Double.MAX_VALUE);
        importAegisBtn.setMinWidth(Region.USE_PREF_SIZE);
        HBox.setHgrow(importAegisBtn, Priority.ALWAYS);
        importAegisBtn.setOnAction(e -> onImportPersonaCapsule.run());

        HBox capsuleRow = new HBox(8, exportAegisBtn, importAegisBtn);

        getChildren().addAll(
            newChatBtn,
            searchField,
            convHeader,
            conversationListView,
            convActions,
            mgmtHeader,
            settingsBtn,
            profilesBtn,
            personasBtn,
            capsuleRow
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
