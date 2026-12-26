package com.devscope.dto.profile;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record ProfileResponse(
    Long userId,
    String email,
    String username,
    String role,
    String fullName,
    String bio,
    String avatarUrl,
    String location,
    String targetRole,
    BigDecimal experienceYears,
    String websiteUrl,
    String linkedinUrl,
    String githubUsername,
    String leetcodeUsername,
    String codeforcesHandle,
    boolean isPublic,
    Instant lastSyncedAt,
    Instant createdAt,
    List<UserSkillDto> skills,
    List<ConnectedAccountDto> connectedAccounts
) {}
