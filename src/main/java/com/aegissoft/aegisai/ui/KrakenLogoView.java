package com.aegissoft.aegisai.ui;

import javafx.geometry.Pos;
import javafx.scene.Group;
import javafx.scene.SnapshotParameters;
import javafx.scene.effect.DropShadow;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.image.WritableImage;
import javafx.scene.layout.Pane;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Stop;
import javafx.scene.shape.Rectangle;
import javafx.scene.shape.SVGPath;
import javafx.scene.transform.Scale;
import javafx.stage.Stage;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

public final class KrakenLogoView extends StackPane {
    private static final int[] ICON_SIZES = {16, 24, 32, 48, 64, 128, 256};

    private static final String KRAKEN_WHITE_SILHOUETTE =
            "M 226 84 L 210 56 L 236 68 L 256 38 L 276 68 L 302 56 L 286 84 Z " +
            "M 256 68 C 194 68 156 114 156 174 C 156 226 190 268 256 268 C 322 268 356 226 356 174 C 356 114 318 68 256 68 Z " +
            "M 185 205 C 122 188 94 146 110 112 C 122 86 156 96 154 122 C 152 140 132 142 128 130 C 122 152 146 175 192 182 Z " +
            "M 327 205 C 390 188 418 146 402 112 C 390 86 356 96 358 122 C 360 140 380 142 384 130 C 390 152 366 175 320 182 Z " +
            "M 176 238 C 110 232 68 205 64 156 C 60 116 96 92 124 112 C 142 125 136 152 116 152 C 126 136 112 122 98 132 C 88 142 98 186 184 212 Z " +
            "M 336 238 C 402 232 444 205 448 156 C 452 116 416 92 388 112 C 370 125 376 152 396 152 C 386 136 400 122 414 132 C 424 142 414 186 328 212 Z " +
            "M 192 252 C 118 252 58 272 52 324 C 46 368 88 398 124 378 C 148 364 142 332 118 332 C 130 348 114 366 96 354 C 82 344 86 296 198 278 Z " +
            "M 320 252 C 394 252 454 272 460 324 C 466 368 424 398 388 378 C 364 364 370 332 394 332 C 382 348 398 366 416 354 C 430 344 426 296 314 278 Z " +
            "M 214 260 C 176 316 124 368 134 416 C 142 452 186 464 208 438 C 222 420 208 392 186 398 C 200 408 194 428 176 426 C 162 424 166 376 234 272 Z " +
            "M 298 260 C 336 316 388 368 378 416 C 370 452 326 464 304 438 C 290 420 304 392 326 398 C 312 408 318 428 336 426 C 350 424 346 376 278 272 Z " +
            "M 238 266 C 228 336 220 404 232 444 C 236 458 252 458 252 442 C 252 402 248 336 252 268 Z " +
            "M 274 266 C 284 336 292 404 280 444 C 276 458 260 458 260 442 C 260 402 264 336 260 268 Z";

    private static final String KRAKEN_CRIMSON_EYES_AND_CREST =
            "M 256 96 L 270 132 L 256 154 L 242 132 Z " +
            "M 196 202 L 242 216 L 236 236 L 190 222 Z " +
            "M 316 202 L 270 216 L 276 236 L 322 222 Z";

    public KrakenLogoView(double size) {
        setMinSize(size, size);
        setPrefSize(size, size);
        setMaxSize(size, size);
        setAlignment(Pos.CENTER);

        InputStream iconStream = KrakenLogoView.class.getResourceAsStream("/icons/aegis-kraken-256.png");
        if (iconStream != null) {
            Image image = new Image(iconStream, size * 2, size * 2, true, true);
            ImageView imageView = new ImageView(image);
            imageView.setFitWidth(size);
            imageView.setFitHeight(size);
            imageView.setPreserveRatio(true);
            imageView.setSmooth(true);
            getChildren().add(imageView);
        } else {
            getChildren().add(createVectorNode(size));
        }
    }

    public static Pane createVectorNode(double size) {
        Pane canvas = new Pane();
        canvas.setPrefSize(512, 512);
        canvas.setMinSize(512, 512);
        canvas.setMaxSize(512, 512);

        Rectangle background = new Rectangle(16, 16, 480, 480);
        background.setArcWidth(224);
        background.setArcHeight(224);
        background.setFill(new LinearGradient(
                0, 0, 1, 1, true, CycleMethod.NO_CYCLE,
                new Stop(0.0, Color.web("#EF3B2D")),
                new Stop(0.55, Color.web("#C91C1C")),
                new Stop(1.0, Color.web("#7F0909"))
        ));
        background.setStroke(Color.web("#FF857A", 0.35));
        background.setStrokeWidth(6.0);

        SVGPath krakenWhite = new SVGPath();
        krakenWhite.setContent(KRAKEN_WHITE_SILHOUETTE);
        krakenWhite.setFill(Color.web("#FFFFFF"));
        krakenWhite.setEffect(new DropShadow(14, 0, 6, Color.rgb(74, 0, 0, 0.42)));

        SVGPath krakenEyesCrimson = new SVGPath();
        krakenEyesCrimson.setContent(KRAKEN_CRIMSON_EYES_AND_CREST);
        krakenEyesCrimson.setFill(Color.web("#B91515"));

        canvas.getChildren().addAll(background, krakenWhite, krakenEyesCrimson);

        double scale = size / 512.0;
        canvas.getTransforms().add(new Scale(scale, scale, 0, 0));

        Pane wrapper = new Pane(new Group(canvas));
        wrapper.setPrefSize(size, size);
        wrapper.setMinSize(size, size);
        wrapper.setMaxSize(size, size);
        return wrapper;
    }

    public static List<Image> loadStageIcons() {
        List<Image> icons = new ArrayList<>();
        for (int size : ICON_SIZES) {
            String resourcePath = "/icons/aegis-kraken-" + size + ".png";
            InputStream stream = KrakenLogoView.class.getResourceAsStream(resourcePath);
            if (stream != null) {
                icons.add(new Image(stream));
            }
        }
        if (icons.isEmpty()) {
            icons.add(createStageIcon(64));
            icons.add(createStageIcon(128));
            icons.add(createStageIcon(256));
        }
        return icons;
    }

    public static void applyStageIcons(Stage stage) {
        if (stage == null) {
            return;
        }
        stage.getIcons().setAll(loadStageIcons());
    }

    public static Image createStageIcon(int size) {
        String resourcePath = "/icons/aegis-kraken-" + size + ".png";
        InputStream stream = KrakenLogoView.class.getResourceAsStream(resourcePath);
        if (stream != null) {
            return new Image(stream);
        }
        Pane vectorNode = createVectorNode(size);
        SnapshotParameters params = new SnapshotParameters();
        params.setFill(Color.TRANSPARENT);
        WritableImage image = new WritableImage(size, size);
        return vectorNode.snapshot(params, image);
    }
}
