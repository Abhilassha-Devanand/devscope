package com.devscope.dto.profile;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record UpdateProfileRequest(
    @Size(max = 120) String fullName,
    @Size(max = 1000) String bio,
    @Size(max = 500) String avatarUrl,
    @Size(max = 120) String location,
    @Size(max = 80) String targetRole,
    @DecimalMin("0.0") @DecimalMax("60.0") BigDecimal experienceYears,
    @Size(max = 300) String websiteUrl,
    @Size(max = 300) String linkedinUrl,
    @Size(max = 100) String githubUsername,
    @Size(max = 100) String leetcodeUsername,
    @Size(max = 100) String codeforcesHandle,
    Boolean isPublic
) {}
