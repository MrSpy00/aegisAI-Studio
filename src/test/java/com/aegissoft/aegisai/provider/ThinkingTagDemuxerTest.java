package com.aegissoft.aegisai.provider;

import com.aegissoft.aegisai.exception.ProviderException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ThinkingTagDemuxerTest {

    @Test
    @DisplayName("ThinkingTagDemuxer separates think tags from user visible content")
    void demuxSeparatesThinkTagsFromContent() {
        List<String> contentTokens = new ArrayList<>();
        List<String> reasoningTokens = new ArrayList<>();
        StringBuilder accumulated = new StringBuilder();

        StreamListener mockListener = new StreamListener() {
            @Override
            public void onToken(String token) {
                contentTokens.add(token);
            }

            @Override
            public void onReasoningToken(String token) {
                reasoningTokens.add(token);
            }

            @Override
            public void onComplete(String fullText, long elapsedMs) {
            }

            @Override
            public void onError(ProviderException exception) {
            }
        };

        ThinkingTagDemuxer demuxer = new ThinkingTagDemuxer(mockListener, accumulated);

        demuxer.onToken("<think>");
        demuxer.onToken("Adım 1: Mimari inceleme.");
        demuxer.onToken("</think>");
        demuxer.onToken("Kullanıcıya sunulacak nihai yanıt.");

        assertEquals(List.of("Adım 1: Mimari inceleme."), reasoningTokens);
        assertEquals(List.of("Kullanıcıya sunulacak nihai yanıt."), contentTokens);

        String cleaned = ThinkingTagDemuxer.cleanThinkTags("<think>Adım 1: Mimari inceleme.</think>Kullanıcıya sunulacak nihai yanıt.");
        assertEquals("Kullanıcıya sunulacak nihai yanıt.", cleaned);
    }

    @Test
    @DisplayName("ThinkingTagDemuxer handles split tokens across chunk boundaries")
    void demuxHandlesSplitTokensAcrossBoundaries() {
        List<String> contentTokens = new ArrayList<>();
        List<String> reasoningTokens = new ArrayList<>();
        StringBuilder accumulated = new StringBuilder();

        StreamListener mockListener = new StreamListener() {
            @Override
            public void onToken(String token) {
                contentTokens.add(token);
            }

            @Override
            public void onReasoningToken(String token) {
                reasoningTokens.add(token);
            }

            @Override
            public void onComplete(String fullText, long elapsedMs) {
            }

            @Override
            public void onError(ProviderException exception) {
            }
        };

        ThinkingTagDemuxer demuxer = new ThinkingTagDemuxer(mockListener, accumulated);

        demuxer.onToken("<th");
        demuxer.onToken("ink>Gizli analiz ");
        demuxer.onToken("yapılıyor.");
        demuxer.onToken("</th");
        demuxer.onToken("ink>");
        demuxer.onToken("Harici ");
        demuxer.onToken("çıktı.");

        String combinedReasoning = String.join("", reasoningTokens);
        String combinedContent = String.join("", contentTokens);

        assertEquals("Gizli analiz yapılıyor.", combinedReasoning);
        assertEquals("Harici çıktı.", combinedContent);
    }

    @Test
    @DisplayName("ThinkingTagDemuxer forwards native reasoning tokens directly")
    void demuxPassesThroughNativeReasoningTokens() {
        List<String> reasoningTokens = new ArrayList<>();
        StringBuilder accumulated = new StringBuilder();

        StreamListener mockListener = new StreamListener() {
            @Override
            public void onToken(String token) {
            }

            @Override
            public void onReasoningToken(String token) {
                reasoningTokens.add(token);
            }

            @Override
            public void onComplete(String fullText, long elapsedMs) {
            }

            @Override
            public void onError(ProviderException exception) {
            }
        };

        ThinkingTagDemuxer demuxer = new ThinkingTagDemuxer(mockListener, accumulated);
        demuxer.onReasoningToken("Anthropic thinking delta token");

        assertEquals(List.of("Anthropic thinking delta token"), reasoningTokens);
    }

    @Test
    @DisplayName("cleanThinkTags handles normal text and strips tags properly")
    void cleanThinkTagsHandlesNormalAndTaggedText() {
        String normal = "Herhangi bir etiket içermeyen normal metin.";
        assertEquals(normal, ThinkingTagDemuxer.cleanThinkTags(normal));

        String tagged = "<think>Derin düşünce süreci</think>Asıl mesaj içeriği.";
        assertEquals("Asıl mesaj içeriği.", ThinkingTagDemuxer.cleanThinkTags(tagged));
    }
}
