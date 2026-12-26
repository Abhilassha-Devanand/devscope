package com.devscope.service;

import com.devscope.dto.dashboard.DashboardSummaryResponse;
import com.devscope.dto.dashboard.SyncLogDto;
import com.devscope.dto.profile.ConnectedAccountDto;
import com.devscope.entity.CommitStatistic;
import com.devscope.entity.GitHubRepository;
import com.devscope.entity.User;
import com.devscope.entity.UserProfile;
import com.devscope.entity.UserSkill;
import com.devscope.entity.enums.ConnectionStatus;
import com.devscope.entity.enums.PlatformType;
import com.devscope.exception.ApiException;
import com.devscope.integration.ai.AiServiceClient;
import com.devscope.mapper.ProfileMapper;
import com.devscope.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class DashboardService {

    private final UserRepository userRepository;
    private final UserProfileRepository userProfileRepository;
    private final UserSkillRepository userSkillRepository;
    private final ConnectedAccountRepository connectedAccountRepository;
    private final SyncHistoryRepository syncHistoryRepository;
    private final GitHubRepositoryRepository gitHubRepositoryRepository;
    private final CommitStatisticRepository commitStatisticRepository;
    private final CodingPlatformProfileRepository codingPlatformProfileRepository;
    private final CodingStatisticRepository codingStatisticRepository;
    private final AiServiceClient aiServiceClient;

    public DashboardService(
        UserRepository userRepository,
        UserProfileRepository userProfileRepository,
        UserSkillRepository userSkillRepository,
        ConnectedAccountRepository connectedAccountRepository,
        SyncHistoryRepository syncHistoryRepository,
        GitHubRepositoryRepository gitHubRepositoryRepository,
        CommitStatisticRepository commitStatisticRepository,
        CodingPlatformProfileRepository codingPlatformProfileRepository,
        CodingStatisticRepository codingStatisticRepository,
        AiServiceClient aiServiceClient
    ) {
        this.userRepository = userRepository;
        this.userProfileRepository = userProfileRepository;
        this.userSkillRepository = userSkillRepository;
        this.connectedAccountRepository = connectedAccountRepository;
        this.syncHistoryRepository = syncHistoryRepository;
        this.gitHubRepositoryRepository = gitHubRepositoryRepository;
        this.commitStatisticRepository = commitStatisticRepository;
        this.codingPlatformProfileRepository = codingPlatformProfileRepository;
        this.codingStatisticRepository = codingStatisticRepository;
        this.aiServiceClient = aiServiceClient;
    }

    @Transactional(readOnly = true)
    public DashboardSummaryResponse getSummary(Long userId) {
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "User not found."));
        UserProfile profile = userProfileRepository.findByUserId(userId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "PROFILE_NOT_FOUND", "Profile not found."));

        List<UserSkill> userSkills = userSkillRepository.findByUserIdOrderByCreatedAtDesc(userId);
        List<ConnectedAccountDto> accounts = connectedAccountRepository.findByUserId(userId)
            .stream().map(ProfileMapper::toConnectedAccountDto).toList();

        int connectedCount = (int) connectedAccountRepository.findByUserId(userId).stream()
            .filter(a -> a.getConnectionStatus() == ConnectionStatus.CONNECTED)
            .count();

        Map<String, Integer> skillsByCategory = new LinkedHashMap<>();
        for (UserSkill us : userSkills) {
            String cat = us.getSkill().getCategory();
            skillsByCategory.merge(cat, 1, Integer::sum);
        }

        List<SyncLogDto> recentSyncs = syncHistoryRepository.findTop10ByUserIdOrderByStartedAtDesc(userId)
            .stream()
            .map(s -> new SyncLogDto(
                s.getId(), s.getSource(), s.getStatus(),
                s.getRecordsProcessed(), s.getMessage(),
                s.getStartedAt(), s.getCompletedAt()
            )).toList();

        AiServiceClient.AiHealthStatus aiStatus = aiServiceClient.checkHealth();

        List<GitHubRepository> repos = gitHubRepositoryRepository.findByUserIdOrderByRepoUpdatedAtDesc(userId);
        int repoCount = repos.size();
        int totalStars = repos.stream().mapToInt(GitHubRepository::getStarsCount).sum();
        int commits30d = commitStatisticRepository
            .findByRepositoryUserIdAndStatDateGreaterThanEqual(userId, LocalDate.now(ZoneOffset.UTC).minusDays(29))
            .stream().mapToInt(CommitStatistic::getCommitCount).sum();
        boolean githubAvailable = repoCount > 0 || accounts.stream()
            .anyMatch(a -> PlatformType.GITHUB.name().equals(a.platform()) && "CONNECTED".equals(a.connectionStatus()));

        int totalSolved = 0;
        Integer highestRating = null;
        var codingProfiles = codingPlatformProfileRepository.findByUserId(userId);
        for (var cp : codingProfiles) {
            var statOpt = codingStatisticRepository.findTopByCodingProfileIdOrderBySnapshotDateDesc(cp.getId());
            if (statOpt.isPresent()) {
                totalSolved += statOpt.get().getTotalSolved();
            }
            if (cp.getCurrentRating() != null && (cp.getPlatform() == PlatformType.CODEFORCES || cp.getPlatform() == PlatformType.LEETCODE)) {
                if (highestRating == null || cp.getCurrentRating() > highestRating) {
                    highestRating = cp.getCurrentRating();
                }
            }
        }
        boolean codingAvailable = !codingProfiles.isEmpty();

        int completeness = computeCompleteness(profile, userSkills.size());

        List<String> notices = new ArrayList<>();
        if (!githubAvailable) {
            notices.add("Connect your GitHub username or token under GitHub Analytics to pull live repositories, languages, PRs, and Project Intelligence.");
        }
        if (!codingAvailable) {
            notices.add("Connect Codeforces or LeetCode under Coding Platforms to pull live problem counts, ratings, and topic breakdowns.");
        }
        if (!aiStatus.online()) {
            notices.add("Python FastAPI AI microservice is currently unreachable at its configured URL.");
        }

        return new DashboardSummaryResponse(
            user.getUsername(),
            profile.getFullName(),
            profile.getTargetRole(),
            completeness,
            userSkills.size(),
            connectedCount,
            profile.getLastSyncedAt(),
            githubAvailable,
            codingAvailable,
            aiStatus.online(),
            aiStatus.provider(),
            repoCount,
            totalStars,
            commits30d,
            totalSolved,
            highestRating,
            skillsByCategory,
            accounts,
            recentSyncs,
            notices
        );
    }

    private int computeCompleteness(UserProfile profile, int skillCount) {
        int score = 20; // account created
        if (profile.getFullName() != null && !profile.getFullName().isBlank()) score += 10;
        if (profile.getBio() != null && !profile.getBio().isBlank()) score += 15;
        if (profile.getLocation() != null && !profile.getLocation().isBlank()) score += 5;
        if (profile.getTargetRole() != null && !profile.getTargetRole().isBlank()) score += 10;
        if (profile.getGithubUsername() != null && !profile.getGithubUsername().isBlank()) score += 15;
        if (profile.getLeetcodeUsername() != null || profile.getCodeforcesHandle() != null) score += 10;
        if (skillCount >= 3) score += 15;
        else if (skillCount > 0) score += 8;
        return Math.min(score, 100);
    }
}
