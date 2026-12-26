package com.devscope.dto.compare;

import java.time.Instant;
import java.util.List;
import java.util.Map;

public record CompareResponseDto(
    Long comparisonId,
    String targetType,
    String identifier,
    Map<String, Object> currentUser,
    Map<String, Object> peer,
    Map<String, Object> analysis,
    Instant createdAt
) {
    public record PublicDeveloperDto(String username, String fullName, String targetRole, String githubUsername) {}
    public record ComparisonHistoryItemDto(Long id, String targetType, String identifier, String summary, Instant createdAt) {}
}
