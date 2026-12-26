package com.devscope.dto.skills;

import jakarta.validation.constraints.Size;

public record RunSkillAssessmentRequest(
    @Size(max = 80)
    String targetRole
) {}
