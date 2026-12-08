package com.careerpilot.ai.provider;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.time.Duration;
import java.util.List;
import java.util.Map;

@Slf4j
public class OpenAiCompatibleChatClient {

    private final String providerName;
    private final String apiKey;
    private final String defaultModel;
    private final int maxRetries;
    private final RestClient restClient;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public OpenAiCompatibleChatClient(
            String providerName,
            String baseUrl,
            String apiKey,
            String defaultModel,
            int timeoutMs,
            int maxRetries,
            Map<String, String> extraHeaders) {
        this.providerName = providerName;
        this.apiKey = apiKey;
        this.defaultModel = defaultModel;
        this.maxRetries = Math.max(0, maxRetries);

        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofMillis(timeoutMs));
        requestFactory.setReadTimeout(Duration.ofMillis(timeoutMs));

        RestClient.Builder builder = RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(requestFactory)
                .defaultHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE);

        if (extraHeaders != null) {
            extraHeaders.forEach(builder::defaultHeader);
        }
        this.restClient = builder.build();
    }

    public AiCompletionResponse completeJson(AiCompletionRequest request) {
        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalStateException("AI provider '" + providerName + "' API key is not configured.");
        }

        String model = (request.getModelOverride() != null && !request.getModelOverride().isBlank())
                ? request.getModelOverride()
                : defaultModel;

        Map<String, Object> body = Map.of(
                "model", model,
                "temperature", 0.2,
                "response_format", Map.of("type", "json_object"),
                "messages", List.of(
                        Map.of("role", "system", "content", request.getSystemPrompt()),
                        Map.of("role", "user", "content", request.getUserPrompt())
                )
        );

        long startNs = System.nanoTime();
        RestClientException lastException = null;

        for (int attempt = 0; attempt <= maxRetries; attempt++) {
            try {
                String rawResponse = restClient.post()
                        .uri("/chat/completions")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + apiKey)
                        .body(body)
                        .retrieve()
                        .body(String.class);

                long latencyMs = (System.nanoTime() - startNs) / 1_000_000;
                return parseResponse(rawResponse, model, latencyMs);
            } catch (RestClientException ex) {
                lastException = ex;
                log.warn("AI provider {} attempt {}/{} failed: {}", providerName, attempt + 1, maxRetries + 1, ex.getMessage());
            }
        }

        throw new IllegalStateException("AI provider '" + providerName + "' failed after " + (maxRetries + 1) + " attempts", lastException);
    }

    private AiCompletionResponse parseResponse(String rawResponse, String requestedModel, long latencyMs) {
        if (rawResponse == null || rawResponse.isBlank()) {
            throw new IllegalStateException("Empty response from AI provider '" + providerName + "'");
        }
        try {
            JsonNode root = objectMapper.readTree(rawResponse);
            String content = root.path("choices").path(0).path("message").path("content").asText("");
            if (content.isBlank()) {
                throw new IllegalStateException("AI provider '" + providerName + "' returned empty completion content");
            }
            String actualModel = root.path("model").asText(requestedModel);
            JsonNode usage = root.path("usage");
            Integer promptTokens = usage.has("prompt_tokens") ? usage.get("prompt_tokens").asInt() : null;
            Integer completionTokens = usage.has("completion_tokens") ? usage.get("completion_tokens").asInt() : null;
            Integer totalTokens = usage.has("total_tokens") ? usage.get("total_tokens").asInt() : null;

            return AiCompletionResponse.builder()
                    .provider(providerName)
                    .model(actualModel)
                    .content(content)
                    .promptTokens(promptTokens)
                    .completionTokens(completionTokens)
                    .totalTokens(totalTokens)
                    .latencyMs(latencyMs)
                    .build();
        } catch (IllegalStateException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to parse response from AI provider '" + providerName + "'", ex);
        }
    }
}
