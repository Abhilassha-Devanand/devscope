package com.devscope.dto.jobs;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AnalyzeJobRequest(
    @Size(max = 160) String companyName,
    @Size(max = 200) String jobTitle,
    @NotBlank(message = "Please paste a job description to analyze")
    @Size(min = 20, max = 30000, message = "Job description must be between 20 and 30,000 characters")
    String rawDescription
) {}
