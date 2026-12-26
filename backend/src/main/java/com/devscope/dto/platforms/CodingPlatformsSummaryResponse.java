package com.devscope.dto.platforms;

import java.util.List;
import java.util.Map;

public record CodingPlatformsSummaryResponse(
    int totalProblemsSolved,
    int easySolved,
    int mediumSolved,
    int hardSolved,
    int totalContests,
    Integer highestRating,
    String highestRatingPlatform,
    int connectedCount,
    List<PlatformStatsDto> platforms,
    List<TopicStatPoint> aggregatedTopics,
    List<Map<String, Object>> codeforcesRatingHistory,
    List<String> notices
) {
    public record TopicStatPoint(String topic, int count) {}
}
