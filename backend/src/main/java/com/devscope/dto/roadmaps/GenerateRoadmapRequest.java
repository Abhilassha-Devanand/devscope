package com.devscope.dto.roadmaps;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record GenerateRoadmapRequest(
    @NotBlank(message = "Goal prompt is required")
    @Size(min = 5, max = 1000)
    String goalPrompt,

    @Size(max = 80)
    String targetRole,

    @Min(7) @Max(120)
    Integer durationDays
) {}
