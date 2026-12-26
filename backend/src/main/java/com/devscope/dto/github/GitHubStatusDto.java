package com.devscope.dto.github;

import java.time.Instant;

public record GitHubStatusDto(
    String connectionStatus,
    String username,
    String profileUrl,
    String authMode,
    boolean oauthConfigured,
    int syncedRepositories,
    Instant lastSyncedAt,
    String lastError
) {}
