package com.aegissoft.aegisai.ui;

import javafx.collections.ObservableList;
import javafx.geometry.Rectangle2D;
import javafx.scene.Cursor;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.Region;
import javafx.stage.Screen;
import javafx.stage.Stage;

public final class WindowChromeHelper {
    private static final double RESIZE_MARGIN = 6.0;

    private final Stage stage;
    private final double minWidth;
    private final double minHeight;

    private boolean customMaximized = false;
    private double restoreX = 120;
    private double restoreY = 80;
    private double restoreWidth = 1480;
    private double restoreHeight = 920;

    private double dragOffsetX;
    private double dragOffsetY;

    private Cursor activeResizeCursor = Cursor.DEFAULT;
    private double resizeStartScreenX;
    private double resizeStartScreenY;
    private double resizeStartStageX;
    private double resizeStartStageY;
    private double resizeStartStageW;
    private double resizeStartStageH;
    private Button maximizeButton;

    public WindowChromeHelper(Stage stage, double minWidth, double minHeight) {
        this.stage = stage;
        this.minWidth = minWidth;
        this.minHeight = minHeight;
    }

    public WindowChromeHelper(Stage stage, Region rootRegion, Region headerRegion, Button maximizeBtn) {
        this(stage, 1160.0, 720.0);
        this.maximizeButton = maximizeBtn;
        attachHeaderDrag(headerRegion, maximizeBtn);
        attachEdgeResize(rootRegion);
    }

    public void toggleMaximize() {
        toggleMaximize(this.maximizeButton);
    }

    public void attachHeaderDrag(Region headerRegion, Button maximizeBtn) {
        headerRegion.addEventFilter(MouseEvent.MOUSE_PRESSED, event -> {
            if (event.getButton() != MouseButton.PRIMARY) {
                return;
            }
            if (isInteractiveControl(event.getTarget(), headerRegion)) {
                return;
            }
            dragOffsetX = event.getScreenX() - stage.getX();
            dragOffsetY = event.getScreenY() - stage.getY();
        });

        headerRegion.addEventFilter(MouseEvent.MOUSE_DRAGGED, event -> {
            if (event.getButton() != MouseButton.PRIMARY) {
                return;
            }
            if (isInteractiveControl(event.getTarget(), headerRegion)) {
                return;
            }
            if (activeResizeCursor != Cursor.DEFAULT) {
                return;
            }
            if (customMaximized) {
                double ratioX = event.getSceneX() / Math.max(1.0, stage.getWidth());
                toggleMaximize(maximizeBtn);
                dragOffsetX = restoreWidth * ratioX;
                dragOffsetY = event.getSceneY();
            }
            stage.setX(event.getScreenX() - dragOffsetX);
            stage.setY(Math.max(0.0, event.getScreenY() - dragOffsetY));
        });

        headerRegion.addEventFilter(MouseEvent.MOUSE_CLICKED, event -> {
            if (event.getButton() == MouseButton.PRIMARY && event.getClickCount() == 2) {
                if (!isInteractiveControl(event.getTarget(), headerRegion)) {
                    toggleMaximize(maximizeBtn);
                    event.consume();
                }
            }
        });
    }

    public void toggleMaximize(Button maximizeBtn) {
        if (!customMaximized) {
            restoreX = stage.getX();
            restoreY = stage.getY();
            restoreWidth = stage.getWidth();
            restoreHeight = stage.getHeight();

            Rectangle2D bounds = resolveTargetScreenBounds();
            stage.setX(bounds.getMinX());
            stage.setY(bounds.getMinY());
            stage.setWidth(bounds.getWidth());
            stage.setHeight(bounds.getHeight());
            customMaximized = true;
            if (maximizeBtn != null) {
                if (maximizeBtn.getGraphic() instanceof javafx.scene.shape.SVGPath path) {
                    path.setContent("M 2.5 2.5 H 9.5 V 9.5 H 2.5 Z M 0.5 7.5 V 0.5 H 7.5");
                } else {
                    maximizeBtn.setText("❐");
                }
            }
        } else {
            stage.setX(restoreX);
            stage.setY(restoreY);
            stage.setWidth(Math.max(minWidth, restoreWidth));
            stage.setHeight(Math.max(minHeight, restoreHeight));
            customMaximized = false;
            if (maximizeBtn != null) {
                if (maximizeBtn.getGraphic() instanceof javafx.scene.shape.SVGPath path) {
                    path.setContent("M 0.5 0.5 H 9.5 V 9.5 H 0.5 Z");
                } else {
                    maximizeBtn.setText("□");
                }
            }
        }
    }

