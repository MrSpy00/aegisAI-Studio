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
        applyNativeWindowIcon(stage.getTitle());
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
                        .invoke(arena, "aegissoft.aegisai.studio\0", java.nio.charset.StandardCharsets.UTF_16LE);
                    handle.invoke(appUserModelId);
                }
            }
        } catch (Throwable ignored) {
        }
    }

    private static void applyNativeWindowIcon(String windowTitle) {
        try {
            if (!System.getProperty("os.name", "").toLowerCase().contains("win")) {
                return;
            }
            Class<?> arenaClass = Class.forName("java.lang.foreign.Arena");
            Object arena = arenaClass.getMethod("ofAuto").invoke(null);
            Class<?> linkerClass = Class.forName("java.lang.foreign.Linker");
            Object linker = linkerClass.getMethod("nativeLinker").invoke(null);
            Class<?> symbolLookupClass = Class.forName("java.lang.foreign.SymbolLookup");
            Object globalArena = arenaClass.getMethod("global").invoke(null);
            Object user32 = symbolLookupClass.getMethod("libraryLookup", String.class, arenaClass).invoke(null, "user32", globalArena);

            Class<?> valueLayoutClass = Class.forName("java.lang.foreign.ValueLayout");
            Object javaInt = valueLayoutClass.getField("JAVA_INT").get(null);
            Object javaLong = valueLayoutClass.getField("JAVA_LONG").get(null);
            Object address = valueLayoutClass.getField("ADDRESS").get(null);
            Class<?> functionDescriptorClass = Class.forName("java.lang.foreign.FunctionDescriptor");
            Class<?> memoryLayoutClass = Class.forName("java.lang.foreign.MemoryLayout");
            Class<?> memorySegmentClass = Class.forName("java.lang.foreign.MemorySegment");

            java.util.Optional<?> findWindowOpt = (java.util.Optional<?>) symbolLookupClass.getMethod("find", String.class).invoke(user32, "FindWindowW");
            java.util.Optional<?> sendMessageOpt = (java.util.Optional<?>) symbolLookupClass.getMethod("find", String.class).invoke(user32, "SendMessageW");
            java.util.Optional<?> loadImageOpt = (java.util.Optional<?>) symbolLookupClass.getMethod("find", String.class).invoke(user32, "LoadImageW");

            if (findWindowOpt.isPresent() && sendMessageOpt.isPresent() && loadImageOpt.isPresent()) {
                Object findWindowFunc = findWindowOpt.get();
                Object sendMessageFunc = sendMessageOpt.get();
                Object loadImageFunc = loadImageOpt.get();

                Object findWindowArgLayouts = java.lang.reflect.Array.newInstance(memoryLayoutClass, 2);
                java.lang.reflect.Array.set(findWindowArgLayouts, 0, address);
                java.lang.reflect.Array.set(findWindowArgLayouts, 1, address);
                Object findWindowDesc = functionDescriptorClass.getMethod("of", memoryLayoutClass, Class.forName("[Ljava.lang.foreign.MemoryLayout;"))
                    .invoke(null, address, findWindowArgLayouts);
                java.lang.invoke.MethodHandle findWindowHandle = (java.lang.invoke.MethodHandle) linkerClass.getMethod("downcallHandle", memorySegmentClass, functionDescriptorClass)
                    .invoke(linker, findWindowFunc, findWindowDesc);

                Object titleSegment = arenaClass.getMethod("allocateFrom", String.class, java.nio.charset.Charset.class)
                    .invoke(arena, windowTitle + "\0", java.nio.charset.StandardCharsets.UTF_16LE);

                Object nullAddress = memorySegmentClass.getField("NULL").get(null);
                Object hwnd = findWindowHandle.invoke(nullAddress, titleSegment);
                long hwndVal = (long) memorySegmentClass.getMethod("address").invoke(hwnd);
                if (hwndVal != 0) {
                    java.nio.file.Path iconPath = java.nio.file.Path.of("src/main/resources/icons/aegis-kraken.ico").toAbsolutePath();
                    if (!java.nio.file.Files.exists(iconPath)) {
                        iconPath = java.nio.file.Path.of("target/classes/icons/aegis-kraken.ico").toAbsolutePath();
                    }
                    if (java.nio.file.Files.exists(iconPath)) {
                        Object pathSegment = arenaClass.getMethod("allocateFrom", String.class, java.nio.charset.Charset.class)
                            .invoke(arena, iconPath.toString() + "\0", java.nio.charset.StandardCharsets.UTF_16LE);

                        Object loadImageArgLayouts = java.lang.reflect.Array.newInstance(memoryLayoutClass, 6);
                        java.lang.reflect.Array.set(loadImageArgLayouts, 0, address);
                        java.lang.reflect.Array.set(loadImageArgLayouts, 1, address);
                        java.lang.reflect.Array.set(loadImageArgLayouts, 2, javaInt);
                        java.lang.reflect.Array.set(loadImageArgLayouts, 3, javaInt);
                        java.lang.reflect.Array.set(loadImageArgLayouts, 4, javaInt);
                        java.lang.reflect.Array.set(loadImageArgLayouts, 5, javaInt);
                        Object loadImageDesc = functionDescriptorClass.getMethod("of", memoryLayoutClass, Class.forName("[Ljava.lang.foreign.MemoryLayout;"))
                            .invoke(null, address, loadImageArgLayouts);
                        java.lang.invoke.MethodHandle loadImageHandle = (java.lang.invoke.MethodHandle) linkerClass.getMethod("downcallHandle", memorySegmentClass, functionDescriptorClass)
                            .invoke(linker, loadImageFunc, loadImageDesc);

                        Object hIcon = loadImageHandle.invoke(nullAddress, pathSegment, 1, 0, 0, 0x00000010 | 0x00000040);
                        long hIconVal = (long) memorySegmentClass.getMethod("address").invoke(hIcon);
                        if (hIconVal != 0) {
                            Object sendMsgArgLayouts = java.lang.reflect.Array.newInstance(memoryLayoutClass, 4);
                            java.lang.reflect.Array.set(sendMsgArgLayouts, 0, address);
                            java.lang.reflect.Array.set(sendMsgArgLayouts, 1, javaInt);
                            java.lang.reflect.Array.set(sendMsgArgLayouts, 2, javaLong);
                            java.lang.reflect.Array.set(sendMsgArgLayouts, 3, address);
                            Object sendMsgDesc = functionDescriptorClass.getMethod("of", memoryLayoutClass, Class.forName("[Ljava.lang.foreign.MemoryLayout;"))
                                .invoke(null, javaLong, sendMsgArgLayouts);
                            java.lang.invoke.MethodHandle sendMsgHandle = (java.lang.invoke.MethodHandle) linkerClass.getMethod("downcallHandle", memorySegmentClass, functionDescriptorClass)
                                .invoke(linker, sendMessageFunc, sendMsgDesc);

                            sendMsgHandle.invoke(hwnd, 0x0080, 1L, hIcon);
                            sendMsgHandle.invoke(hwnd, 0x0080, 0L, hIcon);
                        }
                    }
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
