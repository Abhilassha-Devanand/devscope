package com.devscope.dto.platforms;

import java.time.Instant;
import java.util.List;
import java.util.Map;

public record PlatformStatsDto(
    String platform,
    String handle,
    String profileUrl,
    String connectionStatus,
    String dataAvailability,
    boolean supportsLiveApi,
    Integer currentRating,
    Integer maxRating,
    String rankLabel,
    Integer globalRanking,
    Integer totalSolved,
    Integer easySolved,
    Integer mediumSolved,
    Integer hardSolved,
    Integer contestsParticipated,
    Map<String, Integer> topicBreakdown,
    List<Map<String, Object>> ratingHistory,
    Instant lastSyncedAt,
    String lastError
) {}
