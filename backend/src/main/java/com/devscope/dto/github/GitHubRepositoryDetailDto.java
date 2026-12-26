package com.devscope.dto.github;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public record GitHubRepositoryDetailDto(
    Long id,
    String name,
    String fullName,
    String description,
    String primaryLanguage,
    String htmlUrl,
    boolean isPrivate,
    boolean isFork,
    String defaultBranch,
    int starsCount,
    int forksCount,
    int openIssuesCount,
    int commitCount,
    String readmeExcerpt,
    Instant repoUpdatedAt,
    List<LanguageShareDto> languages,
    List<PullRequestDto> pullRequests,
    List<CommitPointDto> commitHistory,
    Map<String, Object> projectIntelligence
) {
    public record PullRequestDto(int number, String title, String state, String htmlUrl, Instant createdAt, Instant mergedAt) {}
    public record CommitPointDto(LocalDate date, int commits) {}
}
