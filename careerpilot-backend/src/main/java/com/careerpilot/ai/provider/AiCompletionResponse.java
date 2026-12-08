package com.careerpilot.ai.provider;

import lombok.Builder;
import lombok.Value;

@Value
@Builder
public class AiCompletionResponse {
    String provider;
    String model;
    String content;
    Integer promptTokens;
    Integer completionTokens;
    Integer totalTokens;
    long latencyMs;
}
