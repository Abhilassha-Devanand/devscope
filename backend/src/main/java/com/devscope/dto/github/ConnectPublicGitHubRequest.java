package com.devscope.dto.github;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ConnectPublicGitHubRequest(
    @NotBlank(message = "GitHub username is required")
    @Size(min = 1, max = 39, message = "GitHub username must be 1–39 characters")
    @Pattern(regexp = "^[a-zA-Z0-9](?:[a-zA-Z0-9]|-(?=[a-zA-Z0-9])){0,38}$", message = "Invalid GitHub username format")
    String username
) {}
