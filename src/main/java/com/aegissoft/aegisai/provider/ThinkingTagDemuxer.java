package com.aegissoft.aegisai.provider;

import com.aegissoft.aegisai.exception.ProviderException;

public class ThinkingTagDemuxer implements StreamListener {
    private final StreamListener downstream;
    private final StringBuilder accumulated;
    private final StringBuilder buffer = new StringBuilder();
    private boolean insideThinkTag = false;

    public ThinkingTagDemuxer(StreamListener downstream, StringBuilder accumulated) {
        this.downstream = downstream;
        this.accumulated = accumulated;
    }

    @Override
    public void onToken(String token) {
        if (token == null || token.isEmpty()) {
            return;
        }

        buffer.append(token);
        processBuffer(false);
    }

    private void processBuffer(boolean isFinal) {
        while (buffer.length() > 0) {
            if (!insideThinkTag) {
                int thinkStart = buffer.indexOf("<think>");
                if (thinkStart >= 0) {
                    if (thinkStart > 0) {
                        String prefix = buffer.substring(0, thinkStart);
                        downstream.onToken(prefix);
                    }
                    insideThinkTag = true;
                    buffer.delete(0, thinkStart + 7);
                } else {
                    if (!isFinal && mightBeTagPrefix(buffer.toString(), "<think>")) {
                        break;
                    }
                    String text = buffer.toString();
                    downstream.onToken(text);
                    buffer.setLength(0);
                }
            } else {
                int thinkEnd = buffer.indexOf("</think>");
                if (thinkEnd >= 0) {
                    if (thinkEnd > 0) {
                        String thought = buffer.substring(0, thinkEnd);
                        downstream.onReasoningToken(thought);
                    }
                    insideThinkTag = false;
                    buffer.delete(0, thinkEnd + 8);
                    while (buffer.length() > 0 && (buffer.charAt(0) == '\n' || buffer.charAt(0) == '\r')) {
                        buffer.deleteCharAt(0);
                    }
                } else {
                    if (!isFinal && mightBeTagPrefix(buffer.toString(), "</think>")) {
                        int candidate = findTagPrefixStart(buffer.toString(), "</think>");
                        if (candidate > 0) {
                            String thought = buffer.substring(0, candidate);
                            downstream.onReasoningToken(thought);
                            buffer.delete(0, candidate);
                        }
                        break;
                    }
                    String thought = buffer.toString();
                    downstream.onReasoningToken(thought);
                    buffer.setLength(0);
                }
            }
        }
    }

    private static boolean mightBeTagPrefix(String text, String tag) {
        for (int i = 1; i < tag.length(); i++) {
            if (text.endsWith(tag.substring(0, i))) {
                return true;
            }
        }
        return false;
    }

    private static int findTagPrefixStart(String text, String tag) {
        for (int i = tag.length() - 1; i >= 1; i--) {
            String prefix = tag.substring(0, i);
            if (text.endsWith(prefix)) {
                return text.length() - prefix.length();
            }
        }
        return -1;
    }

    @Override
    public void onReasoningToken(String thinkingToken) {
        if (thinkingToken != null && !thinkingToken.isEmpty()) {
            downstream.onReasoningToken(thinkingToken);
        }
    }

    @Override
    public void onComplete(String fullText, long elapsedMs) {
        processBuffer(true);
        String cleaned = cleanThinkTags(accumulated.toString());
        accumulated.setLength(0);
        accumulated.append(cleaned);
        downstream.onComplete(cleaned, elapsedMs);
    }

    public static String cleanThinkTags(String text) {
        if (text == null || !text.contains("<think>")) {
            return text != null ? text : "";
        }
        String strippedClosed = text.replaceAll("(?s)<think>.*?</think>", "");
        return strippedClosed.replaceAll("(?s)<think>.*$", "").stripLeading();
    }

    @Override
    public void onError(ProviderException exception) {
        downstream.onError(exception);
    }

    public boolean isInsideThinkTag() {
        return insideThinkTag;
    }
}
