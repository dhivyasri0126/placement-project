package com.careerpilot.ai.service;

import com.careerpilot.ai.dto.ResumeAnalysisAiResult;
import com.careerpilot.ai.entity.AiRequestLog;
import com.careerpilot.ai.prompt.PromptRegistry;
import com.careerpilot.ai.provider.AiCompletionRequest;
import com.careerpilot.ai.provider.AiCompletionResponse;
import com.careerpilot.ai.provider.AiProviderRouter;
import com.careerpilot.ai.repository.AiRequestLogRepository;
import com.careerpilot.ai.validation.AiOutputValidator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AiApplicationService {

    private static final String FEATURE_RESUME_ANALYSIS = "RESUME_ANALYSIS";

    private final AiProviderRouter providerRouter;
    private final PromptRegistry promptRegistry;
    private final AiOutputValidator outputValidator;
    private final AiRequestLogRepository requestLogRepository;

    public ResumeAnalysisAiResult analyzeResume(
            Long userId,
            String resumeText,
            String targetCompany,
            String targetRole,
            String requiredSkillsCsv) {

        AiCompletionRequest request = AiCompletionRequest.builder()
                .feature(FEATURE_RESUME_ANALYSIS)
                .systemPrompt(promptRegistry.resumeAnalysisSystemPrompt())
                .userPrompt(promptRegistry.resumeAnalysisUserPrompt(
                        resumeText, targetCompany, targetRole, requiredSkillsCsv))
                .build();

        AiCompletionResponse response = null;
        try {
            response = providerRouter.route(request);
            ResumeAnalysisAiResult result = outputValidator.validateResumeAnalysis(
                    response.getContent(),
                    response.getProvider(),
                    response.getModel(),
                    PromptRegistry.RESUME_ANALYSIS_VERSION
            );
            saveLog(userId, response, "SUCCESS");
            return result;
        } catch (RuntimeException ex) {
            if (response != null) {
                saveLog(userId, response, "INVALID_OUTPUT");
            } else {
                requestLogRepository.save(AiRequestLog.builder()
                        .userId(userId)
                        .feature(FEATURE_RESUME_ANALYSIS)
                        .provider("router")
                        .model("unassigned")
                        .status("FAILED")
                        .build());
            }
            throw ex;
        }
    }

    private void saveLog(Long userId, AiCompletionResponse response, String status) {
        requestLogRepository.save(AiRequestLog.builder()
                .userId(userId)
                .feature(FEATURE_RESUME_ANALYSIS)
                .provider(response.getProvider())
                .model(response.getModel())
                .promptTokens(response.getPromptTokens())
                .completionTokens(response.getCompletionTokens())
                .totalTokens(response.getTotalTokens())
                .latencyMs(response.getLatencyMs())
                .status(status)
                .build());
    }
}
