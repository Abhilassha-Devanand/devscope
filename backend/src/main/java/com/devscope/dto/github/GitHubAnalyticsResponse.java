package com.devscope.dto.github;

import java.time.Instant;
import java.util.List;

public record GitHubAnalyticsResponse(
    GitHubStatusDto status,
    int totalRepositories,
    int publicRepositories,
    int privateRepositories,
    int totalCommitsSynced,
    int commitsLast7Days,
    int commitsLast30Days,
    int totalPullRequests,
    int mergedPullRequests,
    int openIssues,
    int totalStars,
    int totalForks,
    List<LanguageShareDto> languageDistribution,
    List<CommitActivityPoint> commitActivity,
    List<GitHubRepositoryDto> recentRepositories,
    List<String> technologySummary,
    List<String> notices,
    Instant lastSyncedAt
) {
    public record CommitActivityPoint(String date, int commits) {}
}
