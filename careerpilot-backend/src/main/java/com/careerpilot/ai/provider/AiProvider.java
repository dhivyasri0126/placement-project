package com.careerpilot.ai.provider;

public interface AiProvider {

    String providerName();

    AiCompletionResponse completeJson(AiCompletionRequest request);
}
