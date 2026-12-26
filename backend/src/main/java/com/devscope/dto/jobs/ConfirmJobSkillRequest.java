package com.devscope.dto.jobs;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ConfirmJobSkillRequest(
    @NotBlank(message = "Skill name is required")
    @Size(max = 100)
    String skillName
) {}
