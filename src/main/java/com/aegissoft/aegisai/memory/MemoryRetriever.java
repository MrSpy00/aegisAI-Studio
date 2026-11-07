package com.aegissoft.aegisai.memory;

import com.aegissoft.aegisai.model.MemoryEntry;
import com.aegissoft.aegisai.model.Persona;

import java.util.List;

public interface MemoryRetriever {
    List<MemoryEntry> relevant(Persona persona, String userInput, int limit);
}
