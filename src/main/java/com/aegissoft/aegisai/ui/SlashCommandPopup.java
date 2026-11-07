package com.aegissoft.aegisai.ui;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

public class SlashCommandPopup extends VBox {
    private final List<SlashCommand> allCommands = new ArrayList<>();
    private final ObservableList<SlashCommand> filteredCommands = FXCollections.observableArrayList();
    private final ListView<SlashCommand> listView = new ListView<>(filteredCommands);
    private final Label countBadge = new Label("0");
    private final Consumer<SlashCommand> onCommandSelected;

    public SlashCommandPopup(Consumer<SlashCommand> onCommandSelected) {
        this.onCommandSelected = Objects.requireNonNull(onCommandSelected, "onCommandSelected null olamaz.");

        getStyleClass().add("slash-popup-container");
        setStyle("-fx-background-color: -m3-surface-container-high; -fx-background-radius: 16px; -fx-border-color: -m3-outline-subtle; -fx-border-radius: 16px; -fx-border-width: 1px; -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.35), 16, 0.2, 0, 4);");
        setPadding(new Insets(10, 12, 10, 12));
        setSpacing(8);
        setMaxHeight(260);
        setPrefHeight(230);
        setVisible(false);
        setManaged(false);

        HBox header = new HBox(8);
        header.setAlignment(Pos.CENTER_LEFT);

        Label title = new Label("⚡ Hızlı Komutlar & Slash Menüsü");
        title.setStyle("-fx-font-weight: bold; -fx-text-fill: -m3-primary; -fx-font-size: 13px;");

        countBadge.setStyle("-fx-background-color: -m3-primary; -fx-text-fill: -m3-surface-low; -fx-background-radius: 10px; -fx-padding: 1 7 1 7; -fx-font-size: 11px; -fx-font-weight: bold;");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Label hint = new Label("↑↓ Gezin · Enter/Tab Çalıştır · Esc Kapat");
        hint.setStyle("-fx-text-fill: -m3-outline; -fx-font-size: 11px;");

        header.getChildren().addAll(title, countBadge, spacer, hint);

        listView.setStyle("-fx-background-color: transparent; -fx-background-insets: 0; -fx-padding: 0;");
        listView.setCellFactory(lv -> new CommandListCell());
        VBox.setVgrow(listView, Priority.ALWAYS);

        listView.setOnMouseClicked(e -> {
            if (e.getClickCount() >= 1) {
                commitSelection();
            }
        });

        getChildren().addAll(header, listView);
    }

    public void registerCommands(List<SlashCommand> commands) {
        if (commands != null) {
            allCommands.clear();
            allCommands.addAll(commands);
            filteredCommands.setAll(allCommands);
            countBadge.setText(String.valueOf(allCommands.size()));
            hide();
        }
    }

    public void filter(String query) {
        if (query == null || !query.trim().startsWith("/")) {
            hide();
            return;
        }
        String clean = query.trim();
        List<SlashCommand> matched = new ArrayList<>();
        for (SlashCommand cmd : allCommands) {
            if (cmd.matches(clean)) {
                matched.add(cmd);
            }
        }
        filteredCommands.setAll(matched);
        countBadge.setText(String.valueOf(matched.size()));

        if (matched.isEmpty()) {
            hide();
        } else {
            show();
            listView.getSelectionModel().select(0);
        }
    }

    public boolean handleKeyNavigation(KeyEvent event) {
        if (!isVisible()) {
            return false;
        }
        if (event.getCode() == KeyCode.UP) {
            int current = listView.getSelectionModel().getSelectedIndex();
            if (current > 0) {
                listView.getSelectionModel().select(current - 1);
                listView.scrollTo(current - 1);
            }
            event.consume();
            return true;
        }
        if (event.getCode() == KeyCode.DOWN) {
            int current = listView.getSelectionModel().getSelectedIndex();
            if (current < filteredCommands.size() - 1) {
                listView.getSelectionModel().select(current + 1);
                listView.scrollTo(current + 1);
            }
            event.consume();
            return true;
        }
        if (event.getCode() == KeyCode.ENTER || event.getCode() == KeyCode.TAB) {
            commitSelection();
            event.consume();
            return true;
        }
        if (event.getCode() == KeyCode.ESCAPE) {
            hide();
            event.consume();
            return true;
        }
        return false;
    }

    public void commitSelection() {
        SlashCommand selected = listView.getSelectionModel().getSelectedItem();
        if (selected != null) {
            hide();
            onCommandSelected.accept(selected);
        }
    }

    public void show() {
        if (!isVisible()) {
            setVisible(true);
            setManaged(true);
        }
    }

    public void hide() {
        if (isVisible()) {
            setVisible(false);
            setManaged(false);
        }
    }

    public boolean isShowingMenu() {
        return isVisible();
    }

    private static class CommandListCell extends ListCell<SlashCommand> {
        @Override
        protected void updateItem(SlashCommand item, boolean empty) {
            super.updateItem(item, empty);
            if (empty || item == null) {
                setText(null);
                setGraphic(null);
                setStyle("-fx-background-color: transparent;");
            } else {
                HBox row = new HBox(10);
                row.setAlignment(Pos.CENTER_LEFT);
                row.setPadding(new Insets(5, 8, 5, 8));

                Label cmdLabel = new Label(item.command());
                cmdLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: -m3-primary; -fx-font-family: 'Consolas', 'Courier New', monospace; -fx-font-size: 13px; -fx-background-color: -m3-surface-low; -fx-background-radius: 6px; -fx-padding: 2 6 2 6;");

                VBox details = new VBox(2);
                Label desc = new Label(item.description());
                desc.setStyle("-fx-text-fill: -m3-on-surface; -fx-font-size: 12px;");

                Label syntax = new Label(item.syntax() != null && !item.syntax().isBlank() ? item.syntax() : item.command());
                syntax.setStyle("-fx-text-fill: -m3-outline; -fx-font-size: 11px; -fx-font-family: 'Consolas', monospace;");

                details.getChildren().addAll(desc, syntax);
                HBox.setHgrow(details, Priority.ALWAYS);

                Label catLabel = new Label(item.category());
                catLabel.setStyle("-fx-text-fill: -m3-outline; -fx-font-size: 10px; -fx-border-color: -m3-outline-subtle; -fx-border-radius: 8px; -fx-padding: 1 5 1 5;");

                row.getChildren().addAll(cmdLabel, details, catLabel);
                setGraphic(row);
                setStyle("-fx-background-color: transparent;");
            }
        }
    }
}
