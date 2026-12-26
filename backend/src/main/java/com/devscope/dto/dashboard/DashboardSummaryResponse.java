package com.devscope.dto.dashboard;

import com.devscope.dto.profile.ConnectedAccountDto;

import java.time.Instant;
import java.util.List;
import java.util.Map;

public record DashboardSummaryResponse(
    String username,
    String fullName,
    String targetRole,
    int profileCompletenessPercent,
    int totalSelfReportedSkills,
    int connectedPlatformsCount,
    Instant lastSyncedAt,
    boolean githubDataAvailable,
    boolean codingStatsAvailable,
    boolean aiServiceOnline,
    String aiProvider,
    int githubRepoCount,
    int githubTotalStars,
    int githubCommitsLast30Days,
    int totalProblemsSolved,
    Integer highestCodingRating,
    Map<String, Integer> skillsByCategory,
    List<ConnectedAccountDto> platformStatuses,
    List<SyncLogDto> recentSyncs,
    List<String> dataIntegrityNotices
) {}
