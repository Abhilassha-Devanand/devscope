package com.devscope.dto.jobs;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;

public record JobReportResponse(
    Long jobId,
    String companyName,
    String jobTitle,
    String experienceRequirements,
    String educationRequirements,
    BigDecimal matchPercentage,
    String experienceGaps,
    String aiSummary,
    Map<String, Object> extractedMetadata,
    List<Map<String, Object>> matchedSkills,
    List<Map<String, Object>> partiallyMatchedSkills,
    List<Map<String, Object>> missingSkills,
    List<Map<String, Object>> insufficientEvidenceSkills,
    Map<String, Object> preparationPlan,
    Instant createdAt
) {
    public record JobHistoryItemDto(
        Long jobId,
        String companyName,
        String jobTitle,
        BigDecimal matchPercentage,
        int missingCount,
        boolean hasPrepPlan,
        Instant createdAt
    ) {}
}
