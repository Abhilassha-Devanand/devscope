package com.devscope.dto.profile;

import java.time.Instant;

public record ConnectedAccountDto(
    String platform,
    String username,
    String profileUrl,
    String connectionStatus,
    Instant lastSyncedAt,
    String lastError,
    boolean implementedInCurrentPhase
) {}
