package com.devscope.dto.profile;

import java.math.BigDecimal;
import java.time.Instant;

public record UserSkillDto(
    Long id,
    Long skillId,
    String name,
    String slug,
    String category,
    String evidenceStatus,
    String proficiencyLevel,
    BigDecimal estimatedScore,
    BigDecimal yearsUsed,
    boolean isUserConfirmed,
    Instant updatedAt
) {}
