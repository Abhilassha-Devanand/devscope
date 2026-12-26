package com.devscope.service;

import com.devscope.dto.compare.CompareResponseDto;
import com.devscope.dto.compare.CompareResponseDto.ComparisonHistoryItemDto;
import com.devscope.dto.compare.CompareResponseDto.PublicDeveloperDto;
import com.devscope.entity.*;
import com.devscope.entity.enums.PlatformType;
import com.devscope.exception.ApiException;
import com.devscope.integration.ai.AiServiceClient;
import com.devscope.integration.github.GitHubApiClient;
import com.devscope.repository.*;
import com.devscope.security.TokenEncryptionService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
public class ComparisonService {

    private final UserRepository userRepository;
    private final UserProfileRepository userProfileRepository;
    private final UserSkillRepository userSkillRepository;
    private final ConnectedAccountRepository connectedAccountRepository;
    private final OAuthTokenRepository oAuthTokenRepository;
    private final GitHubRepositoryRepository repoRepository;
    private final CodingPlatformProfileRepository codingProfileRepository;
    private final CodingStatisticRepository codingStatisticRepository;
    private final SkillAssessmentRepository assessmentRepository;
    private final DeveloperComparisonRepository comparisonRepository;
    private final GitHubApiClient gitHubApiClient;
    private final TokenEncryptionService encryptionService;
    private final ProjectIntelligenceService projectIntelligenceService;
    private final AiServiceClient aiServiceClient;

    public ComparisonService(
        UserRepository userRepository,
        UserProfileRepository userProfileRepository,
        UserSkillRepository userSkillRepository,
        ConnectedAccountRepository connectedAccountRepository,
        OAuthTokenRepository oAuthTokenRepository,
        GitHubRepositoryRepository repoRepository,
        CodingPlatformProfileRepository codingProfileRepository,
        CodingStatisticRepository codingStatisticRepository,
        SkillAssessmentRepository assessmentRepository,
        DeveloperComparisonRepository comparisonRepository,
        GitHubApiClient gitHubApiClient,
        TokenEncryptionService encryptionService,
        ProjectIntelligenceService projectIntelligenceService,
        AiServiceClient aiServiceClient
    ) {
        this.userRepository = userRepository;
        this.userProfileRepository = userProfileRepository;
        this.userSkillRepository = userSkillRepository;
        this.connectedAccountRepository = connectedAccountRepository;
        this.oAuthTokenRepository = oAuthTokenRepository;
        this.repoRepository = repoRepository;
        this.codingProfileRepository = codingProfileRepository;
        this.codingStatisticRepository = codingStatisticRepository;
        this.assessmentRepository = assessmentRepository;
        this.comparisonRepository = comparisonRepository;
        this.gitHubApiClient = gitHubApiClient;
        this.encryptionService = encryptionService;
        this.projectIntelligenceService = projectIntelligenceService;
        this.aiServiceClient = aiServiceClient;
    }

    @Transactional
    @SuppressWarnings("unchecked")
    public CompareResponseDto compare(Long currentUserId, String targetType, String rawIdentifier) {
        String identifier = rawIdentifier.trim();
        User currentUser = userRepository.findById(currentUserId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "User not found."));

        Map<String, Object> mePayload = buildDevScopeUserSnapshot(currentUserId);
        Map<String, Object> peerPayload;

