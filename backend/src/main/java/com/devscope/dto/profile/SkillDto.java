package com.devscope.dto.profile;

public record SkillDto(
    Long id,
    String name,
    String slug,
    String category,
    String description
) {}
