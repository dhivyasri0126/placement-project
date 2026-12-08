package com.careerpilot.ai.dto;

import lombok.Builder;
import lombok.Value;

import java.math.BigDecimal;
import java.util.List;

@Value
@Builder
public class ResumeAnalysisAiResult {
    BigDecimal overallScore;
    List<String> skillsDetected;
    List<String> missingCriticalSkills;
    String summary;
    List<String> feedback;
    String rawStructuredJson;
    String provider;
    String model;
    String promptVersion;
}