        if ("GITHUB".equalsIgnoreCase(targetType)) {
            peerPayload = buildGitHubPublicSnapshot(currentUserId, identifier);
        } else if ("DEVSCOPE".equalsIgnoreCase(targetType)) {
            User peerUser = userRepository.findByUsernameIgnoreCase(identifier)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND",
                    "DevScope user '" + identifier + "' was not found."));
            if (peerUser.getId().equals(currentUserId)) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "SELF_COMPARE", "Choose another developer to compare against.");
            }
            UserProfile peerProfile = userProfileRepository.findByUserId(peerUser.getId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "PROFILE_NOT_FOUND", "Profile not found."));
            if (!peerProfile.isPublic()) {
                throw new ApiException(HttpStatus.FORBIDDEN, "PROFILE_PRIVATE",
                    "This DevScope profile is private. Users must enable 'Allow public comparison' in their Profile settings.");
            }
            peerPayload = buildDevScopeUserSnapshot(peerUser.getId());
        } else {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_TARGET_TYPE", "Target type must be GITHUB or DEVSCOPE.");
        }

        Map<String, Object> aiAnalysis;
        try {
            aiAnalysis = aiServiceClient.postJson("/api/v1/compare", Map.of(
                "current_user", mePayload,
                "peer", peerPayload
            ));
        } catch (Exception ex) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "AI_SERVICE_UNAVAILABLE",
                "Python FastAPI AI service is unreachable on port 8001.");
        }

        String summary = aiAnalysis != null ? String.valueOf(aiAnalysis.getOrDefault("summary", "")) : "";

        Map<String, Object> snapshot = new LinkedHashMap<>();
        snapshot.put("currentUser", mePayload);
        snapshot.put("peer", peerPayload);
        snapshot.put("analysis", aiAnalysis);

        DeveloperComparison saved = new DeveloperComparison();
        saved.setUser(currentUser);
        saved.setComparedTargetType(targetType.toUpperCase());
        saved.setComparedIdentifier(identifier);
        saved.setComparisonSnapshot(snapshot);
        saved.setAiSummary(summary);
        saved = comparisonRepository.save(saved);

        return new CompareResponseDto(
            saved.getId(),
            saved.getComparedTargetType(),
            saved.getComparedIdentifier(),
            mePayload,
            peerPayload,
            aiAnalysis,
            saved.getCreatedAt()
        );
    }

    @Transactional(readOnly = true)
    public List<PublicDeveloperDto> listPublicUsers(Long currentUserId) {
        return userProfileRepository.findByIsPublicTrue().stream()
            .filter(p -> !p.getUser().getId().equals(currentUserId))
            .map(p -> new PublicDeveloperDto(
                p.getUser().getUsername(),
                p.getFullName(),
                p.getTargetRole(),
                p.getGithubUsername()
            ))
            .toList();
    }

    @Transactional(readOnly = true)
    public List<ComparisonHistoryItemDto> getHistory(Long currentUserId) {
        return comparisonRepository.findTop15ByUserIdOrderByCreatedAtDesc(currentUserId).stream()
            .map(c -> new ComparisonHistoryItemDto(
                c.getId(), c.getComparedTargetType(), c.getComparedIdentifier(), c.getAiSummary(), c.getCreatedAt()
            ))
            .toList();
    }

    @Transactional(readOnly = true)
    @SuppressWarnings("unchecked")
    public CompareResponseDto getSavedComparison(Long currentUserId, Long comparisonId) {
        DeveloperComparison c = comparisonRepository.findByIdAndUserId(comparisonId, currentUserId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "COMPARISON_NOT_FOUND", "Comparison not found."));
        Map<String, Object> snap = c.getComparisonSnapshot() != null ? c.getComparisonSnapshot() : Map.of();
        return new CompareResponseDto(
            c.getId(),
            c.getComparedTargetType(),
            c.getComparedIdentifier(),
            (Map<String, Object>) snap.getOrDefault("currentUser", Map.of()),
            (Map<String, Object>) snap.getOrDefault("peer", Map.of()),
            (Map<String, Object>) snap.getOrDefault("analysis", Map.of()),
            c.getCreatedAt()
        );
    }

    @Transactional
    public void deleteComparison(Long currentUserId, Long comparisonId) {
        DeveloperComparison c = comparisonRepository.findByIdAndUserId(comparisonId, currentUserId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "COMPARISON_NOT_FOUND", "Comparison not found."));
        comparisonRepository.delete(c);
    }

    private Map<String, Object> buildDevScopeUserSnapshot(Long userId) {
        User user = userRepository.findById(userId).orElseThrow();
        UserProfile profile = userProfileRepository.findByUserId(userId).orElse(null);

        List<GitHubRepository> repos = repoRepository.findByUserIdOrderByRepoUpdatedAtDesc(userId);
        int nonFork = 0;
        int stars = 0;
        int forks = 0;
        int strongDocs = 0;
        Set<String> langs = new LinkedHashSet<>();
        Set<String> techs = new LinkedHashSet<>();

        for (GitHubRepository r : repos) {
            if (!r.isFork()) nonFork++;
            stars += r.getStarsCount();
            forks += r.getForksCount();
            if (r.getPrimaryLanguage() != null && !r.getPrimaryLanguage().isBlank()) langs.add(r.getPrimaryLanguage());
            Map<String, Object> stack = r.getDetectedStack() != null ? r.getDetectedStack() : Map.of();
            if ("STRONG".equals(stack.get("documentationQuality"))) strongDocs++;
            if (stack.get("languages") instanceof List<?> l) l.forEach(x -> langs.add(String.valueOf(x)));
            if (stack.get("technologies") instanceof List<?> t) t.forEach(x -> techs.add(String.valueOf(x)));
        }

        List<CodingPlatformProfile> cps = codingProfileRepository.findByUserId(userId);
        int solved = 0;
        Integer highestRating = null;
        for (CodingPlatformProfile cp : cps) {
            var stat = codingStatisticRepository.findTopByCodingProfileIdOrderBySnapshotDateDesc(cp.getId());
            if (stat.isPresent()) solved += stat.get().getTotalSolved();
            if (cp.getCurrentRating() != null && (cp.getPlatform() == PlatformType.CODEFORCES || cp.getPlatform() == PlatformType.LEETCODE)) {
                if (highestRating == null || cp.getCurrentRating() > highestRating) highestRating = cp.getCurrentRating();
            }
        }

        List<SkillAssessment> assessments = assessmentRepository.findByUserIdOrderByAssessedAtDesc(userId);
        Double readiness = assessments.stream()
            .filter(a -> a.getEstimatedScore() != null)
            .mapToDouble(a -> a.getEstimatedScore().doubleValue())
            .average()
            .orElse(Double.NaN);

        int declaredSkills = (int) userSkillRepository.countByUserId(userId);

        Map<String, Object> m = new LinkedHashMap<>();
        m.put("label", "@" + user.getUsername());
        m.put("source", "DEVSCOPE");
        m.put("target_role", profile != null ? profile.getTargetRole() : "Software Engineer");
        m.put("repo_count", repos.size());
        m.put("non_fork_repos", nonFork);
        m.put("stars_total", stars);
        m.put("forks_total", forks);
        m.put("languages", new ArrayList<>(langs));
        m.put("technologies", new ArrayList<>(techs));
        m.put("strong_docs_count", strongDocs);
        m.put("coding_available", !cps.isEmpty());
        m.put("problems_solved", solved);
        m.put("highest_rating", highestRating);
        m.put("role_readiness_score", Double.isNaN(readiness) ? null : Math.round(readiness * 10.0) / 10.0);
        m.put("declared_skills_count", declaredSkills);
        return m;
    }

    private Map<String, Object> buildGitHubPublicSnapshot(Long currentUserId, String username) {
        GitHubApiClient.GitHubUserInfo info = gitHubApiClient.fetchPublicUser(username);
        List<GitHubApiClient.RepoData> repos = gitHubApiClient.fetchRepositories(info.login(), null);

        int nonFork = 0;
        int stars = 0;
        int forks = 0;
        int strongDocs = 0;
        Set<String> langs = new LinkedHashSet<>();
        Set<String> techs = new LinkedHashSet<>();

        for (GitHubApiClient.RepoData rd : repos) {
            if (!rd.isFork()) nonFork++;
            stars += rd.starsCount();
            forks += rd.forksCount();
            if (rd.primaryLanguage() != null && !rd.primaryLanguage().isBlank()) langs.add(rd.primaryLanguage());

            Map<String, Object> intel = projectIntelligenceService.analyze(
                rd.name(), rd.description(), rd.primaryLanguage(),
                rd.primaryLanguage() != null ? Map.of(rd.primaryLanguage(), 1L) : Map.of(),
                List.of(), rd.topics(), null, false
            );
            if ("STRONG".equals(intel.get("documentationQuality"))) strongDocs++;
            if (intel.get("technologies") instanceof List<?> tl) tl.forEach(x -> techs.add(String.valueOf(x)));
        }

        // Note: lightweight lookup uses only 2 API calls (user + repos); userToken is intentionally not misused on private peer repos.
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("label", "@" + info.login());
        m.put("source", "GITHUB_PUBLIC");
        m.put("target_role", null);
        m.put("repo_count", repos.size());
        m.put("non_fork_repos", nonFork);
        m.put("stars_total", stars);
        m.put("forks_total", forks);
        m.put("languages", new ArrayList<>(langs));
        m.put("technologies", new ArrayList<>(techs));
        m.put("strong_docs_count", strongDocs);
        m.put("coding_available", false);
        m.put("problems_solved", 0);
        m.put("highest_rating", null);
        m.put("role_readiness_score", null);
        m.put("declared_skills_count", 0);
        return m;
    }
}
