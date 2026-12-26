package com.devscope.dto.dashboard;

import com.devscope.dto.profile.ConnectedAccountDto;

import java.time.Instant;
import java.util.List;

public record SyncLogDto(
    Long id,
    String source,
    String status,
    int recordsProcessed,
    String message,
    Instant startedAt,
    Instant completedAt
) {}
