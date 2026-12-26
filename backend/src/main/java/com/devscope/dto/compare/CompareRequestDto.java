package com.devscope.dto.compare;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CompareRequestDto(
    @NotBlank(message = "Target type is required")
    @Pattern(regexp = "GITHUB|DEVSCOPE", message = "Target type must be GITHUB or DEVSCOPE")
    String targetType,

    @NotBlank(message = "Username or handle is required")
    @Size(min = 1, max = 100)
    String identifier
) {}
