package com.aegissoft.aegisai.memory;

import com.aegissoft.aegisai.model.MemoryEntry;
import com.aegissoft.aegisai.model.Persona;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Concrete Strategy for MemoryRetriever combining:
 * 1. Token & stem overlap (BM25-inspired lexical match)
 * 2. Semantic tag match
 * 3. Importance weight [0.0 - 1.0]
 * 4. Exponential recency decay
 * 5. Pinned memory priority boost
 */
public class HybridMemoryRetriever implements MemoryRetriever {
    private static final Locale TR_LOCALE = Locale.forLanguageTag("tr-TR");

    private final MemoryStore memoryStore;

    public HybridMemoryRetriever(MemoryStore memoryStore) {
        this.memoryStore = Objects.requireNonNull(memoryStore, "MemoryStore null olamaz.");
    }

    @Override
    public List<MemoryEntry> relevant(Persona persona, String userInput, int limit) {
        if (persona == null || limit <= 0) {
            return List.of();
        }
        List<MemoryEntry> allEntries = memoryStore.all(persona.getId());
        if (allEntries.isEmpty()) {
            return List.of();
        }

        Set<String> queryTokens = tokenize(userInput);
        long nowMs = Instant.now().toEpochMilli();

        record ScoredEntry(MemoryEntry entry, double score) {}
        List<ScoredEntry> scored = new ArrayList<>(allEntries.size());

        for (MemoryEntry entry : allEntries) {
            double score = computeScore(entry, queryTokens, nowMs);
            scored.add(new ScoredEntry(entry, score));
        }

        return scored.stream()
            .sorted(Comparator.comparingDouble(ScoredEntry::score).reversed())
            .limit(limit)
            .map(ScoredEntry::entry)
            .collect(Collectors.toList());
    }

    public double computeScore(MemoryEntry entry, Set<String> queryTokens, long nowMs) {
        Set<String> contentTokens = tokenize(entry.getContent());
        Set<String> tagTokens = new HashSet<>();
        for (String tag : entry.getTags()) {
            tagTokens.addAll(tokenize(tag));
        }

        double lexicalScore = 0.0;
        double tagScore = 0.0;
        if (!queryTokens.isEmpty()) {
            int contentMatches = 0;
            int tagMatches = 0;
            for (String q : queryTokens) {
                if (matchesTokenOrPrefix(contentTokens, q)) {
                    contentMatches++;
                }
                if (matchesTokenOrPrefix(tagTokens, q)) {
                    tagMatches++;
                }
            }
            lexicalScore = (double) contentMatches / Math.sqrt(queryTokens.size() + 1.0);
            tagScore = (double) tagMatches / Math.sqrt(queryTokens.size() + 1.0);
        }

        double ageDays = Math.max(0.0, (nowMs - entry.getUpdatedAtEpochMs()) / (1000.0 * 60.0 * 60.0 * 24.0));
        double recencyScore = Math.exp(-0.04 * ageDays);
        double importanceScore = entry.getImportance();
        double pinBonus = entry.isPinned() ? 0.65 : 0.0;

        return (lexicalScore * 2.2) + (tagScore * 1.6) + (importanceScore * 1.1) + (recencyScore * 0.45) + pinBonus;
    }

    private static boolean matchesTokenOrPrefix(Set<String> targetSet, String queryToken) {
        if (targetSet.contains(queryToken)) {
            return true;
        }
        if (queryToken.length() >= 4) {
            String prefix = queryToken.substring(0, 4);
            for (String target : targetSet) {
                if (target.startsWith(prefix) || queryToken.startsWith(target)) {
                    return true;
                }
            }
        }
        return false;
    }

    public static Set<String> tokenize(String text) {
        if (text == null || text.isBlank()) {
            return Set.of();
        }
        String normalized = text.toLowerCase(TR_LOCALE)
            .replaceAll("[^a-z0-9çğıöşü\\s-]", " ");
        String[] parts = normalized.split("\\s+");
        Set<String> tokens = new HashSet<>();
        for (String p : parts) {
            String trimmed = p.trim();
            if (trimmed.length() >= 2) {
                tokens.add(trimmed);
            }
        }
        return tokens;
    }
}
