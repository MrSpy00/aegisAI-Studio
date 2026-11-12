package com.aegissoft.aegisai.ui;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.text.Text;
import javafx.scene.text.TextFlow;

import javafx.animation.PauseTransition;
import javafx.util.Duration;
import javafx.scene.shape.Rectangle;
import javafx.scene.shape.SVGPath;
import java.awt.Desktop;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class MarkdownRenderer {
    private static final Pattern INLINE_TOKEN_PATTERN = Pattern.compile(
            "`([^`]+)`|\\*\\*([^*]+)\\*\\*|~~([^~]+)~~|(?<!\\*)\\*([^*\\n]+)\\*(?!\\*)|\\[([^\\]]+)\\]\\((https?://[^)\\s]+)\\)|(https?://[a-zA-Z0-9.-]+(?:/[^\\s)<>\"']*)?)"
    );
    private static final Pattern ORDERED_LIST_PATTERN = Pattern.compile("^(\\d+)\\.\\s+(.*)$");
    private static final Pattern TASK_LIST_PATTERN = Pattern.compile("^[-*]\\s+\\[([ xX])\\]\\s+(.*)$");
    private static final Pattern CALLOUT_PATTERN = Pattern.compile("^\\[!(NOTE|TIP|IMPORTANT|WARNING|CAUTION)\\]\\s*(.*)$", Pattern.CASE_INSENSITIVE);
    private static final Pattern SYNTAX_TOKEN_PATTERN = Pattern.compile(
        "(//.*|#.*)|(\"[^\"\\\\]*(?:\\\\.[^\"\\\\]*)*\"|'[^'\\\\]*(?:\\\\.[^'\\\\]*)*')|\\b(\\d+(?:\\.\\d+)?)\\b|\\b([a-zA-Z_][a-zA-Z0-9_]*)\\b"
    );
    private static final java.util.Set<String> SYNTAX_KEYWORDS = java.util.Set.of(
        "public", "private", "protected", "static", "final", "class", "interface", "enum", "record",
        "extends", "implements", "new", "return", "if", "else", "switch", "case", "default",
        "for", "while", "do", "break", "continue", "try", "catch", "finally", "throw", "throws",
        "import", "package", "void", "int", "long", "double", "float", "boolean", "byte", "char", "short",
        "def", "lambda", "with", "as", "yield", "async", "await", "function", "const", "let", "var",
        "select", "from", "where", "join", "left", "right", "inner", "insert", "update", "delete",
        "SELECT", "FROM", "WHERE", "JOIN", "LEFT", "RIGHT", "INNER", "INSERT", "UPDATE", "DELETE",
        "echo", "export", "grep", "cat", "chmod", "curl", "source", "true", "false", "null", "this", "super"
    );

    private MarkdownRenderer() {
    }

    public static VBox render(String rawMarkdown) {
        VBox container = new VBox(8);
        container.setFillWidth(true);

        if (rawMarkdown == null || rawMarkdown.isBlank()) {
            Label generating = new Label("Yanıt üretiliyor...");
            generating.getStyleClass().add("muted-label");
            container.getChildren().add(generating);
            return container;
        }

        String[] lines = rawMarkdown.replace("\r\n", "\n").split("\n", -1);
        boolean inCodeBlock = false;
        String codeLang = "";
        StringBuilder codeBuffer = new StringBuilder();
        StringBuilder paragraphBuffer = new StringBuilder();
        StringBuilder quoteBuffer = new StringBuilder();
        String activeCalloutType = null;
        List<String[]> tableRows = new ArrayList<>();

        for (String line : lines) {
            String trimmed = line.trim();

            if (!trimmed.startsWith(">") && (!quoteBuffer.isEmpty() || activeCalloutType != null)) {
                flushQuoteOrCallout(container, activeCalloutType, quoteBuffer);
                activeCalloutType = null;
            }

            if (trimmed.startsWith("```")) {
                flushParagraph(container, paragraphBuffer);
                flushTable(container, tableRows);
                if (!inCodeBlock) {
                    inCodeBlock = true;
                    codeLang = trimmed.substring(3).trim();
                    codeBuffer.setLength(0);
                } else {
                    container.getChildren().add(buildCodeBlock(codeLang, codeBuffer.toString()));
                    inCodeBlock = false;
                    codeLang = "";
                    codeBuffer.setLength(0);
                }
                continue;
            }

            if (inCodeBlock) {
                if (!codeBuffer.isEmpty()) {
                    codeBuffer.append('\n');
                }
                codeBuffer.append(line);
                continue;
            }

            if (trimmed.startsWith("|") && (trimmed.endsWith("|") || trimmed.contains("|")) && trimmed.length() > 2) {
                flushParagraph(container, paragraphBuffer);
                if (!trimmed.replaceAll("[|\\-:\\s]", "").isEmpty()) {
                    String inner = trimmed;
                    if (inner.startsWith("|")) {
                        inner = inner.substring(1);
                    }
                    if (inner.endsWith("|")) {
                        inner = inner.substring(0, inner.length() - 1);
                    }
                    String[] cols = inner.split("\\|");
                    for (int i = 0; i < cols.length; i++) {
                        cols[i] = cols[i].trim();
                    }
                    tableRows.add(cols);
                }
                continue;
            } else {
                flushTable(container, tableRows);
            }

            if (trimmed.isEmpty()) {
                flushParagraph(container, paragraphBuffer);
                continue;
            }

            if (trimmed.equals("---") || trimmed.equals("***") || trimmed.equals("___")) {
                flushParagraph(container, paragraphBuffer);
                Region divider = new Region();
                divider.getStyleClass().add("md-divider");
                divider.setPrefHeight(1);
                divider.setMaxWidth(Double.MAX_VALUE);
                VBox.setMargin(divider, new Insets(4, 0, 4, 0));
                container.getChildren().add(divider);
                continue;
            }

            if (trimmed.startsWith("#### ")) {
                flushParagraph(container, paragraphBuffer);
                container.getChildren().add(buildHeading(trimmed.substring(5).trim(), "md-h4"));
                continue;
            }
            if (trimmed.startsWith("### ")) {
                flushParagraph(container, paragraphBuffer);
                container.getChildren().add(buildHeading(trimmed.substring(4).trim(), "md-h3"));
                continue;
            }
            if (trimmed.startsWith("## ")) {
                flushParagraph(container, paragraphBuffer);
                container.getChildren().add(buildHeading(trimmed.substring(3).trim(), "md-h2"));
                continue;
            }
            if (trimmed.startsWith("# ")) {
                flushParagraph(container, paragraphBuffer);
                container.getChildren().add(buildHeading(trimmed.substring(2).trim(), "md-h1"));
                continue;
            }

            if (trimmed.startsWith(">")) {
                flushParagraph(container, paragraphBuffer);
                flushTable(container, tableRows);
                String quoteBody = trimmed.length() > 1 && trimmed.charAt(1) == ' ' ? trimmed.substring(2).trim() : trimmed.substring(1).trim();
                Matcher calloutMatcher = CALLOUT_PATTERN.matcher(quoteBody);
                if (calloutMatcher.matches()) {
                    if (!quoteBuffer.isEmpty() || activeCalloutType != null) {
                        flushQuoteOrCallout(container, activeCalloutType, quoteBuffer);
                    }
                    activeCalloutType = calloutMatcher.group(1).toUpperCase(java.util.Locale.ROOT);
                    String text = calloutMatcher.group(2).trim();
                    if (!text.isEmpty()) {
                        quoteBuffer.append(text);
                    }
                } else {
                    if (!quoteBuffer.isEmpty()) {
                        quoteBuffer.append('\n');
                    }
                    quoteBuffer.append(quoteBody);
                }
                continue;
            }

            Matcher taskMatcher = TASK_LIST_PATTERN.matcher(trimmed);
            if (taskMatcher.matches()) {
                flushParagraph(container, paragraphBuffer);
                boolean checked = !taskMatcher.group(1).trim().isEmpty();
                container.getChildren().add(buildTaskItem(checked, taskMatcher.group(2).trim()));
                continue;
            }

            if (trimmed.startsWith("- ") || trimmed.startsWith("* ") || trimmed.startsWith("+ ")) {
                flushParagraph(container, paragraphBuffer);
                container.getChildren().add(buildBulletItem("•", trimmed.substring(2).trim()));
                continue;
            }

            Matcher orderedMatcher = ORDERED_LIST_PATTERN.matcher(trimmed);
            if (orderedMatcher.matches()) {
                flushParagraph(container, paragraphBuffer);
                container.getChildren().add(buildBulletItem(orderedMatcher.group(1) + ".", orderedMatcher.group(2).trim()));
                continue;
            }

            if (!paragraphBuffer.isEmpty()) {
                paragraphBuffer.append('\n');
            }
            paragraphBuffer.append(line);
        }

        flushParagraph(container, paragraphBuffer);
        flushQuoteOrCallout(container, activeCalloutType, quoteBuffer);
        flushTable(container, tableRows);
        if (inCodeBlock && !codeBuffer.isEmpty()) {
            container.getChildren().add(buildCodeBlock(codeLang, codeBuffer.toString()));
        }

        return container;
    }

    private static void flushParagraph(VBox container, StringBuilder paragraphBuffer) {
        if (paragraphBuffer.isEmpty()) {
            return;
        }
        String text = paragraphBuffer.toString().trim();
        paragraphBuffer.setLength(0);
        if (!text.isEmpty()) {
            TextFlow flow = buildInlineFlow(text, "md-text");
            container.getChildren().add(flow);
        }
    }

    private static void flushTable(VBox container, List<String[]> tableRows) {
        if (tableRows.isEmpty()) {
            return;
        }
        int maxCols = 0;
        for (String[] row : tableRows) {
            if (row.length > maxCols) {
                maxCols = row.length;
            }
        }
        if (maxCols == 0) {
            tableRows.clear();
            return;
        }

        int[] colMaxChars = new int[maxCols];
        for (String[] row : tableRows) {
            for (int c = 0; c < Math.min(row.length, maxCols); c++) {
                colMaxChars[c] = Math.max(colMaxChars[c], row[c].length());
            }
        }

        GridPane grid = new GridPane();
        grid.getStyleClass().add("md-table");
        grid.setHgap(8);
        grid.setVgap(4);
        grid.setPadding(new Insets(8, 10, 8, 10));

        double[] colPrefWidths = new double[maxCols];
        if (maxCols == 2) {
            double c0Width = Math.max(130.0, Math.min(230.0, colMaxChars[0] * 7.8 + 24.0));
            colPrefWidths[0] = c0Width;
            colPrefWidths[1] = 360.0;
            ColumnConstraints cc0 = new ColumnConstraints();
            cc0.setMinWidth(c0Width);
            cc0.setPrefWidth(c0Width);
            cc0.setHgrow(Priority.NEVER);
            grid.getColumnConstraints().add(cc0);

            ColumnConstraints cc1 = new ColumnConstraints();
            cc1.setMinWidth(240.0);
            cc1.setPrefWidth(380.0);
            cc1.setHgrow(Priority.ALWAYS);
            grid.getColumnConstraints().add(cc1);
        } else {
            for (int c = 0; c < maxCols; c++) {
                ColumnConstraints cc = new ColumnConstraints();
                double colW = Math.max(120.0, Math.min(300.0, colMaxChars[c] * 7.4 + 28.0));
                colPrefWidths[c] = colW;
                cc.setMinWidth(Math.min(colW, 180.0));
                cc.setPrefWidth(colW);
                if (c == maxCols - 1) {
                    cc.setHgrow(Priority.ALWAYS);
                } else {
                    cc.setHgrow(Priority.SOMETIMES);
                }
                grid.getColumnConstraints().add(cc);
            }
        }

        for (int r = 0; r < tableRows.size(); r++) {
            String[] cols = tableRows.get(r);
            for (int c = 0; c < cols.length; c++) {
                double maxControlWidth = Math.max(90.0, colPrefWidths[c] - 20.0);
                TextFlow cellFlow = buildInlineFlow(cols[c], r == 0 ? "md-bold" : "md-text", maxControlWidth);
                cellFlow.setMinWidth(0);
                cellFlow.setPrefWidth(maxControlWidth);
                VBox cellBox = new VBox(cellFlow);
                cellBox.setMinWidth(0);
                cellBox.setAlignment(Pos.CENTER_LEFT);
                cellBox.setPadding(new Insets(5, 8, 5, 8));
                Rectangle cellClip = new Rectangle();
                cellClip.widthProperty().bind(cellBox.widthProperty());
                cellClip.heightProperty().bind(cellBox.heightProperty());
                cellBox.setClip(cellClip);
                if (r == 0) {
                    cellBox.getStyleClass().add("md-table-header");
                } else {
                    cellBox.getStyleClass().add("md-table-cell");
                }
                grid.add(cellBox, c, r);
            }
        }

        ScrollPane tableScroll = new ScrollPane(grid);
        tableScroll.getStyleClass().add("md-table-scroll");
        tableScroll.setFitToWidth(true);
        tableScroll.setPannable(true);
        tableScroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        tableScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        tableScroll.setStyle("-fx-background-color: transparent; -fx-background: transparent; -fx-border-color: transparent; -fx-padding: 0;");
        VBox.setMargin(tableScroll, new Insets(4, 0, 4, 0));
        container.getChildren().add(tableScroll);
        tableRows.clear();
    }

    private static Node buildHeading(String headingText, String styleClass) {
        TextFlow flow = buildInlineFlow(headingText, styleClass);
        VBox.setMargin(flow, new Insets(4, 0, 2, 0));
        return flow;
    }

    private static Node buildBlockquote(String quoteText) {
        HBox box = new HBox(10);
        box.getStyleClass().add("md-blockquote");
        box.setAlignment(Pos.TOP_LEFT);
        TextFlow flow = buildInlineFlow(quoteText, "md-quote-text");
        HBox.setHgrow(flow, Priority.ALWAYS);
        box.getChildren().add(flow);
        return box;
    }

    private static Node buildBulletItem(String marker, String itemText) {
        HBox row = new HBox(8);
        row.setAlignment(Pos.TOP_LEFT);
        row.setPadding(new Insets(1, 0, 1, 6));

        Label bulletLabel = new Label(marker);
        bulletLabel.getStyleClass().add("md-bullet-marker");
        bulletLabel.setMinWidth(Region.USE_PREF_SIZE);

        TextFlow contentFlow = buildInlineFlow(itemText, "md-text");
        HBox.setHgrow(contentFlow, Priority.ALWAYS);

        row.getChildren().addAll(bulletLabel, contentFlow);
        return row;
    }

    public static TextFlow buildInlineFlow(String input, String defaultTextClass) {
        return buildInlineFlow(input, defaultTextClass, 0.0);
    }

    public static TextFlow buildInlineFlow(String input, String defaultTextClass, double maxInlineControlWidth) {
        TextFlow flow = new TextFlow();
        flow.setLineSpacing(3.0);

        Matcher matcher = INLINE_TOKEN_PATTERN.matcher(input);
        int lastEnd = 0;
        double boundControlWidth = maxInlineControlWidth > 0.0 ? maxInlineControlWidth : 540.0;

        while (matcher.find()) {
            if (matcher.start() > lastEnd) {
                String plain = input.substring(lastEnd, matcher.start());
                Text plainNode = new Text(plain);
                plainNode.getStyleClass().add(defaultTextClass);
                flow.getChildren().add(plainNode);
            }

            String inlineCode = matcher.group(1);
            String boldText = matcher.group(2);
            String strikeText = matcher.group(3);
            String italicText = matcher.group(4);
            String linkText = matcher.group(5);
            String linkUrl = matcher.group(6);
            String rawUrl = matcher.group(7);

            if (inlineCode != null) {
                Label codePill = new Label(inlineCode);
                codePill.getStyleClass().add("md-inline-code");
                codePill.setWrapText(true);
                codePill.setMinWidth(0);
                codePill.setMaxWidth(boundControlWidth);
                flow.getChildren().add(codePill);
            } else if (boldText != null) {
                Text boldNode = new Text(boldText);
                boldNode.getStyleClass().addAll(defaultTextClass, "md-bold");
                flow.getChildren().add(boldNode);
            } else if (strikeText != null) {
                Text strikeNode = new Text(strikeText);
                strikeNode.getStyleClass().addAll(defaultTextClass, "md-strikethrough");
                flow.getChildren().add(strikeNode);
            } else if (italicText != null) {
                Text italicNode = new Text(italicText);
                italicNode.getStyleClass().addAll(defaultTextClass, "md-italic");
                flow.getChildren().add(italicNode);
            } else if (linkText != null && linkUrl != null) {
                Hyperlink link = new Hyperlink(linkText);
                link.getStyleClass().add("md-link");
                link.setWrapText(true);
                link.setMinWidth(0);
                link.setMaxWidth(boundControlWidth);
                link.setOnAction(e -> openExternalUrl(linkUrl));
                flow.getChildren().add(link);
            } else if (rawUrl != null) {
                Hyperlink link = new Hyperlink(rawUrl);
                link.getStyleClass().add("md-link");
                link.setWrapText(true);
                link.setMinWidth(0);
                link.setMaxWidth(boundControlWidth);
                link.setOnAction(e -> openExternalUrl(rawUrl));
                flow.getChildren().add(link);
            }

            lastEnd = matcher.end();
        }

        if (lastEnd < input.length()) {
            Text remainder = new Text(input.substring(lastEnd));
            remainder.getStyleClass().add(defaultTextClass);
            flow.getChildren().add(remainder);
        }

        return flow;
    }

    private static void flushQuoteOrCallout(VBox container, String calloutType, StringBuilder quoteBuffer) {
        if (calloutType == null && quoteBuffer.isEmpty()) {
            return;
        }
        String text = quoteBuffer.toString().trim();
        quoteBuffer.setLength(0);
        if (calloutType != null) {
            container.getChildren().add(buildCallout(calloutType, text));
        } else if (!text.isEmpty()) {
            container.getChildren().add(buildBlockquote(text));
        }
    }

    private static Node buildCallout(String type, String text) {
        VBox callout = new VBox(6);
        callout.getStyleClass().addAll("md-callout", "md-callout-" + type.toLowerCase(java.util.Locale.ROOT));
        VBox.setMargin(callout, new Insets(4, 0, 4, 0));

        String iconPath = switch (type) {
            case "TIP" -> AegisIcons.LIGHTBULB;
            case "WARNING", "CAUTION" -> AegisIcons.WARNING;
            case "IMPORTANT" -> AegisIcons.PIN;
            default -> AegisIcons.INFO;
        };
        String iconStyle = switch (type) {
            case "TIP" -> "m3-icon-success";
            case "WARNING" -> "m3-icon-warning";
            case "CAUTION" -> "m3-icon-danger";
            case "IMPORTANT" -> "m3-icon-primary";
            default -> "m3-icon-info";
        };

        HBox header = new HBox(6);
        header.setAlignment(Pos.CENTER_LEFT);
        SVGPath icon = AegisIcons.styledIcon(iconPath, 0.65, iconStyle);
        Label titleLabel = new Label(type);
        titleLabel.getStyleClass().add("md-callout-header");
        header.getChildren().addAll(icon, titleLabel);

        callout.getChildren().add(header);
        if (!text.isBlank()) {
            TextFlow bodyFlow = buildInlineFlow(text, "md-text");
            HBox.setHgrow(bodyFlow, Priority.ALWAYS);
            callout.getChildren().add(bodyFlow);
        }
        return callout;
    }

    private static Node buildTaskItem(boolean checked, String text) {
        HBox row = new HBox(9);
        row.setAlignment(Pos.CENTER_LEFT);
        row.getStyleClass().add("md-task-item");
        row.setPadding(new Insets(2, 0, 2, 4));

        Label checkBox = new Label();
        checkBox.setContentDisplay(javafx.scene.control.ContentDisplay.GRAPHIC_ONLY);
        checkBox.getStyleClass().add(checked ? "md-task-box-checked" : "md-task-box-unchecked");
        if (checked) {
            checkBox.setGraphic(AegisIcons.styledIcon(AegisIcons.CHECK, 0.52, "m3-icon-success"));
        }

        TextFlow contentFlow = buildInlineFlow(text, checked ? "md-task-text-checked" : "md-text");
        HBox.setHgrow(contentFlow, Priority.ALWAYS);

        row.getChildren().addAll(checkBox, contentFlow);
        return row;
    }

    private static VBox buildCodeBlock(String language, String code) {
        VBox box = new VBox(6);
        box.getStyleClass().add("code-block-container");

        HBox header = new HBox(8);
        header.setAlignment(Pos.CENTER_LEFT);

        String langTitle = (language == null || language.isBlank()) ? "KOD" : language.toUpperCase(java.util.Locale.ROOT);
        Label langLabel = new Label(langTitle);
        langLabel.getStyleClass().add("badge-pill");
        langLabel.setMinWidth(Region.USE_PREF_SIZE);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button copyBtn = new Button("Kopyala");
        copyBtn.setGraphic(AegisIcons.styledIcon(AegisIcons.COPY, 0.65));
        copyBtn.getStyleClass().add("tonal-button");
        copyBtn.setMinWidth(Region.USE_PREF_SIZE);
        copyBtn.setStyle("-fx-padding: 3 10 3 10; -fx-font-size: 11px;");
        copyBtn.setOnAction(e -> {
            ClipboardContent content = new ClipboardContent();
            content.putString(code);
            Clipboard.getSystemClipboard().setContent(content);
            copyBtn.setText("Kopyalandı");
            copyBtn.setGraphic(AegisIcons.styledIcon(AegisIcons.CHECK, 0.70, "m3-icon-success"));
            PauseTransition pause = new PauseTransition(Duration.seconds(2));
            pause.setOnFinished(ev -> {
                copyBtn.setText("Kopyala");
                copyBtn.setGraphic(AegisIcons.styledIcon(AegisIcons.COPY, 0.65));
            });
            pause.play();
        });

        header.getChildren().addAll(langLabel, spacer, copyBtn);

        Node codeContent = buildHighlightedCode(code, language);
        box.getChildren().addAll(header, codeContent);
        return box;
    }

    private static Node buildHighlightedCode(String code, String language) {
        if (code == null || code.isEmpty()) {
            Label label = new Label("");
            label.getStyleClass().add("code-block-text");
            return label;
        }

        String[] lines = code.split("\n", -1);
        if (lines.length > 800) {
            Label codeLabel = new Label(code);
            codeLabel.setWrapText(false);
            codeLabel.getStyleClass().add("code-block-text");
            return codeLabel;
        }

        VBox codeBox = new VBox(2);
        codeBox.setFillWidth(true);

        for (String line : lines) {
            TextFlow lineFlow = new TextFlow();
            lineFlow.getStyleClass().add("code-block-text");

            if (line.isEmpty()) {
                Text emptyText = new Text(" ");
                emptyText.getStyleClass().add("code-block-text");
                lineFlow.getChildren().add(emptyText);
                codeBox.getChildren().add(lineFlow);
                continue;
            }

            Matcher m = SYNTAX_TOKEN_PATTERN.matcher(line);
            int lastIdx = 0;
            while (m.find()) {
                if (m.start() > lastIdx) {
                    Text plain = new Text(line.substring(lastIdx, m.start()));
                    plain.getStyleClass().add("code-block-text");
                    lineFlow.getChildren().add(plain);
                }

                String comment = m.group(1);
                String stringLit = m.group(2);
                String number = m.group(3);
                String ident = m.group(4);

                if (comment != null) {
                    Text cText = new Text(comment);
                    cText.getStyleClass().addAll("code-block-text", "syntax-comment");
                    lineFlow.getChildren().add(cText);
                } else if (stringLit != null) {
                    Text sText = new Text(stringLit);
                    sText.getStyleClass().addAll("code-block-text", "syntax-string");
                    lineFlow.getChildren().add(sText);
                } else if (number != null) {
                    Text nText = new Text(number);
                    nText.getStyleClass().addAll("code-block-text", "syntax-number");
                    lineFlow.getChildren().add(nText);
                } else if (ident != null) {
                    Text idText = new Text(ident);
                    if (SYNTAX_KEYWORDS.contains(ident)) {
                        idText.getStyleClass().addAll("code-block-text", "syntax-keyword");
                    } else if (Character.isUpperCase(ident.charAt(0)) && ident.length() > 1) {
                        idText.getStyleClass().addAll("code-block-text", "syntax-type");
                    } else {
                        idText.getStyleClass().add("code-block-text");
                    }
                    lineFlow.getChildren().add(idText);
                }

                lastIdx = m.end();
            }

            if (lastIdx < line.length()) {
                Text rest = new Text(line.substring(lastIdx));
                rest.getStyleClass().add("code-block-text");
                lineFlow.getChildren().add(rest);
            }

            codeBox.getChildren().add(lineFlow);
        }

        ScrollPane scroll = new ScrollPane(codeBox);
        scroll.setFitToWidth(true);
        scroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scroll.setStyle("-fx-background-color: transparent; -fx-background: transparent; -fx-border-color: transparent; -fx-padding: 0;");
        return scroll;
    }

    public static boolean isSafeExternalUrl(String url) {
        return parseSafeExternalUri(url) != null;
    }

    private static URI parseSafeExternalUri(String url) {
        if (url == null || url.isBlank()) {
            return null;
        }
        String cleanUrl = url.trim();
        if (cleanUrl.matches(".*[\"&|;`$<>\\r\\n\\s].*")) {
            return null;
        }
        try {
            URI parsed = URI.create(cleanUrl);
            String scheme = parsed.getScheme() != null ? parsed.getScheme().toLowerCase(java.util.Locale.ROOT) : "";
            if ((!"http".equals(scheme) && !"https".equals(scheme)) || parsed.getHost() == null || parsed.getHost().isBlank()) {
                return null;
            }
            return parsed;
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    public static void openExternalUrl(String url) {
        final URI safeUri = parseSafeExternalUri(url);
        if (safeUri == null) {
            return;
        }
        java.util.concurrent.CompletableFuture.runAsync(() -> {
            try {
                if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                    Desktop.getDesktop().browse(safeUri);
                } else if (System.getProperty("os.name", "").toLowerCase(java.util.Locale.ROOT).contains("win")) {
                    new ProcessBuilder("rundll32", "url.dll,FileProtocolHandler", safeUri.toASCIIString()).start();
                }
            } catch (Exception ignored) {
            }
        });
    }
}
