package com.devscope.dto.skills;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record SkillAssessmentReportResponse(
    String targetRole,
    double overallReadinessScore,
    String providerUsed,
    String summary,
    int demonstratedCount,
    int partiallyDemonstratedCount,
    int selfReportedCount,
    int insufficientEvidenceCount,
    Instant assessedAt,
    List<CategoryScorePoint> categoryScores,
    List<SkillAssessmentItemDto> assessments,
    List<String> methodologyNotes
) {
    public record CategoryScorePoint(String category, double averageScore, int demonstrated, int total) {}

    public record EvidenceDto(String sourceType, String sourceReference, String summary, BigDecimal weight) {}

    public record SkillAssessmentItemDto(
        Long assessmentId,
        Long skillId,
        String skillName,
        String slug,
        String category,
        BigDecimal estimatedScore,
        String confidenceLevel,
        String evidenceStatus,
        String rationale,
        String missingEvidence,
        String recommendations,
        List<EvidenceDto> evidence
    ) {}
}
