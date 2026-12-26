package com.devscope.dto.timeline;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.List;

public record TimelineDtos() {

    public record CreateMilestoneRequest(
        @NotBlank @Size(max = 50) String eventType,
        @NotBlank @Size(max = 200) String title,
        @Size(max = 500) String description,
        @NotNull LocalDate eventDate
    ) {}

    public record MilestoneItemDto(
        String id,
        Long dbId,
        String eventType,
        String source,
        String title,
        String description,
        LocalDate eventDate
    ) {}

    public record MonthlyCountDto(String month, int milestones) {}

    public record TimelineResponse(
        int totalMilestones,
        List<MonthlyCountDto> monthlyProgress,
        List<MilestoneItemDto> milestones
    ) {}
}
