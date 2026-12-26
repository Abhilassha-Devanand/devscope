package com.devscope.service;

import com.devscope.dto.github.*;
import com.devscope.entity.*;
import com.devscope.entity.enums.ConnectionStatus;
import com.devscope.entity.enums.PlatformType;
import com.devscope.exception.ApiException;
import com.devscope.integration.github.GitHubApiClient;
import com.devscope.repository.*;
import com.devscope.security.TokenEncryptionService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class GitHubService {

    private static final Logger log = LoggerFactory.getLogger(GitHubService.class);

    private record OAuthStateEntry(Long userId, Instant expiresAt) {}

    private final Map<String, OAuthStateEntry> oauthStates = new ConcurrentHashMap<>();
    private final SecureRandom secureRandom = new SecureRandom();

    private final UserRepository userRepository;
    private final UserProfileRepository userProfileRepository;
    private final ConnectedAccountRepository connectedAccountRepository;
    private final OAuthTokenRepository oAuthTokenRepository;
    private final GitHubRepositoryRepository repoRepository;
    private final RepositoryLanguageRepository languageRepository;
    private final CommitStatisticRepository commitStatRepository;
    private final PullRequestRepository pullRequestRepository;
    private final SyncHistoryRepository syncHistoryRepository;
    private final GitHubApiClient gitHubApiClient;
    private final TokenEncryptionService encryptionService;
    private final ProjectIntelligenceService projectIntelligenceService;
    private final int maxDeepSyncRepos;
    private final String frontendCallbackUrl;

    public GitHubService(
        UserRepository userRepository,
        UserProfileRepository userProfileRepository,
        ConnectedAccountRepository connectedAccountRepository,
        OAuthTokenRepository oAuthTokenRepository,
        GitHubRepositoryRepository repoRepository,
        RepositoryLanguageRepository languageRepository,
        CommitStatisticRepository commitStatRepository,
        PullRequestRepository pullRequestRepository,
        SyncHistoryRepository syncHistoryRepository,
        GitHubApiClient gitHubApiClient,
        TokenEncryptionService encryptionService,
        ProjectIntelligenceService projectIntelligenceService,
        @Value("${app.github.max-deep-sync-repos:12}") int maxDeepSyncRepos,
        @Value("${app.github.frontend-callback-url:http://localhost:5173/github}") String frontendCallbackUrl
    ) {
        this.userRepository = userRepository;
        this.userProfileRepository = userProfileRepository;
        this.connectedAccountRepository = connectedAccountRepository;
        this.oAuthTokenRepository = oAuthTokenRepository;
        this.repoRepository = repoRepository;
        this.languageRepository = languageRepository;
        this.commitStatRepository = commitStatRepository;
        this.pullRequestRepository = pullRequestRepository;
        this.syncHistoryRepository = syncHistoryRepository;
        this.gitHubApiClient = gitHubApiClient;
        this.encryptionService = encryptionService;
        this.projectIntelligenceService = projectIntelligenceService;
        this.maxDeepSyncRepos = maxDeepSyncRepos;
        this.frontendCallbackUrl = frontendCallbackUrl;
    }

    @Transactional(readOnly = true)
    public GitHubStatusDto getStatus(Long userId) {
        ConnectedAccount acc = connectedAccountRepository.findByUserIdAndPlatform(userId, PlatformType.GITHUB).orElse(null);
        OAuthToken storedToken = acc != null ? oAuthTokenRepository.findByConnectedAccountId(acc.getId()).orElse(null) : null;
        int repoCount = (int) repoRepository.countByUserId(userId);

        if (acc == null) {
            return new GitHubStatusDto(
                ConnectionStatus.NOT_CONNECTED.name(),
                null,
                null,
                "NONE",
                gitHubApiClient.isOAuthConfigured(),
                repoCount,
                null,
                null
            );
        }

        String authMode = "NONE";
        if (storedToken != null) {
            authMode = "pat".equalsIgnoreCase(storedToken.getTokenType()) ? "TOKEN" : "OAUTH";
        } else if (acc.getConnectionStatus() == ConnectionStatus.CONNECTED || acc.getConnectionStatus() == ConnectionStatus.PARTIAL_DATA) {
            authMode = "PUBLIC_USERNAME";
        }

        return new GitHubStatusDto(
            acc.getConnectionStatus().name(),
            acc.getUsername(),
            acc.getProfileUrl(),
            authMode,
            gitHubApiClient.isOAuthConfigured(),
            repoCount,
            acc.getLastSyncedAt(),
            acc.getLastError()
        );
    }

    public GitHubOAuthUrlResponse initiateOAuth(Long userId) {
        if (!gitHubApiClient.isOAuthConfigured()) {
            return new GitHubOAuthUrlResponse(
                false,
                null,
                "GitHub OAuth App credentials (GITHUB_CLIENT_ID / GITHUB_CLIENT_SECRET) are not configured on the backend. You can connect any public GitHub username immediately below."
            );
        }
        cleanupExpiredStates();
        byte[] bytes = new byte[24];
        secureRandom.nextBytes(bytes);
        String state = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        oauthStates.put(state, new OAuthStateEntry(userId, Instant.now().plusSeconds(600)));
        return new GitHubOAuthUrlResponse(true, gitHubApiClient.buildAuthorizationUrl(state), "Redirect user to GitHub authorization URL.");
    }

    @Transactional
    public String handleOAuthCallback(String code, String state) {
        OAuthStateEntry entry = oauthStates.remove(state);
        if (entry == null || entry.expiresAt().isBefore(Instant.now())) {
            return frontendCallbackUrl + "?error=invalid_state";
        }
        try {
            GitHubApiClient.OAuthTokenResult tokenResult = gitHubApiClient.exchangeCodeForToken(code);
            GitHubApiClient.GitHubUserInfo ghUser = gitHubApiClient.fetchAuthenticatedUser(tokenResult.accessToken());

            User user = userRepository.findById(entry.userId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "User not found."));

            ConnectedAccount acc = getOrCreateGitHubAccount(user);
            acc.setExternalId(String.valueOf(ghUser.id()));
            acc.setUsername(ghUser.login());
            acc.setProfileUrl(ghUser.htmlUrl());
            acc.setConnectionStatus(ConnectionStatus.CONNECTED);
            acc.setLastError(null);
            acc = connectedAccountRepository.save(acc);

            OAuthToken oauthToken = oAuthTokenRepository.findByConnectedAccountId(acc.getId()).orElseGet(OAuthToken::new);
            oauthToken.setConnectedAccount(acc);
            oauthToken.setEncryptedAccessToken(encryptionService.encrypt(tokenResult.accessToken()));
            oauthToken.setTokenType(tokenResult.tokenType());
            oauthToken.setScopes(tokenResult.scopes());
            oAuthTokenRepository.save(oauthToken);

            updateProfileGitHubUsername(user.getId(), ghUser.login());
            syncInternal(user, acc, ghUser.login(), tokenResult.accessToken());
            return frontendCallbackUrl + "?connected=true&mode=oauth";
        } catch (Exception ex) {
            log.warn("GitHub OAuth callback failed: {}", ex.getMessage());
            return frontendCallbackUrl + "?error=oauth_failed";
        }
    }

    @Transactional
    public GitHubAnalyticsResponse connectWithToken(Long userId, String rawToken) {
        String token = rawToken.trim();
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "User not found."));

        // Validate token against GitHub /user first (never logged or returned)
        GitHubApiClient.GitHubUserInfo ghUser = gitHubApiClient.fetchAuthenticatedUser(token);

        ConnectedAccount acc = getOrCreateGitHubAccount(user);
        if (acc.getUsername() != null && !acc.getUsername().equalsIgnoreCase(ghUser.login())) {
            deleteUserRepositories(userId);
        }
        acc.setExternalId(String.valueOf(ghUser.id()));
        acc.setUsername(ghUser.login());
        acc.setProfileUrl(ghUser.htmlUrl());
        acc.setConnectionStatus(ConnectionStatus.CONNECTED);
        acc.setLastError(null);
        acc = connectedAccountRepository.save(acc);

        OAuthToken stored = oAuthTokenRepository.findByConnectedAccountId(acc.getId()).orElseGet(OAuthToken::new);
        stored.setConnectedAccount(acc);
        stored.setEncryptedAccessToken(encryptionService.encrypt(token));
        stored.setTokenType("pat");
        stored.setScopes("user-provided-token");
        oAuthTokenRepository.save(stored);

        updateProfileGitHubUsername(userId, ghUser.login());
        syncInternal(user, acc, ghUser.login(), token);
        return getAnalytics(userId);
    }

    @Transactional
    public GitHubAnalyticsResponse connectPublicUsername(Long userId, String rawUsername) {
        String username = rawUsername.trim();
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "User not found."));

        GitHubApiClient.GitHubUserInfo ghUser = gitHubApiClient.fetchPublicUser(username);

        ConnectedAccount acc = getOrCreateGitHubAccount(user);
        // If switching username from an OAuth account, clear old OAuth token so data stays accurate
        if (acc.getUsername() != null && !acc.getUsername().equalsIgnoreCase(ghUser.login())) {
            oAuthTokenRepository.deleteByConnectedAccountId(acc.getId());
            deleteUserRepositories(userId);
        }
        acc.setExternalId(String.valueOf(ghUser.id()));
        acc.setUsername(ghUser.login());
        acc.setProfileUrl(ghUser.htmlUrl());
        acc.setConnectionStatus(ConnectionStatus.CONNECTED);
        acc.setLastError(null);
        acc = connectedAccountRepository.save(acc);

        updateProfileGitHubUsername(userId, ghUser.login());
        syncInternal(user, acc, ghUser.login(), null);
        return getAnalytics(userId);
    }

    @Transactional
    public GitHubAnalyticsResponse sync(Long userId) {
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "User not found."));
        ConnectedAccount acc = connectedAccountRepository.findByUserIdAndPlatform(userId, PlatformType.GITHUB)
            .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "GITHUB_NOT_CONNECTED", "Connect a GitHub account or username first."));

        if (acc.getUsername() == null || acc.getUsername().isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "GITHUB_NOT_CONNECTED", "No GitHub username is connected yet.");
        }

        String decryptedOAuthToken = oAuthTokenRepository.findByConnectedAccountId(acc.getId())
            .map(t -> encryptionService.decrypt(t.getEncryptedAccessToken()))
            .orElse(null);

        syncInternal(user, acc, acc.getUsername(), decryptedOAuthToken);
        return getAnalytics(userId);
    }

    @Transactional
    public void disconnect(Long userId) {
        ConnectedAccount acc = connectedAccountRepository.findByUserIdAndPlatform(userId, PlatformType.GITHUB).orElse(null);
        if (acc != null) {
            oAuthTokenRepository.deleteByConnectedAccountId(acc.getId());
            acc.setConnectionStatus(ConnectionStatus.NOT_CONNECTED);
            acc.setLastError(null);
            acc.setExternalId(null);
            connectedAccountRepository.save(acc);
        }
        deleteUserRepositories(userId);
    }

    private void deleteUserRepositories(Long userId) {
        List<GitHubRepository> repos = repoRepository.findByUserIdOrderByRepoUpdatedAtDesc(userId);
        for (GitHubRepository r : repos) {
            languageRepository.deleteByRepositoryId(r.getId());
            commitStatRepository.deleteByRepositoryId(r.getId());
            pullRequestRepository.deleteByRepositoryId(r.getId());
        }
        languageRepository.flush();
        commitStatRepository.flush();
        pullRequestRepository.flush();
        repoRepository.deleteAll(repos);
        repoRepository.flush();
    }

    private void syncInternal(User user, ConnectedAccount acc, String username, String oauthToken) {
        SyncHistory syncLog = new SyncHistory();
        syncLog.setUser(user);
        syncLog.setSource(oauthToken != null ? "GITHUB_OAUTH" : "GITHUB_PUBLIC");
        boolean partialWarning = false;

        try {
            List<GitHubApiClient.RepoData> fetchedRepos = gitHubApiClient.fetchRepositories(username, oauthToken);

            // Track synced external IDs to remove stale deleted repos
            Set<Long> activeIds = new HashSet<>();
            int processed = 0;

            for (int i = 0; i < fetchedRepos.size(); i++) {
                GitHubApiClient.RepoData rd = fetchedRepos.get(i);
                activeIds.add(rd.externalId());

                GitHubRepository entity = repoRepository.findByUserIdAndExternalRepoId(user.getId(), rd.externalId())
                    .orElseGet(GitHubRepository::new);
                entity.setUser(user);
                entity.setExternalRepoId(rd.externalId());
                entity.setName(rd.name());
                entity.setFullName(rd.fullName());
                entity.setDescription(rd.description());
                entity.setPrimaryLanguage(rd.primaryLanguage());
                entity.setHtmlUrl(rd.htmlUrl());
                entity.setPrivate(rd.isPrivate());
                entity.setFork(rd.isFork());
                entity.setDefaultBranch(rd.defaultBranch());
                entity.setStarsCount(rd.starsCount());
                entity.setForksCount(rd.forksCount());
                entity.setOpenIssuesCount(rd.openIssuesCount());
                entity.setRepoUpdatedAt(rd.updatedAt());

                entity = repoRepository.save(entity);

                // Rate-limit-aware sync:
                // When authenticated (OAuth, PAT, or server GITHUB_PUBLIC_API_TOKEN), run deep sync on top repos.
                // When unauthenticated (60 req/hr shared IP limit), use lightweight 2-call metadata sync so users don't hit 403/429.
                boolean canDeepSync = (oauthToken != null && !oauthToken.isBlank()) || gitHubApiClient.hasFallbackPublicToken();
                boolean deepSync = canDeepSync && (i < maxDeepSyncRepos) && !rd.isFork();
                Map<String, Long> languages = Map.of();
                List<String> rootFiles = List.of();
                String readmeExcerpt = entity.getReadmeExcerpt();
                boolean hasPrs = false;

                if (deepSync) {
                    try {
                        languages = gitHubApiClient.fetchLanguages(rd.fullName(), oauthToken);
                        saveLanguages(entity, languages);

                        List<GitHubApiClient.CommitSummary> commits = gitHubApiClient.fetchRecentCommits(rd.fullName(), oauthToken);
                        entity.setCommitCount(commits.size());
                        saveCommitStats(entity, commits);

                        List<GitHubApiClient.PullRequestData> prs = gitHubApiClient.fetchPullRequests(rd.fullName(), oauthToken);
                        hasPrs = !prs.isEmpty();
                        savePullRequests(entity, prs);

                        rootFiles = gitHubApiClient.fetchRootFiles(rd.fullName(), oauthToken);
                        readmeExcerpt = gitHubApiClient.fetchReadmeExcerpt(rd.fullName(), oauthToken);
                        entity.setReadmeExcerpt(readmeExcerpt);
                    } catch (ApiException ex) {
                        if ("GITHUB_RATE_LIMITED".equals(ex.getCode())) {
                            partialWarning = true;
                        }
                    }
                } else {
                    // For remaining repos or forks, ensure primary language is at least tracked minimally if no detailed bytes exist
                    if (languageRepository.findByRepositoryIdOrderByByteCountDesc(entity.getId()).isEmpty()
                        && rd.primaryLanguage() != null && !rd.primaryLanguage().isBlank()) {
                        languages = Map.of(rd.primaryLanguage(), 0L);
                    }
                }

                Map<String, Object> intelligence = projectIntelligenceService.analyze(
                    rd.name(), rd.description(), rd.primaryLanguage(),
                    languages, rootFiles, rd.topics(), readmeExcerpt, hasPrs
                );
                entity.setDetectedStack(intelligence);
                repoRepository.save(entity);
                processed++;
            }

            // Clean up repositories removed on GitHub
            for (GitHubRepository existing : repoRepository.findByUserIdOrderByRepoUpdatedAtDesc(user.getId())) {
                if (!activeIds.contains(existing.getExternalRepoId())) {
                    languageRepository.deleteByRepositoryId(existing.getId());
                    commitStatRepository.deleteByRepositoryId(existing.getId());
                    pullRequestRepository.deleteByRepositoryId(existing.getId());
                    repoRepository.delete(existing);
                }
            }

            Instant now = Instant.now();
            acc.setConnectionStatus(partialWarning ? ConnectionStatus.PARTIAL_DATA : ConnectionStatus.CONNECTED);
            acc.setLastSyncedAt(now);
            acc.setLastError(partialWarning ? "Partial sync: GitHub API rate limit reached during deep repository analysis." : null);
            connectedAccountRepository.save(acc);

            userProfileRepository.findByUserId(user.getId()).ifPresent(p -> {
                p.setLastSyncedAt(now);
                userProfileRepository.save(p);
            });

            syncLog.setStatus(partialWarning ? "PARTIAL_DATA" : "SUCCESS");
            syncLog.setRecordsProcessed(processed);
            syncLog.setMessage(String.format("Synced %d GitHub repositories (deep analysis on top %d non-fork repos).",
                processed, Math.min(processed, maxDeepSyncRepos)));
            syncLog.setCompletedAt(now);
            syncHistoryRepository.save(syncLog);
        } catch (ApiException ex) {
            acc.setConnectionStatus(ConnectionStatus.SYNC_FAILED);
            acc.setLastError(ex.getMessage());
            connectedAccountRepository.save(acc);

            syncLog.setStatus("FAILED");
            syncLog.setRecordsProcessed(0);
            syncLog.setMessage(ex.getMessage());
            syncLog.setCompletedAt(Instant.now());
            syncHistoryRepository.save(syncLog);
            throw ex;
        }
    }

    @Transactional(readOnly = true)
    public GitHubAnalyticsResponse getAnalytics(Long userId) {
        GitHubStatusDto status = getStatus(userId);
        List<GitHubRepository> repos = repoRepository.findByUserIdOrderByRepoUpdatedAtDesc(userId);

        int publicRepos = 0;
        int privateRepos = 0;
        int totalStars = 0;
        int totalForks = 0;
        int openIssues = 0;
        int totalCommits = 0;
        Set<String> techSet = new LinkedHashSet<>();

        for (GitHubRepository r : repos) {
            if (r.isPrivate()) privateRepos++;
            else publicRepos++;
            totalStars += r.getStarsCount();
            totalForks += r.getForksCount();
            openIssues += r.getOpenIssuesCount();
            totalCommits += r.getCommitCount();
            techSet.addAll(extractStringList(r.getDetectedStack(), "technologies"));
        }

        // Aggregate languages across repos
        Map<String, Long> langBytes = new HashMap<>();
        for (RepositoryLanguage rl : languageRepository.findByRepositoryUserId(userId)) {
            langBytes.merge(rl.getLanguageName(), rl.getByteCount(), Long::sum);
        }
        long grandTotalBytes = langBytes.values().stream().mapToLong(Long::longValue).sum();
        List<LanguageShareDto> languageDistribution = langBytes.entrySet().stream()
            .sorted((a, b) -> Long.compare(b.getValue(), a.getValue()))
            .limit(10)
            .map(e -> {
                BigDecimal pct = grandTotalBytes > 0
                    ? BigDecimal.valueOf(e.getValue() * 100.0 / grandTotalBytes).setScale(2, RoundingMode.HALF_UP)
                    : BigDecimal.ZERO;
                return new LanguageShareDto(e.getKey(), e.getValue(), pct);
            })
            .toList();

        // Fallback count by primary language when byte counts aren't synced yet
        if (languageDistribution.isEmpty() && !repos.isEmpty()) {
            Map<String, Long> primaryCounts = new HashMap<>();
            for (GitHubRepository r : repos) {
                if (r.getPrimaryLanguage() != null && !r.getPrimaryLanguage().isBlank()) {
                    primaryCounts.merge(r.getPrimaryLanguage(), 1L, Long::sum);
                }
            }
            long totalWithLang = primaryCounts.values().stream().mapToLong(Long::longValue).sum();
            languageDistribution = primaryCounts.entrySet().stream()
                .sorted((a, b) -> Long.compare(b.getValue(), a.getValue()))
                .limit(10)
                .map(e -> new LanguageShareDto(
                    e.getKey(),
                    0L,
                    totalWithLang > 0
                        ? BigDecimal.valueOf(e.getValue() * 100.0 / totalWithLang).setScale(2, RoundingMode.HALF_UP)
                        : BigDecimal.ZERO
                ))
                .toList();
        }

        // Commit activity last 30 days & 7 days
        LocalDate today = LocalDate.now(ZoneOffset.UTC);
        LocalDate minus29 = today.minusDays(29);
        LocalDate minus6 = today.minusDays(6);

        List<CommitStatistic> stats = commitStatRepository.findByRepositoryUserIdAndStatDateGreaterThanEqual(userId, minus29);
        Map<LocalDate, Integer> byDay = new LinkedHashMap<>();
        for (int i = 0; i < 30; i++) {
            byDay.put(minus29.plusDays(i), 0);
        }
        int commits7 = 0;
        int commits30 = 0;
        for (CommitStatistic cs : stats) {
            byDay.merge(cs.getStatDate(), cs.getCommitCount(), Integer::sum);
            commits30 += cs.getCommitCount();
            if (!cs.getStatDate().isBefore(minus6)) {
                commits7 += cs.getCommitCount();
            }
        }
        List<GitHubAnalyticsResponse.CommitActivityPoint> commitActivity = byDay.entrySet().stream()
            .map(e -> new GitHubAnalyticsResponse.CommitActivityPoint(e.getKey().toString(), e.getValue()))
            .toList();

        List<PullRequest> prs = pullRequestRepository.findByRepositoryUserId(userId);
        int mergedPrs = (int) prs.stream().filter(p -> "merged".equalsIgnoreCase(p.getState())).count();

        List<GitHubRepositoryDto> repoDtos = repos.stream().map(this::toRepoDto).toList();

        List<String> notices = new ArrayList<>();
        if ("PUBLIC_USERNAME".equals(status.authMode())) {
            notices.add("Connected via public GitHub username: to stay within GitHub's 60 req/hr unauthenticated limit, initial sync uses lightweight repository metadata. Connect a read-only Personal Access Token or GitHub OAuth for 5,000 req/hr, deep commit/PR/README inspection, and private repositories.");
        }
        if (repos.size() > maxDeepSyncRepos) {
            notices.add("Deep language/commit/PR/README inspection covers the top " + maxDeepSyncRepos
                + " most recently updated non-fork repositories to respect GitHub API rate limits.");
        }
        notices.add("Commit counts reflect up to the latest 100 commits per analyzed repository and are NOT treated as proficiency scores.");

        return new GitHubAnalyticsResponse(
            status,
            repos.size(),
            publicRepos,
            privateRepos,
            totalCommits,
            commits7,
            commits30,
            prs.size(),
            mergedPrs,
            openIssues,
            totalStars,
            totalForks,
            languageDistribution,
            commitActivity,
            repoDtos,
            new ArrayList<>(techSet),
            notices,
            status.lastSyncedAt()
        );
    }

    @Transactional(readOnly = true)
    public List<GitHubRepositoryDto> getRepositories(Long userId, String search, String language) {
        List<GitHubRepository> repos = repoRepository.findByUserIdOrderByRepoUpdatedAtDesc(userId);
        return repos.stream()
            .filter(r -> {
                if (search != null && !search.isBlank()) {
                    String q = search.toLowerCase();
                    boolean matchName = r.getName().toLowerCase().contains(q);
                    boolean matchDesc = r.getDescription() != null && r.getDescription().toLowerCase().contains(q);
                    if (!matchName && !matchDesc) return false;
                }
                if (language != null && !language.isBlank() && !language.equalsIgnoreCase("ALL")) {
                    if (r.getPrimaryLanguage() == null || !r.getPrimaryLanguage().equalsIgnoreCase(language)) {
                        return false;
                    }
                }
                return true;
            })
            .map(this::toRepoDto)
            .toList();
    }

    @Transactional(readOnly = true)
    public GitHubRepositoryDetailDto getRepositoryDetail(Long userId, Long repoId) {
        GitHubRepository r = repoRepository.findByIdAndUserId(repoId, userId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "REPO_NOT_FOUND", "Repository not found."));

        List<LanguageShareDto> langs = languageRepository.findByRepositoryIdOrderByByteCountDesc(r.getId()).stream()
            .map(l -> new LanguageShareDto(l.getLanguageName(), l.getByteCount(), l.getPercentage()))
            .toList();

        List<GitHubRepositoryDetailDto.PullRequestDto> prs = pullRequestRepository.findByRepositoryIdOrderByPrCreatedAtDesc(r.getId()).stream()
            .map(p -> new GitHubRepositoryDetailDto.PullRequestDto(
                p.getExternalPrNumber(), p.getTitle(), p.getState(), p.getHtmlUrl(), p.getPrCreatedAt(), p.getPrMergedAt()))
            .toList();

        List<GitHubRepositoryDetailDto.CommitPointDto> commits = commitStatRepository.findByRepositoryIdOrderByStatDateAsc(r.getId()).stream()
            .map(c -> new GitHubRepositoryDetailDto.CommitPointDto(c.getStatDate(), c.getCommitCount()))
            .toList();

        return new GitHubRepositoryDetailDto(
            r.getId(),
            r.getName(),
            r.getFullName(),
            r.getDescription(),
            r.getPrimaryLanguage(),
            r.getHtmlUrl(),
            r.isPrivate(),
            r.isFork(),
            r.getDefaultBranch(),
            r.getStarsCount(),
            r.getForksCount(),
            r.getOpenIssuesCount(),
            r.getCommitCount(),
            r.getReadmeExcerpt(),
            r.getRepoUpdatedAt(),
            langs,
            prs,
            commits,
            r.getDetectedStack() == null ? Map.of() : r.getDetectedStack()
        );
    }

    private void saveLanguages(GitHubRepository repo, Map<String, Long> languages) {
        languageRepository.deleteByRepositoryId(repo.getId());
        languageRepository.flush();
        if (languages.isEmpty()) return;
        long total = languages.values().stream().mapToLong(Long::longValue).sum();
        for (Map.Entry<String, Long> e : languages.entrySet()) {
            RepositoryLanguage rl = new RepositoryLanguage();
            rl.setRepository(repo);
            rl.setLanguageName(e.getKey());
            rl.setByteCount(e.getValue());
            BigDecimal pct = total > 0
                ? BigDecimal.valueOf(e.getValue() * 100.0 / total).setScale(2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;
            rl.setPercentage(pct);
            languageRepository.save(rl);
        }
    }

    private void saveCommitStats(GitHubRepository repo, List<GitHubApiClient.CommitSummary> commits) {
        commitStatRepository.deleteByRepositoryId(repo.getId());
        commitStatRepository.flush();
        if (commits.isEmpty()) return;
        Map<LocalDate, Integer> byDay = new HashMap<>();
        for (GitHubApiClient.CommitSummary cs : commits) {
            LocalDate day = cs.date().atZone(ZoneOffset.UTC).toLocalDate();
            byDay.merge(day, 1, Integer::sum);
        }
        for (Map.Entry<LocalDate, Integer> e : byDay.entrySet()) {
            CommitStatistic stat = new CommitStatistic();
            stat.setRepository(repo);
            stat.setStatDate(e.getKey());
            stat.setCommitCount(e.getValue());
            commitStatRepository.save(stat);
        }
    }

    private void savePullRequests(GitHubRepository repo, List<GitHubApiClient.PullRequestData> prs) {
        pullRequestRepository.deleteByRepositoryId(repo.getId());
        pullRequestRepository.flush();
        for (GitHubApiClient.PullRequestData p : prs) {
            PullRequest pr = new PullRequest();
            pr.setRepository(repo);
            pr.setExternalPrNumber(p.number());
            pr.setTitle(p.title());
            pr.setState(p.state());
            pr.setHtmlUrl(p.htmlUrl());
            pr.setPrCreatedAt(p.createdAt());
            pr.setPrMergedAt(p.mergedAt());
            pullRequestRepository.save(pr);
        }
    }

    private GitHubRepositoryDto toRepoDto(GitHubRepository r) {
        Map<String, Object> intel = r.getDetectedStack() == null ? Map.of() : r.getDetectedStack();
        List<String> techs = extractStringList(intel, "technologies");
        String docQuality = String.valueOf(intel.getOrDefault("documentationQuality", "MISSING"));
        return new GitHubRepositoryDto(
            r.getId(),
            r.getExternalRepoId(),
            r.getName(),
            r.getFullName(),
            r.getDescription(),
            r.getPrimaryLanguage(),
            r.getHtmlUrl(),
            r.isPrivate(),
            r.isFork(),
            r.getDefaultBranch(),
            r.getStarsCount(),
            r.getForksCount(),
            r.getOpenIssuesCount(),
            r.getCommitCount(),
            techs,
            docQuality,
            intel,
            r.getRepoUpdatedAt()
        );
    }

    @SuppressWarnings("unchecked")
    private List<String> extractStringList(Map<String, Object> map, String key) {
        if (map == null || !map.containsKey(key)) return List.of();
        Object val = map.get(key);
        if (val instanceof List<?> list) {
            return list.stream().map(String::valueOf).toList();
        }
        return List.of();
    }

    private ConnectedAccount getOrCreateGitHubAccount(User user) {
        return connectedAccountRepository.findByUserIdAndPlatform(user.getId(), PlatformType.GITHUB)
            .orElseGet(() -> {
                ConnectedAccount created = new ConnectedAccount();
                created.setUser(user);
                created.setPlatform(PlatformType.GITHUB);
                created.setConnectionStatus(ConnectionStatus.NOT_CONNECTED);
                return connectedAccountRepository.save(created);
            });
    }

    private void updateProfileGitHubUsername(Long userId, String login) {
        userProfileRepository.findByUserId(userId).ifPresent(p -> {
            p.setGithubUsername(login);
            userProfileRepository.save(p);
        });
    }

    private void cleanupExpiredStates() {
        Instant now = Instant.now();
        oauthStates.entrySet().removeIf(e -> e.getValue().expiresAt().isBefore(now));
    }
}
