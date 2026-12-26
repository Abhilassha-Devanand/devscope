package com.devscope.dto.auth;

import java.time.Instant;

public record UserSummaryDto(
    Long id,
    String email,
    String username,
    String fullName,
    String targetRole,
    String avatarUrl,
    String role,
    Instant createdAt
) {}
