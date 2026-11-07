package com.aegissoft.aegisai.service;

import com.aegissoft.aegisai.model.ChatMessage;
import com.aegissoft.aegisai.model.Conversation;
import com.aegissoft.aegisai.model.Role;
import com.aegissoft.aegisai.storage.Repository;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * Computes real-time telemetry and provider statistics using Java Collections, Generics, and Streams.
 */
public class StatsService {
    private final Repository<Conversation, String> conversationRepository;

    public StatsService(Repository<Conversation, String> conversationRepository) {
        this.conversationRepository = Objects.requireNonNull(conversationRepository, "ConversationRepository null olamaz.");
    }

    public record ProviderMetric(
        String providerId,
        long responseCount,
        double averageLatencyMs,
        long totalEstimatedTokens
    ) {}

    public record GlobalStats(
        int totalConversations,
        long totalMessages,
        long totalEstimatedTokens,
        Map<String, ProviderMetric> byProvider
    ) {}

    public GlobalStats computeStats() {
        List<Conversation> conversations = conversationRepository.findAll();
        List<ChatMessage> allMessages = conversations.stream()
            .flatMap(c -> c.getMessages().stream())
            .toList();

        long totalTokens = allMessages.stream()
            .mapToLong(ChatMessage::getEstimatedTokens)
            .sum();

        Map<String, List<ChatMessage>> groupedByProvider = allMessages.stream()
            .filter(m -> m.getRole() == Role.ASSISTANT || m.getRole() == Role.COUNCIL_MEMBER)
            .filter(m -> !m.getProviderId().isBlank())
            .collect(Collectors.groupingBy(ChatMessage::getProviderId));

        Map<String, ProviderMetric> metrics = new LinkedHashMap<>();
        for (Map.Entry<String, List<ChatMessage>> entry : groupedByProvider.entrySet()) {
            String providerId = entry.getKey();
            List<ChatMessage> msgs = entry.getValue();
            long count = msgs.size();
            double avgLatency = msgs.stream()
                .mapToLong(ChatMessage::getElapsedMs)
                .average()
                .orElse(0.0);
            long providerTokens = msgs.stream()
                .mapToLong(ChatMessage::getEstimatedTokens)
                .sum();
            metrics.put(providerId, new ProviderMetric(providerId, count, Math.round(avgLatency), providerTokens));
        }

        return new GlobalStats(conversations.size(), allMessages.size(), totalTokens, metrics);
    }
}
