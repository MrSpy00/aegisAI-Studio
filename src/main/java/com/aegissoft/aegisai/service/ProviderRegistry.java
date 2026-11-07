package com.aegissoft.aegisai.service;

import com.aegissoft.aegisai.model.ProviderProfile;
import com.aegissoft.aegisai.provider.LLMProvider;
import com.aegissoft.aegisai.provider.ProviderFactory;
import com.aegissoft.aegisai.storage.Repository;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Maintains active LLMProvider ("Brain") instances keyed by profile ID.
 * Collaborates with ProviderFactory and Repository<ProviderProfile, String>.
 */
public class ProviderRegistry {
    private final Repository<ProviderProfile, String> profileRepository;
    private final KeyVaultService keyVaultService;
    private final Map<String, LLMProvider> providers = new LinkedHashMap<>();

    public ProviderRegistry(Repository<ProviderProfile, String> profileRepository, KeyVaultService keyVaultService) {
        this.profileRepository = Objects.requireNonNull(profileRepository, "ProfileRepository null olamaz.");
        this.keyVaultService = Objects.requireNonNull(keyVaultService, "KeyVaultService null olamaz.");
        reloadProviders();
    }

    public synchronized void reloadProviders() {
        providers.clear();
        for (ProviderProfile profile : profileRepository.findAll()) {
            providers.put(profile.getId(), ProviderFactory.create(profile, keyVaultService));
        }
    }

    public synchronized LLMProvider getProvider(String profileId) {
        if (profileId != null && providers.containsKey(profileId)) {
            return providers.get(profileId);
        }
        if (providers.isEmpty()) {
            reloadProviders();
        }
        return providers.values().iterator().next();
    }

    public synchronized Optional<LLMProvider> getFallbackProvider(ProviderProfile primary) {
        if (primary == null) {
            return Optional.empty();
        }
        String fallbackId = primary.getFallbackProfileId();
        if (fallbackId != null && !fallbackId.isBlank() && !fallbackId.equals(primary.getId())) {
            LLMProvider fb = providers.get(fallbackId);
            if (fb != null) {
                return Optional.of(fb);
            }
        }
        return Optional.empty();
    }

    public synchronized List<ProviderProfile> getAllProfiles() {
        return new ArrayList<>(profileRepository.findAll());
    }

    public synchronized void saveProfile(ProviderProfile profile) {
        profileRepository.save(profile);
        providers.put(profile.getId(), ProviderFactory.create(profile, keyVaultService));
    }

    public synchronized boolean deleteProfile(String profileId) {
        boolean deleted = profileRepository.deleteById(profileId);
        if (deleted) {
            providers.remove(profileId);
        }
        return deleted;
    }
}
