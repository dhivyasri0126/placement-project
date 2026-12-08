package com.careerpilot.resume.dto;

import lombok.Builder;
import lombok.Value;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

@Value
@Builder
public class ResumeAnalysisDto {
    Long id;
    Long resumeId;
    BigDecimal overallScore;
    List<String> skillsDetected;
    List<String> missingCriticalSkills;
    String summary;
    List<String> feedback;
    String modelProvider;
    String modelName;
    String promptVersion;
    String status;
    Instant createdAt;
    Instant updatedAt;
}
