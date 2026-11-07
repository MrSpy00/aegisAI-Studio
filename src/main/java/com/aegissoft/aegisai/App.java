package com.aegissoft.aegisai;

import com.aegissoft.aegisai.ui.ChatController;
import com.aegissoft.aegisai.ui.KrakenLogoView;
import com.aegissoft.aegisai.ui.MainView;
import com.aegissoft.aegisai.ui.ThemeManager;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCodeCombination;
import javafx.scene.input.KeyCombination;
import javafx.stage.Stage;
import javafx.stage.StageStyle;

import javax.imageio.ImageIO;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Objects;

public class App extends Application {
    private ChatController controller;

    @Override
    public void init() {
        initAppUserModelId();
        initTaskbarIcon();
    }

    @Override
    public void start(Stage stage) {
        stage.initStyle(StageStyle.UNDECORATED);
        KrakenLogoView.applyStageIcons(stage);

        this.controller = new ChatController(stage);
        MainView root = controller.getMainView();

        Scene scene = new Scene(root, 1480, 900);
        String stylesheet = Objects.requireNonNull(
            getClass().getResource("/styles/material-you-base.css"),
            "Material You stylesheet bulunamadı"
        ).toExternalForm();
        scene.getStylesheets().add(stylesheet);
        ThemeManager.applyTheme(root, controller.getActiveTheme());

        scene.getAccelerators().put(
            new KeyCodeCombination(KeyCode.K, KeyCombination.CONTROL_DOWN),
            controller::openCommandPalette
        );
        scene.getAccelerators().put(
            new KeyCodeCombination(KeyCode.COMMA, KeyCombination.CONTROL_DOWN),
            controller::openSettingsDialog
        );
        scene.getAccelerators().put(
            new KeyCodeCombination(KeyCode.N, KeyCombination.CONTROL_DOWN),
            controller::createNewConversation
        );

        stage.setTitle("aegisAI Studio — Kalıcı Persona Varlığı & Çoklu Beyin Çalışma İstasyonu");
        stage.setMinWidth(1160);
        stage.setMinHeight(720);
        stage.setScene(scene);
        stage.setOnCloseRequest(e -> controller.onApplicationStopping());
        stage.show();
    }

    private static void initAppUserModelId() {
        try {
            if (System.getProperty("os.name", "").toLowerCase().contains("win")) {
                Class<?> arenaClass = Class.forName("java.lang.foreign.Arena");
                Object arena = arenaClass.getMethod("ofAuto").invoke(null);
                Class<?> linkerClass = Class.forName("java.lang.foreign.Linker");
                Object linker = linkerClass.getMethod("nativeLinker").invoke(null);
                Class<?> symbolLookupClass = Class.forName("java.lang.foreign.SymbolLookup");
                Object globalArena = arenaClass.getMethod("global").invoke(null);
                Object shell32 = symbolLookupClass.getMethod("libraryLookup", String.class, arenaClass).invoke(null, "shell32", globalArena);
                java.util.Optional<?> funcOpt = (java.util.Optional<?>) symbolLookupClass.getMethod("find", String.class).invoke(shell32, "SetCurrentProcessExplicitAppUserModelID");
                if (funcOpt.isPresent()) {
                    Object func = funcOpt.get();
                    Class<?> valueLayoutClass = Class.forName("java.lang.foreign.ValueLayout");
                    Object javaInt = valueLayoutClass.getField("JAVA_INT").get(null);
                    Object address = valueLayoutClass.getField("ADDRESS").get(null);
                    Class<?> functionDescriptorClass = Class.forName("java.lang.foreign.FunctionDescriptor");
                    Class<?> memoryLayoutClass = Class.forName("java.lang.foreign.MemoryLayout");
                    Object argLayouts = java.lang.reflect.Array.newInstance(memoryLayoutClass, 1);
                    java.lang.reflect.Array.set(argLayouts, 0, address);
                    Object descriptor = functionDescriptorClass.getMethod("of", memoryLayoutClass, Class.forName("[Ljava.lang.foreign.MemoryLayout;"))
                        .invoke(null, javaInt, argLayouts);
                    Class<?> memorySegmentClass = Class.forName("java.lang.foreign.MemorySegment");
                    java.lang.invoke.MethodHandle handle = (java.lang.invoke.MethodHandle) linkerClass.getMethod("downcallHandle", memorySegmentClass, functionDescriptorClass)
                        .invoke(linker, func, descriptor);
                    Object appUserModelId = arenaClass.getMethod("allocateFrom", String.class, java.nio.charset.Charset.class)
                        .invoke(arena, "aegissoft.aegisai.studio", java.nio.charset.StandardCharsets.UTF_16LE);
                    handle.invoke(appUserModelId);
                }
            }
        } catch (Throwable ignored) {
        }
    }

    private static void initTaskbarIcon() {
        try {
            if (java.awt.Taskbar.isTaskbarSupported()) {
                java.awt.Taskbar taskbar = java.awt.Taskbar.getTaskbar();
                if (taskbar.isSupported(java.awt.Taskbar.Feature.ICON_IMAGE)) {
                    InputStream stream = App.class.getResourceAsStream("/icons/aegis-kraken-256.png");
                    if (stream != null) {
                        java.awt.Image awtIcon = ImageIO.read(stream);
                        taskbar.setIconImage(awtIcon);
                    }
                }
            }
        } catch (Throwable ignored) {
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}
