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

        Scene scene = new Scene(root, 1380, 860);
        String stylesheet = Objects.requireNonNull(
            getClass().getResource("/styles/material-you-base.css"),
            "Material You stylesheet bulunamadı"
        ).toExternalForm();
        scene.getStylesheets().add(stylesheet);
        ThemeManager.applyThemeQuiet(root, controller.getActiveTheme());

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
        scene.getAccelerators().put(
            new KeyCodeCombination(KeyCode.B, KeyCombination.CONTROL_DOWN),
            root::toggleSidebar
        );
        scene.getAccelerators().put(
            new KeyCodeCombination(KeyCode.B, KeyCombination.CONTROL_DOWN, KeyCombination.SHIFT_DOWN),
            root::toggleInnerVoice
        );
        scene.getAccelerators().put(
            new KeyCodeCombination(KeyCode.F9),
            root::toggleInnerVoice
        );

        stage.setTitle("aegisAI Studio — Kalıcı Persona Varlığı & Çoklu Beyin Çalışma İstasyonu");
        stage.setMinWidth(1080);
        stage.setMinHeight(680);
        stage.setScene(scene);
        stage.setOnCloseRequest(e -> controller.onApplicationStopping());
        stage.show();
        if (stage.isFocused()) {
            applyNativeWindowIcon(stage.getTitle());
        }
        javafx.application.Platform.runLater(() -> {
            controller.focusChatInput();
            if (stage.isFocused()) {
                applyNativeWindowIcon(stage.getTitle());
            }
        });
        new java.util.Timer(true).schedule(new java.util.TimerTask() {
            @Override
            public void run() {
                javafx.application.Platform.runLater(() -> {
                    if (stage.isShowing() && stage.isFocused()) {
                        applyNativeWindowIcon(stage.getTitle());
                    }
                });
            }
        }, 300);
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
                    java.lang.reflect.Method ofMethod = functionDescriptorClass.getMethod("of", memoryLayoutClass, Class.forName("[Ljava.lang.foreign.MemoryLayout;"));
                    Object descriptor = ofMethod.invoke(null, new Object[]{ javaInt, argLayouts });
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
            java.nio.file.Path cacheDir = java.nio.file.Path.of(System.getProperty("user.home"), ".aegisai", "cache");
            java.nio.file.Files.createDirectories(cacheDir);
            java.nio.file.Path iconPath = cacheDir.resolve("aegis-kraken.ico");
            if (!java.nio.file.Files.exists(iconPath) || java.nio.file.Files.size(iconPath) == 0) {
                try (InputStream stream = App.class.getResourceAsStream("/icons/aegis-kraken.ico")) {
                    if (stream != null) {
                        java.nio.file.Files.copy(stream, iconPath, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                    }
                }
            }
            if (!java.nio.file.Files.exists(iconPath)) {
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
            java.lang.reflect.Method ofMethod = functionDescriptorClass.getMethod("of", memoryLayoutClass, Class.forName("[Ljava.lang.foreign.MemoryLayout;"));

            java.util.Optional<?> getFgOpt = (java.util.Optional<?>) symbolLookupClass.getMethod("find", String.class).invoke(user32, "GetForegroundWindow");
            java.util.Optional<?> sendMsgOpt = (java.util.Optional<?>) symbolLookupClass.getMethod("find", String.class).invoke(user32, "SendMessageW");
            java.util.Optional<?> loadImgOpt = (java.util.Optional<?>) symbolLookupClass.getMethod("find", String.class).invoke(user32, "LoadImageW");
            java.util.Optional<?> setTxtOpt = (java.util.Optional<?>) symbolLookupClass.getMethod("find", String.class).invoke(user32, "SetWindowTextW");
            java.util.Optional<?> getLongOpt = (java.util.Optional<?>) symbolLookupClass.getMethod("find", String.class).invoke(user32, "GetWindowLongW");
            java.util.Optional<?> setLongOpt = (java.util.Optional<?>) symbolLookupClass.getMethod("find", String.class).invoke(user32, "SetWindowLongW");

            if (getFgOpt.isPresent() && sendMsgOpt.isPresent() && loadImgOpt.isPresent()) {
                Object nullAddress = memorySegmentClass.getField("NULL").get(null);
                Object emptyArgs = java.lang.reflect.Array.newInstance(memoryLayoutClass, 0);
                Object getFgDesc = ofMethod.invoke(null, new Object[]{ address, emptyArgs });
                java.lang.invoke.MethodHandle getFgHandle = (java.lang.invoke.MethodHandle) linkerClass.getMethod("downcallHandle", memorySegmentClass, functionDescriptorClass)
                    .invoke(linker, getFgOpt.get(), getFgDesc);

                Object hwnd = getFgHandle.invoke();
                long hwndVal = (long) memorySegmentClass.getMethod("address").invoke(hwnd);
                if (hwndVal != 0) {
                    if (setTxtOpt.isPresent()) {
                        Object txtArgs = java.lang.reflect.Array.newInstance(memoryLayoutClass, 2);
                        java.lang.reflect.Array.set(txtArgs, 0, address);
                        java.lang.reflect.Array.set(txtArgs, 1, address);
                        Object txtDesc = ofMethod.invoke(null, new Object[]{ javaInt, txtArgs });
                        java.lang.invoke.MethodHandle setTxtHandle = (java.lang.invoke.MethodHandle) linkerClass.getMethod("downcallHandle", memorySegmentClass, functionDescriptorClass)
                            .invoke(linker, setTxtOpt.get(), txtDesc);
                        Object titleSegment = arenaClass.getMethod("allocateFrom", String.class, java.nio.charset.Charset.class)
                            .invoke(arena, windowTitle + "\0", java.nio.charset.StandardCharsets.UTF_16LE);
                        setTxtHandle.invoke(hwnd, titleSegment);
                    }

                    Object pathSegment = arenaClass.getMethod("allocateFrom", String.class, java.nio.charset.Charset.class)
                        .invoke(arena, iconPath.toAbsolutePath().toString() + "\0", java.nio.charset.StandardCharsets.UTF_16LE);

                    Object loadImageArgLayouts = java.lang.reflect.Array.newInstance(memoryLayoutClass, 6);
                    java.lang.reflect.Array.set(loadImageArgLayouts, 0, address);
                    java.lang.reflect.Array.set(loadImageArgLayouts, 1, address);
                    java.lang.reflect.Array.set(loadImageArgLayouts, 2, javaInt);
                    java.lang.reflect.Array.set(loadImageArgLayouts, 3, javaInt);
                    java.lang.reflect.Array.set(loadImageArgLayouts, 4, javaInt);
                    java.lang.reflect.Array.set(loadImageArgLayouts, 5, javaInt);
                    Object loadImageDesc = ofMethod.invoke(null, new Object[]{ address, loadImageArgLayouts });
                    java.lang.invoke.MethodHandle loadImageHandle = (java.lang.invoke.MethodHandle) linkerClass.getMethod("downcallHandle", memorySegmentClass, functionDescriptorClass)
                        .invoke(linker, loadImgOpt.get(), loadImageDesc);

                    Object hIcon = loadImageHandle.invoke(nullAddress, pathSegment, 1, 0, 0, 0x00000010 | 0x00000040);
                    long hIconVal = (long) memorySegmentClass.getMethod("address").invoke(hIcon);
                    if (hIconVal != 0) {
                        Object sendMsgArgLayouts = java.lang.reflect.Array.newInstance(memoryLayoutClass, 4);
                        java.lang.reflect.Array.set(sendMsgArgLayouts, 0, address);
                        java.lang.reflect.Array.set(sendMsgArgLayouts, 1, javaInt);
                        java.lang.reflect.Array.set(sendMsgArgLayouts, 2, javaLong);
                        java.lang.reflect.Array.set(sendMsgArgLayouts, 3, address);
                        Object sendMsgDesc = ofMethod.invoke(null, new Object[]{ javaLong, sendMsgArgLayouts });
                        java.lang.invoke.MethodHandle sendMsgHandle = (java.lang.invoke.MethodHandle) linkerClass.getMethod("downcallHandle", memorySegmentClass, functionDescriptorClass)
                            .invoke(linker, sendMsgOpt.get(), sendMsgDesc);

                        sendMsgHandle.invoke(hwnd, 0x0080, 1L, hIcon);
                        sendMsgHandle.invoke(hwnd, 0x0080, 0L, hIcon);
                    }

                    if (getLongOpt.isPresent() && setLongOpt.isPresent()) {
                        Object getLongArgs = java.lang.reflect.Array.newInstance(memoryLayoutClass, 2);
                        java.lang.reflect.Array.set(getLongArgs, 0, address);
                        java.lang.reflect.Array.set(getLongArgs, 1, javaInt);
                        Object getLongDesc = ofMethod.invoke(null, new Object[]{ javaInt, getLongArgs });
                        java.lang.invoke.MethodHandle getLongHandle = (java.lang.invoke.MethodHandle) linkerClass.getMethod("downcallHandle", memorySegmentClass, functionDescriptorClass)
                            .invoke(linker, getLongOpt.get(), getLongDesc);

                        int exStyle = (int) getLongHandle.invoke(hwnd, -20);
                        if ((exStyle & 0x00040000) == 0) {
                            Object setLongArgs = java.lang.reflect.Array.newInstance(memoryLayoutClass, 3);
                            java.lang.reflect.Array.set(setLongArgs, 0, address);
                            java.lang.reflect.Array.set(setLongArgs, 1, javaInt);
                            java.lang.reflect.Array.set(setLongArgs, 2, javaInt);
                            Object setLongDesc = ofMethod.invoke(null, new Object[]{ javaInt, setLongArgs });
                            java.lang.invoke.MethodHandle setLongHandle = (java.lang.invoke.MethodHandle) linkerClass.getMethod("downcallHandle", memorySegmentClass, functionDescriptorClass)
                                .invoke(linker, setLongOpt.get(), setLongDesc);
                            setLongHandle.invoke(hwnd, -20, exStyle | 0x00040000);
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
