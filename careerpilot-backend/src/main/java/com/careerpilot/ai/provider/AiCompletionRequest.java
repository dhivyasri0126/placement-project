package com.careerpilot.ai.provider;

import lombok.Builder;
import lombok.Value;

@Value
@Builder
public class AiCompletionRequest {
    String feature;
    String systemPrompt;
    String userPrompt;
    String modelOverride;
}
