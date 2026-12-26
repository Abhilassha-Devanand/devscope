package com.devscope.dto.github;

import java.time.Instant;
import java.util.List;
import java.util.Map;

public record GitHubRepositoryDto(
    Long id,
    Long externalRepoId,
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
    List<String> technologies,
    String documentationQuality,
    Map<String, Object> projectIntelligence,
    Instant repoUpdatedAt
) {}
