package com.careerpilot.ai.validation;

import com.careerpilot.ai.dto.ResumeAnalysisAiResult;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

@Component
public class AiOutputValidator {

    private final ObjectMapper objectMapper = new ObjectMapper();

    public ResumeAnalysisAiResult validateResumeAnalysis(
            String rawJson,
            String provider,
            String model,
            String promptVersion) {
        if (rawJson == null || rawJson.isBlank()) {
            throw new IllegalStateException("AI output is empty");
        }

        try {
            String normalizedJson = stripMarkdownFences(rawJson);
            JsonNode root = objectMapper.readTree(normalizedJson);
            if (!root.isObject()) {
                throw new IllegalStateException("AI output must be a JSON object");
            }

            if (!root.has("overallScore") || !root.get("overallScore").isNumber()) {
                throw new IllegalStateException("AI output missing numeric 'overallScore'");
            }
            BigDecimal score = root.get("overallScore").decimalValue().setScale(2, RoundingMode.HALF_UP);
            if (score.compareTo(BigDecimal.ZERO) < 0 || score.compareTo(new BigDecimal("100")) > 0) {
                throw new IllegalStateException("AI 'overallScore' out of bounds (0..100): " + score);
            }

            String summary = root.path("summary").asText("").trim();
            if (summary.isBlank()) {
                throw new IllegalStateException("AI output missing non-empty 'summary'");
            }

            List<String> skillsDetected = readStringArray(root, "skillsDetected", true);
            List<String> missingSkills = readStringArray(root, "missingCriticalSkills", true);
            List<String> feedback = readStringArray(root, "feedback", true);

            return ResumeAnalysisAiResult.builder()
                    .overallScore(score)
                    .skillsDetected(skillsDetected)
                    .missingCriticalSkills(missingSkills)
                    .summary(summary)
                    .feedback(feedback)
                    .rawStructuredJson(objectMapper.writeValueAsString(root))
                    .provider(provider)
                    .model(model)
                    .promptVersion(promptVersion)
                    .build();
        } catch (IllegalStateException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new IllegalStateException("AI output failed JSON schema validation: " + ex.getMessage(), ex);
        }
    }

    private List<String> readStringArray(JsonNode root, String field, boolean required) {
        JsonNode node = root.get(field);
        if (node == null || !node.isArray()) {
            if (required) {
                throw new IllegalStateException("AI output missing array field '" + field + "'");
            }
            return List.of();
        }
        List<String> items = new ArrayList<>();
        for (JsonNode item : node) {
            String text = item.asText("").trim();
            if (!text.isBlank()) {
                items.add(text);
            }
        }
        return items;
    }

    private String stripMarkdownFences(String raw) {
        String trimmed = raw.trim();
        if (trimmed.startsWith("```")) {
            int firstNewline = trimmed.indexOf('\n');
            if (firstNewline > 0) {
                trimmed = trimmed.substring(firstNewline + 1);
            }
            if (trimmed.endsWith("```")) {
                trimmed = trimmed.substring(0, trimmed.length() - 3);
            }
        }
        return trimmed.trim();
    }
}
