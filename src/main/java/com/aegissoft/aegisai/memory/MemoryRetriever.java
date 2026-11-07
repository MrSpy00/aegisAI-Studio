package com.aegissoft.aegisai.memory;

import com.aegissoft.aegisai.model.MemoryEntry;
import com.aegissoft.aegisai.model.Persona;

import java.util.List;

/**
 * Strategy interface for retrieving the most contextually relevant memories for a user prompt.
 * Can be swapped from lexical/hybrid scoring to vector-embedding retrieval without changing callers.
 */
public interface MemoryRetriever {
    List<MemoryEntry> relevant(Persona persona, String userInput, int limit);
}
