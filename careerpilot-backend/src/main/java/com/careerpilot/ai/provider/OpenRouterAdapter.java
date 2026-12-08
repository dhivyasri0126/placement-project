package com.careerpilot.ai.provider;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class OpenRouterAdapter implements AiProvider {

    public static final String PROVIDER_NAME = "openrouter";
    private final OpenAiCompatibleChatClient client;

    public OpenRouterAdapter(
            @Value("${ai.openrouter.base-url:https://openrouter.ai/api/v1}") String baseUrl,
            @Value("${ai.openrouter.api-key:}") String apiKey,
            @Value("${ai.openrouter.model:openai/gpt-4o-mini}") String model,
            @Value("${ai.timeout-ms:30000}") int timeoutMs,
            @Value("${ai.max-retries:1}") int maxRetries) {
        this.client = new OpenAiCompatibleChatClient(
                PROVIDER_NAME,
                baseUrl,
                apiKey,
                model,
                timeoutMs,
                maxRetries,
                Map.of("X-Title", "CareerPilot")
        );
    }

    @Override
    public String providerName() {
        return PROVIDER_NAME;
    }

    @Override
    public AiCompletionResponse completeJson(AiCompletionRequest request) {
        return client.completeJson(request);
    }
}
