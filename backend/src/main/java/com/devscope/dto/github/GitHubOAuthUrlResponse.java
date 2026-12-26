package com.devscope.dto.github;

public record GitHubOAuthUrlResponse(
    boolean configured,
    String authorizationUrl,
    String message
) {}
