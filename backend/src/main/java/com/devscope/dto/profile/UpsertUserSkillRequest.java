package com.devscope.dto.profile;

import com.devscope.entity.enums.ProficiencyLevel;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record UpsertUserSkillRequest(
    Long skillId,

    @Size(max = 100, message = "Skill name must be at most 100 characters")
    String skillName,

    @Size(max = 60)
    String category,

    @NotNull(message = "Proficiency level is required")
    ProficiencyLevel proficiencyLevel,

    @DecimalMin("0.0") @DecimalMax("50.0")
    BigDecimal yearsUsed,

    Boolean isUserConfirmed
) {}
