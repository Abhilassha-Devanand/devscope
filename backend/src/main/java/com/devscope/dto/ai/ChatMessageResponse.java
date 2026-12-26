package com.devscope.dto.ai;

import java.time.Instant;
import java.util.List;

public record ChatMessageResponse(
    String sessionId,
    String reply,
    String providerUsed,
    List<String> suggestedFollowups,
    Instant createdAt
) {
    public record HistoryMessageDto(Long id, String role, String content, Instant createdAt) {}
    public record SessionSummaryDto(String sessionId, String preview, Instant lastMessageAt) {}
}
