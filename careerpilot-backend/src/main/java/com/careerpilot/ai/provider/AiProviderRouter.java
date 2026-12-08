package com.careerpilot.ai.provider;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Component
public class AiProviderRouter {

    private final Map<String, AiProvider> providers;
    private final String primaryProvider;
    private final String fallbackProvider;

    public AiProviderRouter(
            List<AiProvider> providerList,
            @Value("${ai.provider:openrouter}") String primaryProvider,
            @Value("${ai.fallback-provider:}") String fallbackProvider) {
        this.providers = providerList.stream()
                .collect(Collectors.toMap(p -> p.providerName().toLowerCase(), Function.identity()));
        this.primaryProvider = primaryProvider.toLowerCase().trim();
        this.fallbackProvider = fallbackProvider != null ? fallbackProvider.toLowerCase().trim() : "";
    }

    public AiCompletionResponse route(AiCompletionRequest request) {
        AiProvider primary = providers.get(primaryProvider);
        if (primary == null) {
            throw new IllegalStateException("Configured AI provider not found: " + primaryProvider);
        }

        try {
            return primary.completeJson(request);
        } catch (RuntimeException primaryEx) {
            if (!fallbackProvider.isBlank() && !fallbackProvider.equals(primaryProvider)) {
                AiProvider fallback = providers.get(fallbackProvider);
                if (fallback != null) {
                    log.warn("Primary AI provider '{}' failed ({}); falling back to '{}'",
                            primaryProvider, primaryEx.getMessage(), fallbackProvider);
                    return fallback.completeJson(request);
                }
            }
            throw primaryEx;
        }
    }
}
