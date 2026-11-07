package com.aegissoft.aegisai.ui;

import javafx.geometry.Pos;
import javafx.scene.SnapshotParameters;
import javafx.scene.effect.DropShadow;
import javafx.scene.image.Image;
import javafx.scene.image.WritableImage;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Stop;
import javafx.scene.shape.Rectangle;
import javafx.scene.shape.SVGPath;

/**
 * Renders the signature aegisAI Studio Brand Emblem:
 * A rich Crimson Red Material You squircle shield with a pure crisp White (#FFFFFF)
 * mythological Kraken silhouette. Also generates the high-DPI Stage window icon.
 */
public final class KrakenLogoView extends StackPane {
    private static final String KRAKEN_MANTLE_AND_TENTACLES_PATH =
        "M256 68 C292 68, 332 104, 340 156 C346 194, 328 228, 314 252 C306 266, 286 282, 256 282 "
        + "C226 282, 206 266, 198 252 C184 228, 166 194, 172 156 C180 104, 220 68, 256 68 Z "
        + "M188 246 C140 230, 88 188, 92 132 C94 102, 122 86, 144 104 C160 118, 152 146, 132 146 "
        + "C122 146, 120 134, 128 128 C114 126, 114 152, 134 166 C156 182, 184 196, 204 222 Z "
        + "M324 246 C372 230, 424 188, 420 132 C418 102, 390 86, 368 104 C352 118, 360 146, 380 146 "
        + "C390 146, 392 134, 384 128 C398 126, 398 152, 378 166 C356 182, 328 196, 308 222 Z "
        + "M192 268 C132 266, 68 248, 60 302 C54 342, 92 374, 126 356 C148 344, 148 314, 126 306 "
        + "C114 302, 106 314, 114 322 C96 316, 98 292, 124 290 C152 288, 178 294, 206 286 Z "
        + "M320 268 C380 266, 444 248, 452 302 C458 342, 420 374, 386 356 C364 344, 364 314, 386 306 "
        + "C398 302, 406 314, 398 322 C416 316, 414 292, 388 290 C360 288, 334 294, 306 286 Z "
        + "M214 290 C176 322, 122 368, 132 416 C140 450, 182 462, 206 436 C222 418, 212 390, 192 390 "
        + "C180 390, 176 402, 184 408 C168 410, 164 386, 182 368 C200 350, 218 326, 232 298 Z "
        + "M298 290 C336 322, 390 368, 380 416 C372 450, 330 462, 306 436 C290 418, 300 390, 320 390 "
        + "C332 390, 336 402, 328 408 C344 410, 348 386, 330 368 C312 350, 294 326, 280 298 Z "
        + "M238 296 C228 346, 214 396, 234 438 C242 454, 252 450, 250 432 C248 402, 248 352, 252 298 Z "
        + "M274 296 C284 346, 298 396, 278 438 C270 454, 260 450, 262 432 C264 402, 264 352, 260 298 Z";

    private static final String KRAKEN_EYES_CUTOUT_PATH =
        "M256 88 L268 126 L256 142 L244 126 Z "
        + "M202 214 L242 226 L234 246 L198 234 Z "
        + "M310 214 L270 226 L278 246 L314 234 Z";

    public KrakenLogoView(double sizePx) {
        setAlignment(Pos.CENTER);
        setPrefSize(sizePx, sizePx);
        setMinSize(sizePx, sizePx);
        setMaxSize(sizePx, sizePx);

        Rectangle squircleBg = new Rectangle(sizePx, sizePx);
        double arc = sizePx * 0.46;
        squircleBg.setArcWidth(arc);
        squircleBg.setArcHeight(arc);
        squircleBg.setFill(new LinearGradient(
            0, 0, 1, 1, true, CycleMethod.NO_CYCLE,
            new Stop(0.0, Color.web("#EF4444")),
            new Stop(0.5, Color.web("#D32F2F")),
            new Stop(1.0, Color.web("#8E0E0E"))
        ));
        squircleBg.setStroke(Color.rgb(255, 255, 255, 0.32));
        squircleBg.setStrokeWidth(1.2);

        double scale = sizePx / 500.0;

        SVGPath krakenWhite = new SVGPath();
        krakenWhite.setContent(KRAKEN_MANTLE_AND_TENTACLES_PATH);
        krakenWhite.setFill(Color.WHITE);
        krakenWhite.setScaleX(scale);
        krakenWhite.setScaleY(scale);

        SVGPath krakenEyesCrimson = new SVGPath();
        krakenEyesCrimson.setContent(KRAKEN_EYES_CUTOUT_PATH);
        krakenEyesCrimson.setFill(Color.web("#B71C1C"));
        krakenEyesCrimson.setScaleX(scale);
        krakenEyesCrimson.setScaleY(scale);

        setEffect(new DropShadow(10, 0, 3, Color.rgb(183, 28, 28, 0.42)));
        getChildren().addAll(squircleBg, krakenWhite, krakenEyesCrimson);
        MotionEngine.attachTactilePhysics(this);
    }

    public static Image createStageIcon(int sizePx) {
        KrakenLogoView view = new KrakenLogoView(sizePx);
        SnapshotParameters params = new SnapshotParameters();
        params.setFill(Color.TRANSPARENT);
        WritableImage image = new WritableImage(sizePx, sizePx);
        return view.snapshot(params, image);
    }
}
