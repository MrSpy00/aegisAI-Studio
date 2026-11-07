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

import java.awt.Desktop;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class MarkdownRenderer {
    private static final Pattern INLINE_TOKEN_PATTERN = Pattern.compile(
            "`([^`]+)`|\\*\\*([^*]+)\\*\\*|(?<!\\*)\\*([^*\\n]+)\\*(?!\\*)|\\[([^\\]]+)\\]\\((https?://[^)\\s]+)\\)|(https?://[a-zA-Z0-9.-]+(?:/[^\\s)<>\"']*)?)"
    );
    private static final Pattern ORDERED_LIST_PATTERN = Pattern.compile("^(\\d+)\\.\\s+(.*)$");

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
        List<String[]> tableRows = new ArrayList<>();

        for (String line : lines) {
            String trimmed = line.trim();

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

            if (trimmed.startsWith("> ")) {
                flushParagraph(container, paragraphBuffer);
                container.getChildren().add(buildBlockquote(trimmed.substring(2).trim()));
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

        if (maxCols == 2) {
            double c0Width = Math.max(140.0, Math.min(240.0, colMaxChars[0] * 8.5 + 24.0));
            ColumnConstraints cc0 = new ColumnConstraints();
            cc0.setMinWidth(c0Width);
            cc0.setPrefWidth(c0Width);
            cc0.setHgrow(Priority.NEVER);
            grid.getColumnConstraints().add(cc0);

            ColumnConstraints cc1 = new ColumnConstraints();
            cc1.setMinWidth(260.0);
            cc1.setHgrow(Priority.ALWAYS);
            grid.getColumnConstraints().add(cc1);
        } else {
            for (int c = 0; c < maxCols; c++) {
                ColumnConstraints cc = new ColumnConstraints();
                double minW = Math.max(110.0, Math.min(260.0, colMaxChars[c] * 8.0 + 20.0));
                cc.setMinWidth(minW);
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
                TextFlow cellFlow = buildInlineFlow(cols[c], r == 0 ? "md-bold" : "md-text");
                cellFlow.setMinWidth(colMaxChars[c] > 0 ? 80.0 : 30.0);
                VBox cellBox = new VBox(cellFlow);
                cellBox.setAlignment(Pos.CENTER_LEFT);
                cellBox.setPadding(new Insets(5, 8, 5, 8));
                if (r == 0) {
                    cellBox.getStyleClass().add("md-table-header");
                    cellBox.setStyle("-fx-background-color: -m3-surface-highest; -fx-background-radius: 6px;");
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
        TextFlow flow = new TextFlow();
        flow.setLineSpacing(3.0);

        Matcher matcher = INLINE_TOKEN_PATTERN.matcher(input);
        int lastEnd = 0;

        while (matcher.find()) {
            if (matcher.start() > lastEnd) {
                String plain = input.substring(lastEnd, matcher.start());
                Text plainNode = new Text(plain);
                plainNode.getStyleClass().add(defaultTextClass);
                flow.getChildren().add(plainNode);
            }

            String inlineCode = matcher.group(1);
            String boldText = matcher.group(2);
            String italicText = matcher.group(3);
            String linkText = matcher.group(4);
            String linkUrl = matcher.group(5);
            String rawUrl = matcher.group(6);

            if (inlineCode != null) {
                Label codePill = new Label(inlineCode);
                codePill.getStyleClass().add("md-inline-code");
                flow.getChildren().add(codePill);
            } else if (boldText != null) {
                Text boldNode = new Text(boldText);
                boldNode.getStyleClass().addAll(defaultTextClass, "md-bold");
                flow.getChildren().add(boldNode);
            } else if (italicText != null) {
                Text italicNode = new Text(italicText);
                italicNode.getStyleClass().addAll(defaultTextClass, "md-italic");
                flow.getChildren().add(italicNode);
            } else if (linkText != null && linkUrl != null) {
                Hyperlink link = new Hyperlink(linkText);
                link.getStyleClass().add("md-link");
                link.setOnAction(e -> openExternalUrl(linkUrl));
                flow.getChildren().add(link);
            } else if (rawUrl != null) {
                Hyperlink link = new Hyperlink(rawUrl);
                link.getStyleClass().add("md-link");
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

    private static VBox buildCodeBlock(String language, String code) {
        VBox box = new VBox(6);
        box.getStyleClass().add("code-block-container");

        HBox header = new HBox(8);
        header.setAlignment(Pos.CENTER_LEFT);

        String langTitle = (language == null || language.isBlank()) ? "CODE" : language.toUpperCase();
        Label langLabel = new Label(langTitle);
        langLabel.getStyleClass().add("badge-pill");
        langLabel.setMinWidth(Region.USE_PREF_SIZE);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button copyBtn = new Button("Kopyala");
        copyBtn.getStyleClass().add("tonal-button");
        copyBtn.setMinWidth(Region.USE_PREF_SIZE);
        copyBtn.setStyle("-fx-padding: 3 10 3 10; -fx-font-size: 11px;");
        copyBtn.setOnAction(e -> {
            ClipboardContent content = new ClipboardContent();
            content.putString(code);
            Clipboard.getSystemClipboard().setContent(content);
            copyBtn.setText("Kopyalandı ✓");
        });

        header.getChildren().addAll(langLabel, spacer, copyBtn);

        Label codeLabel = new Label(code);
        codeLabel.setWrapText(true);
        codeLabel.getStyleClass().add("code-block-text");
        codeLabel.setMaxWidth(Double.MAX_VALUE);

        box.getChildren().addAll(header, codeLabel);
        return box;
    }

    public static void openExternalUrl(String url) {
        if (url == null || url.isBlank()) {
            return;
        }
        String cleanUrl = url.trim();
        java.util.concurrent.CompletableFuture.runAsync(() -> {
            try {
                if (System.getProperty("os.name", "").toLowerCase().contains("win")) {
                    new ProcessBuilder("cmd", "/c", "start", "", cleanUrl).start();
                } else if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                    Desktop.getDesktop().browse(URI.create(cleanUrl));
                }
            } catch (Exception ignored) {
            }
        });
    }
}
