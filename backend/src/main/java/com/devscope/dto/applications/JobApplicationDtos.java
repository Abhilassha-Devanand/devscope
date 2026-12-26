package com.devscope.dto.applications;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public record JobApplicationDtos() {

    public record CreateApplicationRequest(
        Long jobDescriptionId,
        @NotBlank(message = "Company name is required") @Size(max = 160) String companyName,
        @NotBlank(message = "Job title is required") @Size(max = 200) String jobTitle,
        BigDecimal matchPercentage,
        List<String> missingSkills,
        String preparationStatus,
        String applicationStatus,
        LocalDate appliedDate,
        String notes
    ) {}

    public record UpdateApplicationRequest(
        String applicationStatus,
        String preparationStatus,
        LocalDate appliedDate,
        String notes
    ) {}

    public record ApplicationDto(
        Long id,
        Long jobDescriptionId,
        String companyName,
        String jobTitle,
        BigDecimal matchPercentage,
        List<String> missingSkills,
        String preparationStatus,
        String applicationStatus,
        LocalDate appliedDate,
        String notes,
        Instant createdAt,
        Instant updatedAt
    ) {}

    public record ApplicationsDashboardResponse(
        int totalApplications,
        Map<String, Integer> statusCounts,
        List<ApplicationDto> applications
    ) {}
}
