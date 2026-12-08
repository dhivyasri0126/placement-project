package com.careerpilot.ai.provider;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class GroqAdapter implements AiProvider {

    public static final String PROVIDER_NAME = "groq";
    private final OpenAiCompatibleChatClient client;

    public GroqAdapter(
            @Value("${ai.groq.base-url:https://api.groq.com/openai/v1}") String baseUrl,
            @Value("${ai.groq.api-key:}") String apiKey,
            @Value("${ai.groq.model:llama-3.3-70b-versatile}") String model,
            @Value("${ai.timeout-ms:30000}") int timeoutMs,
            @Value("${ai.max-retries:1}") int maxRetries) {
        this.client = new OpenAiCompatibleChatClient(
                PROVIDER_NAME,
                baseUrl,
                apiKey,
                model,
                timeoutMs,
                maxRetries,
                Map.of()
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
