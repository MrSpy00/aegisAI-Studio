package com.aegissoft.aegisai.ui;

import com.aegissoft.aegisai.memory.MemoryStore;
import com.aegissoft.aegisai.model.Goal;
import com.aegissoft.aegisai.model.Persona;
import com.aegissoft.aegisai.storage.JsonPersonaRepository;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.StageStyle;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

public class PersonaDialog {
    private final JsonPersonaRepository personaRepository;
    private final MemoryStore memoryStore;
    private final Runnable onPersonasChanged;

    public PersonaDialog(
        JsonPersonaRepository personaRepository,
        MemoryStore memoryStore,
        Runnable onPersonasChanged
    ) {
        this.personaRepository = personaRepository;
        this.memoryStore = memoryStore;
        this.onPersonasChanged = onPersonasChanged;
    }

    public void show(Stage owner, ThemeManager.MaterialTheme activeTheme) {
        Stage stage = new Stage(StageStyle.UNDECORATED);
        stage.initOwner(owner);
        stage.initModality(Modality.WINDOW_MODAL);
        stage.setTitle("Kalıcı Persona Varlıkları Yönetimi (Kişi Kalır, Model Değişir)");
        KrakenLogoView.applyStageIcons(stage);

        BorderPane root = new BorderPane();
        root.getStyleClass().add("app-root-frame");
        root.setPrefSize(860, 580);

        HBox titleBar = new HBox(12);
        titleBar.getStyleClass().add("window-titlebar");
        titleBar.setAlignment(Pos.CENTER_LEFT);

        KrakenLogoView logo = new KrakenLogoView(20);
        Label titleLabel = new Label("Kalıcı Persona Varlıkları Yönetimi");
        titleLabel.setStyle("-fx-font-weight: bold; -fx-font-size: 13.5px; -fx-text-fill: -m3-text-primary;");

        Label subtitleLabel = new Label("Kişi Kalır, Model Değişir");
        subtitleLabel.getStyleClass().add("muted-label");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button closeTopBtn = new Button("✕");
        closeTopBtn.getStyleClass().add("window-close-btn");
        closeTopBtn.setOnAction(e -> stage.close());

        titleBar.getChildren().addAll(logo, titleLabel, subtitleLabel, spacer, closeTopBtn);

        WindowChromeHelper chromeHelper = new WindowChromeHelper(stage, 680, 480);
        chromeHelper.attachHeaderDrag(titleBar, null);
        chromeHelper.attachEdgeResize(root);
        root.setTop(titleBar);

        ListView<Persona> personaListView = new ListView<>(
            FXCollections.observableArrayList(personaRepository.findAll())
        );
        personaListView.setPrefWidth(250);
        personaListView.getStyleClass().add("m3-nav-list");

        Button newPersonaBtn = new Button("+ Yeni Persona Varlığı");
        newPersonaBtn.getStyleClass().add("m3-btn-tonal");
        newPersonaBtn.setMaxWidth(Double.MAX_VALUE);

        Button deletePersonaBtn = new Button("Seçili Personayı Sil");
        deletePersonaBtn.getStyleClass().add("m3-btn-danger");
        deletePersonaBtn.setMaxWidth(Double.MAX_VALUE);

        VBox leftBox = new VBox(10, new Label("Yaşayan Personalar"), personaListView, newPersonaBtn, deletePersonaBtn);
        VBox.setVgrow(personaListView, Priority.ALWAYS);
        leftBox.getStyleClass().add("m3-card");

        TextField nameField = new TextField();
        TextField roleField = new TextField();
        TextField styleField = new TextField();
        TextArea identityArea = new TextArea();
        identityArea.setWrapText(true);
        identityArea.setPrefRowCount(4);

        TextArea valuesArea = new TextArea();
        valuesArea.setWrapText(true);
        valuesArea.setPrefRowCount(3);
        valuesArea.setPromptText("Her satıra bir çekirdek değer (Core Value) yazın...");

        TextArea goalsArea = new TextArea();
        goalsArea.setWrapText(true);
        goalsArea.setPrefRowCount(2);
        goalsArea.setPromptText("Her satıra bir otonom hedef (Goal) yazın...");

        CheckBox objectionCheck = new CheckBox("Yapıcı Özerk İtiraz (AutonomyPolicy: Değerlere aykırı isteklere gerekçeli itiraz edebilir)");
        objectionCheck.setSelected(true);

        Button saveBtn = new Button("Persona Varlığını Kaydet");
        saveBtn.getStyleClass().add("m3-btn-filled");
        saveBtn.setMinWidth(Region.USE_PREF_SIZE);
        MotionEngine.attachTactilePhysics(saveBtn);

        Button closeBtn = new Button("Kapat");
        closeBtn.setMinWidth(Region.USE_PREF_SIZE);
        HBox actionRow = new HBox(10, new Region(), closeBtn, saveBtn);
        HBox.setHgrow(actionRow.getChildren().get(0), Priority.ALWAYS);
        actionRow.setAlignment(Pos.CENTER_RIGHT);

        VBox form = new VBox(
            8,
            new Label("Persona Adı:"), nameField,
            new Label("Uzmanlık / Rol Unvanı:"), roleField,
            new Label("İletişim Tarzı:"), styleField,
            new Label("Kimlik Çerçevesi (Identity Frame):"), identityArea,
            new Label("Çekirdek Değerler (Her satıra bir ilke):"), valuesArea,
            new Label("Aktif Hedefler (Her satıra bir hedef):"), goalsArea,
            objectionCheck,
            actionRow
        );
        form.getStyleClass().add("m3-card-elevated");
        BorderPane.setMargin(form, new Insets(0, 0, 0, 14));

        personaListView.getSelectionModel().selectedItemProperty().addListener((obs, oldP, sel) -> {
            if (sel == null) {
                return;
            }
            nameField.setText(sel.getName());
            roleField.setText(sel.getRoleTitle());
            styleField.setText(sel.getCommunicationStyle());
            identityArea.setText(sel.getIdentityFrame());
            valuesArea.setText(String.join("\n", sel.getCoreValues()));
            goalsArea.setText(sel.getGoals().stream().map(Goal::getDescription).collect(Collectors.joining("\n")));
            objectionCheck.setSelected(sel.isAutonomousObjectionEnabled());
        });

        newPersonaBtn.setOnAction(e -> {
            Persona p = new Persona();
            p.setName("Yeni Uzman Persona");
            p.setRoleTitle("Sistem & Yazılım Mimarı");
            personaRepository.save(p);
            personaListView.setItems(FXCollections.observableArrayList(personaRepository.findAll()));
            personaListView.getSelectionModel().select(p);
            onPersonasChanged.run();
        });

        deletePersonaBtn.setOnAction(e -> {
            Persona sel = personaListView.getSelectionModel().getSelectedItem();
            if (sel != null) {
                if (personaRepository.findAll().size() <= 1) {
                    MaterialDialog.showWarning(stage, "Persona Uyarısı", "Persona silinemez", "Sistemde en az bir Persona varlığı bulunmalıdır.");
                    return;
                }
                personaRepository.deleteById(sel.getId());
                memoryStore.clearAll(sel.getId());
                personaListView.setItems(FXCollections.observableArrayList(personaRepository.findAll()));
                personaListView.getSelectionModel().selectFirst();
                onPersonasChanged.run();
            }
        });

        saveBtn.setOnAction(e -> {
            Persona sel = personaListView.getSelectionModel().getSelectedItem();
            if (sel == null) {
                sel = new Persona();
            }
            try {
                sel.setName(nameField.getText());
                sel.setRoleTitle(roleField.getText());
                sel.setCommunicationStyle(styleField.getText());
                sel.setIdentityFrame(identityArea.getText());

                List<String> values = Arrays.stream(valuesArea.getText().split("\r?\n"))
                    .map(String::trim)
                    .filter(s -> !s.isEmpty())
                    .toList();
                sel.setCoreValues(values);

                List<Goal> goals = Arrays.stream(goalsArea.getText().split("\r?\n"))
                    .map(String::trim)
                    .filter(s -> !s.isEmpty())
                    .map(desc -> new Goal(desc, 1, 0.35))
                    .toList();
                sel.setGoals(goals);
                sel.setAutonomousObjectionEnabled(objectionCheck.isSelected());

                personaRepository.save(sel);
                personaListView.setItems(FXCollections.observableArrayList(personaRepository.findAll()));
                personaListView.getSelectionModel().select(sel);
                onPersonasChanged.run();
            } catch (IllegalArgumentException ex) {
                MaterialDialog.showError(stage, "Persona Kayıt Hatası", "Girdi doğrulanamadı", ex.getMessage());
            }
        });

        closeBtn.setOnAction(e -> stage.close());

        if (!personaListView.getItems().isEmpty()) {
            personaListView.getSelectionModel().selectFirst();
        }

        HBox bodyBox = new HBox(12, leftBox, form);
        bodyBox.setPadding(new Insets(14, 16, 16, 16));
        HBox.setHgrow(form, Priority.ALWAYS);
        root.setCenter(bodyBox);

        Scene scene = new Scene(root);
        scene.getStylesheets().add(getClass().getResource("/styles/material-you-base.css").toExternalForm());
        ThemeManager.applyTheme(root, activeTheme);
        stage.setScene(scene);
        stage.show();
    }
}
