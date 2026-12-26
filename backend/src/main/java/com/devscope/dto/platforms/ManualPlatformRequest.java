package com.devscope.dto.platforms;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ManualPlatformRequest(
    @NotBlank(message = "Username/handle is required")
    @Size(min = 1, max = 100)
    String handle,

    @Min(0)
    Integer problemsSolved,

    @Min(0)
    Integer codingScore,

    @Size(max = 200)
    String badges,

    @Size(max = 300)
    String certifications
) {}
