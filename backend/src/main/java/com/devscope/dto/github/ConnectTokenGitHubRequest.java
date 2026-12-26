package com.devscope.dto.github;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ConnectTokenGitHubRequest(
    @NotBlank(message = "GitHub Personal Access Token is required")
    @Size(min = 10, max = 300, message = "Token format looks invalid")
    String token
) {}