    public boolean isCustomMaximized() {
        return customMaximized;
    }

    public void attachEdgeResize(Region rootRegion) {
        rootRegion.addEventFilter(MouseEvent.MOUSE_MOVED, event -> {
            if (customMaximized) {
                if (rootRegion.getCursor() != Cursor.DEFAULT) {
                    rootRegion.setCursor(Cursor.DEFAULT);
                }
                activeResizeCursor = Cursor.DEFAULT;
                return;
            }
            double x = event.getSceneX();
            double y = event.getSceneY();
            double w = stage.getWidth();
            double h = stage.getHeight();

            boolean left = x < RESIZE_MARGIN;
            boolean right = x > w - RESIZE_MARGIN;
            boolean top = y < RESIZE_MARGIN;
            boolean bottom = y > h - RESIZE_MARGIN;

            Cursor next = Cursor.DEFAULT;
            if (left && top) {
                next = Cursor.NW_RESIZE;
            } else if (right && top) {
                next = Cursor.NE_RESIZE;
            } else if (left && bottom) {
                next = Cursor.SW_RESIZE;
            } else if (right && bottom) {
                next = Cursor.SE_RESIZE;
            } else if (left) {
                next = Cursor.W_RESIZE;
            } else if (right) {
                next = Cursor.E_RESIZE;
            } else if (top) {
                next = Cursor.N_RESIZE;
            } else if (bottom) {
                next = Cursor.S_RESIZE;
            }
            activeResizeCursor = next;
            rootRegion.setCursor(next);
        });

        rootRegion.addEventFilter(MouseEvent.MOUSE_PRESSED, event -> {
            if (customMaximized || activeResizeCursor == Cursor.DEFAULT) {
                return;
            }
            resizeStartScreenX = event.getScreenX();
            resizeStartScreenY = event.getScreenY();
            resizeStartStageX = stage.getX();
            resizeStartStageY = stage.getY();
            resizeStartStageW = stage.getWidth();
            resizeStartStageH = stage.getHeight();
            event.consume();
        });

        rootRegion.addEventFilter(MouseEvent.MOUSE_DRAGGED, event -> {
            if (customMaximized || activeResizeCursor == Cursor.DEFAULT) {
                return;
            }
            double dx = event.getScreenX() - resizeStartScreenX;
            double dy = event.getScreenY() - resizeStartScreenY;

            if (activeResizeCursor == Cursor.E_RESIZE
                    || activeResizeCursor == Cursor.NE_RESIZE
                    || activeResizeCursor == Cursor.SE_RESIZE) {
                double newW = Math.max(minWidth, resizeStartStageW + dx);
                stage.setWidth(newW);
            }
            if (activeResizeCursor == Cursor.S_RESIZE
                    || activeResizeCursor == Cursor.SE_RESIZE
                    || activeResizeCursor == Cursor.SW_RESIZE) {
                double newH = Math.max(minHeight, resizeStartStageH + dy);
                stage.setHeight(newH);
            }
            if (activeResizeCursor == Cursor.W_RESIZE
                    || activeResizeCursor == Cursor.NW_RESIZE
                    || activeResizeCursor == Cursor.SW_RESIZE) {
                double newW = resizeStartStageW - dx;
                if (newW >= minWidth) {
                    stage.setX(resizeStartStageX + dx);
                    stage.setWidth(newW);
                }
            }
            if (activeResizeCursor == Cursor.N_RESIZE
                    || activeResizeCursor == Cursor.NW_RESIZE
                    || activeResizeCursor == Cursor.NE_RESIZE) {
                double newH = resizeStartStageH - dy;
                if (newH >= minHeight) {
                    stage.setY(resizeStartStageY + dy);
                    stage.setHeight(newH);
                }
            }
            event.consume();
        });
    }

    private Rectangle2D resolveTargetScreenBounds() {
        ObservableList<Screen> screens = Screen.getScreensForRectangle(
                stage.getX(), stage.getY(),
                Math.max(100, stage.getWidth()), Math.max(100, stage.getHeight())
        );
        if (!screens.isEmpty()) {
            return screens.get(0).getVisualBounds();
        }
        return Screen.getPrimary().getVisualBounds();
    }

    private boolean isInteractiveControl(Object target, Region stopAt) {
        if (!(target instanceof Node node)) {
            return false;
        }
        Node cursor = node;
        while (cursor != null && cursor != stopAt) {
            if (cursor instanceof Button || cursor.getStyleClass().contains("combo-box-base")
                    || cursor.getStyleClass().contains("text-field")) {
                return true;
            }
            cursor = cursor.getParent();
        }
        return false;
    }
}
