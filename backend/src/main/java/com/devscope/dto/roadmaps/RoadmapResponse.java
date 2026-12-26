package com.devscope.dto.roadmaps;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record RoadmapResponse(
    Long id,
    String title,
    String goalPrompt,
    String targetRole,
    int durationDays,
    BigDecimal progressPercentage,
    String status,
    int completedTasks,
    int totalTasks,
    Instant createdAt,
    List<TaskDto> tasks
) {
    public record TaskDto(
        Long id,
        int weekNumber,
        Integer dayNumber,
        String title,
        String description,
        String taskType,
        String completionCriteria,
        boolean completed,
        Instant completedAt
    ) {}
}
