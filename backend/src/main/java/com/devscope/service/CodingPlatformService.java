package com.devscope.service;

import com.devscope.dto.platforms.*;
import com.devscope.entity.*;
import com.devscope.entity.enums.ConnectionStatus;
import com.devscope.entity.enums.PlatformType;
import com.devscope.exception.ApiException;
import com.devscope.integration.coding.CodeforcesApiClient;
import com.devscope.integration.coding.GeeksforGeeksApiClient;
import com.devscope.integration.coding.HackerRankApiClient;
import com.devscope.integration.coding.LeetCodeApiClient;
import com.devscope.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.*;

@Service
public class CodingPlatformService {

    private static final List<PlatformType> SUPPORTED_CODING_PLATFORMS = List.of(
        PlatformType.CODEFORCES,
        PlatformType.LEETCODE,
        PlatformType.GEEKSFORGEEKS,
        PlatformType.HACKERRANK
    );

    private final UserRepository userRepository;
    private final UserProfileRepository userProfileRepository;
    private final ConnectedAccountRepository connectedAccountRepository;
    private final CodingPlatformProfileRepository codingProfileRepository;
    private final CodingStatisticRepository codingStatisticRepository;
    private final SyncHistoryRepository syncHistoryRepository;
    private final CodeforcesApiClient codeforcesClient;
    private final LeetCodeApiClient leetCodeClient;
    private final GeeksforGeeksApiClient gfgClient;
    private final HackerRankApiClient hackerRankClient;

    public CodingPlatformService(
        UserRepository userRepository,
        UserProfileRepository userProfileRepository,
        ConnectedAccountRepository connectedAccountRepository,
        CodingPlatformProfileRepository codingProfileRepository,
        CodingStatisticRepository codingStatisticRepository,
        SyncHistoryRepository syncHistoryRepository,
        CodeforcesApiClient codeforcesClient,
        LeetCodeApiClient leetCodeClient,
        GeeksforGeeksApiClient gfgClient,
        HackerRankApiClient hackerRankClient
    ) {
        this.userRepository = userRepository;
        this.userProfileRepository = userProfileRepository;
        this.connectedAccountRepository = connectedAccountRepository;
        this.codingProfileRepository = codingProfileRepository;
        this.codingStatisticRepository = codingStatisticRepository;
        this.syncHistoryRepository = syncHistoryRepository;
        this.codeforcesClient = codeforcesClient;
        this.leetCodeClient = leetCodeClient;
        this.gfgClient = gfgClient;
        this.hackerRankClient = hackerRankClient;
    }

    @Transactional
    public CodingPlatformsSummaryResponse connectCodeforces(Long userId, String rawHandle) {
        User user = getUserOrThrow(userId);
        ConnectedAccount acc = getOrCreateAccount(user, PlatformType.CODEFORCES);
        SyncHistory syncLog = new SyncHistory();
        syncLog.setUser(user);
        syncLog.setSource("CODEFORCES_API");

        try {
            CodeforcesApiClient.CodeforcesProfileData data = codeforcesClient.fetchProfile(extractHandle(rawHandle, PlatformType.CODEFORCES));
            String profileUrl = "https://codeforces.com/profile/" + data.handle();

            acc.setUsername(data.handle());
            acc.setProfileUrl(profileUrl);
            acc.setConnectionStatus(data.partialData() ? ConnectionStatus.PARTIAL_DATA : ConnectionStatus.CONNECTED);
            acc.setLastSyncedAt(Instant.now());
            acc.setLastError(data.partialData() ? "Partial data retrieved from Codeforces API." : null);
            connectedAccountRepository.save(acc);

            CodingPlatformProfile profile = getOrCreateCodingProfile(user, PlatformType.CODEFORCES, data.handle());
            profile.setHandle(data.handle());
            profile.setCurrentRating(data.currentRating());
            profile.setMaxRating(data.maxRating());
            profile.setRankLabel(data.rank());
            profile.setDataAvailability(data.partialData() ? "PARTIAL" : "LIVE_API");
            profile.setLastSyncedAt(Instant.now());
            profile = codingProfileRepository.save(profile);

            CodingStatistic stat = getOrCreateTodayStat(profile);
            stat.setTotalSolved(data.totalSolved());
            stat.setContestsParticipated(data.contestsParticipated());
            stat.setTopicBreakdown(data.topicBreakdown());
            stat.setRatingHistory(data.ratingHistory());
            codingStatisticRepository.save(stat);

            userProfileRepository.findByUserId(userId).ifPresent(p -> {
                p.setCodeforcesHandle(data.handle());
                p.setLastSyncedAt(Instant.now());
                userProfileRepository.save(p);
            });

            syncLog.setStatus(data.partialData() ? "PARTIAL_DATA" : "SUCCESS");
            syncLog.setRecordsProcessed(data.totalSolved());
            syncLog.setMessage("Synced Codeforces @" + data.handle() + " (" + data.totalSolved() + " unique solved from latest 1000 submissions).");
            syncLog.setCompletedAt(Instant.now());
            syncHistoryRepository.save(syncLog);

            return getSummary(userId);
        } catch (ApiException ex) {
            recordFailure(acc, syncLog, ex.getMessage());
            throw ex;
        }
    }

    @Transactional
    public CodingPlatformsSummaryResponse connectLeetCode(Long userId, String rawUsername) {
        User user = getUserOrThrow(userId);
        ConnectedAccount acc = getOrCreateAccount(user, PlatformType.LEETCODE);
        SyncHistory syncLog = new SyncHistory();
        syncLog.setUser(user);
        syncLog.setSource("LEETCODE_GRAPHQL");

        try {
            LeetCodeApiClient.LeetCodeProfileData data = leetCodeClient.fetchProfile(extractHandle(rawUsername, PlatformType.LEETCODE));
            String profileUrl = "https://leetcode.com/u/" + data.username();

            acc.setUsername(data.username());
            acc.setProfileUrl(profileUrl);
            acc.setConnectionStatus(data.partialData() ? ConnectionStatus.PARTIAL_DATA : ConnectionStatus.CONNECTED);
            acc.setLastSyncedAt(Instant.now());
            acc.setLastError(data.partialData() ? "Some LeetCode metrics (e.g. topic tags or contest stats) were unavailable." : null);
            connectedAccountRepository.save(acc);

            CodingPlatformProfile profile = getOrCreateCodingProfile(user, PlatformType.LEETCODE, data.username());
            profile.setHandle(data.username());
            profile.setCurrentRating(data.contestRating());
            profile.setMaxRating(data.contestRating());
            profile.setGlobalRanking(data.globalRanking());
            profile.setRankLabel(data.contestRating() != null ? "Contest Rated" : "Unrated");
            profile.setDataAvailability(data.partialData() ? "PARTIAL" : "LIVE_GRAPHQL");
            profile.setLastSyncedAt(Instant.now());
            profile = codingProfileRepository.save(profile);

            CodingStatistic stat = getOrCreateTodayStat(profile);
            stat.setTotalSolved(data.totalSolved());
            stat.setEasySolved(data.easySolved());
            stat.setMediumSolved(data.mediumSolved());
            stat.setHardSolved(data.hardSolved());
            stat.setContestsParticipated(data.contestsParticipated());
            stat.setTopicBreakdown(data.topicBreakdown());
            codingStatisticRepository.save(stat);

            userProfileRepository.findByUserId(userId).ifPresent(p -> {
                p.setLeetcodeUsername(data.username());
                p.setLastSyncedAt(Instant.now());
                userProfileRepository.save(p);
            });

            syncLog.setStatus(data.partialData() ? "PARTIAL_DATA" : "SUCCESS");
            syncLog.setRecordsProcessed(data.totalSolved());
            syncLog.setMessage("Synced LeetCode @" + data.username() + " (" + data.totalSolved() + " total solved).");
            syncLog.setCompletedAt(Instant.now());
            syncHistoryRepository.save(syncLog);

            return getSummary(userId);
        } catch (ApiException ex) {
            recordFailure(acc, syncLog, ex.getMessage());
            throw ex;
        }
    }

    @Transactional
    public CodingPlatformsSummaryResponse connectGeeksforGeeksLive(Long userId, String rawInput) {
        String handle = extractHandle(rawInput, PlatformType.GEEKSFORGEEKS);
        User user = getUserOrThrow(userId);
        ConnectedAccount acc = getOrCreateAccount(user, PlatformType.GEEKSFORGEEKS);
        SyncHistory syncLog = new SyncHistory();
        syncLog.setUser(user);
        syncLog.setSource("GEEKSFORGEEKS_PUBLIC");

        try {
            GeeksforGeeksApiClient.GeeksforGeeksProfileData data = gfgClient.fetchProfile(handle);
            String profileUrl = "https://www.geeksforgeeks.org/user/" + data.handle() + "/";

            acc.setUsername(data.handle());
            acc.setProfileUrl(profileUrl);
            acc.setConnectionStatus(data.partialData() ? ConnectionStatus.PARTIAL_DATA : ConnectionStatus.CONNECTED);
            acc.setLastSyncedAt(Instant.now());
            acc.setLastError(data.partialData() ? "Partial public profile data retrieved from GeeksforGeeks." : null);
            connectedAccountRepository.save(acc);

            CodingPlatformProfile profile = getOrCreateCodingProfile(user, PlatformType.GEEKSFORGEEKS, data.handle());
            profile.setHandle(data.handle());
            profile.setCurrentRating(data.codingScore());
            profile.setRankLabel(data.rankLabel());
            profile.setDataAvailability(data.partialData() ? "PARTIAL" : "PUBLIC_PROFILE");
            profile.setLastSyncedAt(Instant.now());
            profile = codingProfileRepository.save(profile);

            CodingStatistic stat = getOrCreateTodayStat(profile);
            stat.setTotalSolved(data.totalSolved());
            stat.setTopicBreakdown(data.highlights());
            codingStatisticRepository.save(stat);

            syncLog.setStatus(data.partialData() ? "PARTIAL_DATA" : "SUCCESS");
            syncLog.setRecordsProcessed(data.totalSolved());
            syncLog.setMessage("Synced GeeksforGeeks @" + data.handle() + " (" + data.totalSolved() + " problems solved).");
            syncLog.setCompletedAt(Instant.now());
            syncHistoryRepository.save(syncLog);

            return getSummary(userId);
        } catch (ApiException ex) {
            recordFailure(acc, syncLog, ex.getMessage());
            throw ex;
        }
    }

    @Transactional
    public CodingPlatformsSummaryResponse connectHackerRankLive(Long userId, String rawInput) {
        String handle = extractHandle(rawInput, PlatformType.HACKERRANK);
        User user = getUserOrThrow(userId);
        ConnectedAccount acc = getOrCreateAccount(user, PlatformType.HACKERRANK);
        SyncHistory syncLog = new SyncHistory();
        syncLog.setUser(user);
        syncLog.setSource("HACKERRANK_PUBLIC");

        try {
            HackerRankApiClient.HackerRankProfileData data = hackerRankClient.fetchProfile(handle);
            String profileUrl = "https://www.hackerrank.com/profile/" + data.username();

            acc.setUsername(data.username());
            acc.setProfileUrl(profileUrl);
            acc.setConnectionStatus(data.partialData() ? ConnectionStatus.PARTIAL_DATA : ConnectionStatus.CONNECTED);
            acc.setLastSyncedAt(Instant.now());
            acc.setLastError(data.partialData() ? "Some HackerRank badges or track scores were unavailable." : null);
            connectedAccountRepository.save(acc);

            CodingPlatformProfile profile = getOrCreateCodingProfile(user, PlatformType.HACKERRANK, data.username());
            profile.setHandle(data.username());
            profile.setCurrentRating(data.totalScore());
            profile.setRankLabel(data.badgeSummary());
            profile.setDataAvailability(data.partialData() ? "PARTIAL" : "LIVE_API");
            profile.setLastSyncedAt(Instant.now());
            profile = codingProfileRepository.save(profile);

            CodingStatistic stat = getOrCreateTodayStat(profile);
            stat.setTotalSolved(data.totalSolved());
            stat.setTopicBreakdown(data.trackBreakdown());
            codingStatisticRepository.save(stat);

            syncLog.setStatus(data.partialData() ? "PARTIAL_DATA" : "SUCCESS");
            syncLog.setRecordsProcessed(data.totalSolved());
            syncLog.setMessage("Synced HackerRank @" + data.username() + " (" + data.badgeSummary() + ").");
            syncLog.setCompletedAt(Instant.now());
            syncHistoryRepository.save(syncLog);

            return getSummary(userId);
        } catch (ApiException ex) {
            recordFailure(acc, syncLog, ex.getMessage());
            throw ex;
        }
    }

    @Transactional
    public CodingPlatformsSummaryResponse saveManualPlatform(Long userId, PlatformType platform, ManualPlatformRequest req) {
        if (platform != PlatformType.GEEKSFORGEEKS && platform != PlatformType.HACKERRANK) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_PLATFORM", "Manual entry is only used for GeeksforGeeks and HackerRank.");
        }
        User user = getUserOrThrow(userId);
        String handle = req.handle().trim();
        String url = platform == PlatformType.GEEKSFORGEEKS
            ? "https://www.geeksforgeeks.org/user/" + handle + "/"
            : "https://www.hackerrank.com/profile/" + handle;

        ConnectedAccount acc = getOrCreateAccount(user, platform);
        acc.setUsername(handle);
        acc.setProfileUrl(url);
        acc.setConnectionStatus(ConnectionStatus.PARTIAL_DATA);
        acc.setLastSyncedAt(Instant.now());
        acc.setLastError(null);
        connectedAccountRepository.save(acc);

        CodingPlatformProfile profile = getOrCreateCodingProfile(user, platform, handle);
        profile.setHandle(handle);
        profile.setCurrentRating(req.codingScore());
        profile.setRankLabel(req.badges() != null && !req.badges().isBlank() ? req.badges().trim() : "Self-reported");
        profile.setDataAvailability("SELF_REPORTED");
        profile.setLastSyncedAt(Instant.now());
        profile = codingProfileRepository.save(profile);

        CodingStatistic stat = getOrCreateTodayStat(profile);
        stat.setTotalSolved(req.problemsSolved() != null ? req.problemsSolved() : 0);
        Map<String, Integer> meta = new LinkedHashMap<>();
        if (req.certifications() != null && !req.certifications().isBlank()) {
            meta.put("Certifications recorded", 1);
        }
        stat.setTopicBreakdown(meta);
        codingStatisticRepository.save(stat);

        return getSummary(userId);
    }

    @Transactional
    public CodingPlatformsSummaryResponse resyncPlatform(Long userId, PlatformType platform) {
        ConnectedAccount acc = connectedAccountRepository.findByUserIdAndPlatform(userId, platform)
            .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "PLATFORM_NOT_CONNECTED", "Platform is not connected yet."));
        if (acc.getUsername() == null || acc.getUsername().isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "PLATFORM_NOT_CONNECTED", "Save a handle for " + platform.name() + " first.");
        }
        return switch (platform) {
            case CODEFORCES -> connectCodeforces(userId, acc.getUsername());
            case LEETCODE -> connectLeetCode(userId, acc.getUsername());
            case GEEKSFORGEEKS -> connectGeeksforGeeksLive(userId, acc.getUsername());
            case HACKERRANK -> connectHackerRankLive(userId, acc.getUsername());
            default -> throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_PLATFORM", "Unsupported coding platform.");
        };
    }

    @Transactional
    public void disconnectPlatform(Long userId, PlatformType platform) {
        if (platform == PlatformType.GITHUB) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_PLATFORM", "Use /api/github/disconnect for GitHub.");
        }
        codingProfileRepository.findByUserIdAndPlatform(userId, platform).ifPresent(profile -> {
            codingStatisticRepository.deleteByCodingProfileId(profile.getId());
            codingStatisticRepository.flush();
            codingProfileRepository.delete(profile);
            codingProfileRepository.flush();
        });
        connectedAccountRepository.findByUserIdAndPlatform(userId, platform).ifPresent(acc -> {
            acc.setConnectionStatus(ConnectionStatus.NOT_CONNECTED);
            acc.setLastError(null);
            acc.setLastSyncedAt(null);
            connectedAccountRepository.save(acc);
        });
    }

    @Transactional(readOnly = true)
    public CodingPlatformsSummaryResponse getSummary(Long userId) {
        List<PlatformStatsDto> platformDtos = new ArrayList<>();
        int totalSolved = 0;
        int easy = 0;
        int medium = 0;
        int hard = 0;
        int totalContests = 0;
        Integer highestRating = null;
        String highestRatingPlatform = null;
        int connectedCount = 0;
        Map<String, Integer> mergedTopics = new HashMap<>();
        List<Map<String, Object>> cfHistory = List.of();

        for (PlatformType pt : SUPPORTED_CODING_PLATFORMS) {
            boolean supportsLive = true;
            boolean includeInGlobalRating = pt == PlatformType.CODEFORCES || pt == PlatformType.LEETCODE;
            ConnectedAccount acc = connectedAccountRepository.findByUserIdAndPlatform(userId, pt).orElse(null);
            CodingPlatformProfile cp = codingProfileRepository.findByUserIdAndPlatform(userId, pt).orElse(null);
            CodingStatistic stat = cp != null
                ? codingStatisticRepository.findTopByCodingProfileIdOrderBySnapshotDateDesc(cp.getId()).orElse(null)
                : null;

            String status = acc != null ? acc.getConnectionStatus().name() : ConnectionStatus.NOT_CONNECTED.name();
            if (cp != null && ("CONNECTED".equals(status) || "PARTIAL_DATA".equals(status))) {
                connectedCount++;
            }

            int solved = stat != null ? stat.getTotalSolved() : 0;
            totalSolved += solved;
            if (stat != null) {
                if (stat.getEasySolved() != null) easy += stat.getEasySolved();
                if (stat.getMediumSolved() != null) medium += stat.getMediumSolved();
                if (stat.getHardSolved() != null) hard += stat.getHardSolved();
                if (stat.getContestsParticipated() != null) totalContests += stat.getContestsParticipated();
                if (stat.getTopicBreakdown() != null && includeInGlobalRating) {
                    stat.getTopicBreakdown().forEach((k, v) -> mergedTopics.merge(k, v, Integer::sum));
                }
                if (pt == PlatformType.CODEFORCES && stat.getRatingHistory() != null) {
                    cfHistory = stat.getRatingHistory();
                }
            }

            if (cp != null && cp.getCurrentRating() != null && includeInGlobalRating) {
                if (highestRating == null || cp.getCurrentRating() > highestRating) {
                    highestRating = cp.getCurrentRating();
                    highestRatingPlatform = pt.name();
                }
            }

            platformDtos.add(new PlatformStatsDto(
                pt.name(),
                cp != null ? cp.getHandle() : (acc != null ? acc.getUsername() : null),
                acc != null ? acc.getProfileUrl() : null,
                status,
                cp != null ? cp.getDataAvailability() : (supportsLive ? "NOT_SYNCED" : "NO_PUBLIC_API"),
                supportsLive,
                cp != null ? cp.getCurrentRating() : null,
                cp != null ? cp.getMaxRating() : null,
                cp != null ? cp.getRankLabel() : null,
                cp != null ? cp.getGlobalRanking() : null,
                stat != null ? stat.getTotalSolved() : null,
                stat != null ? stat.getEasySolved() : null,
                stat != null ? stat.getMediumSolved() : null,
                stat != null ? stat.getHardSolved() : null,
                stat != null ? stat.getContestsParticipated() : null,
                stat != null && stat.getTopicBreakdown() != null ? stat.getTopicBreakdown() : Map.of(),
                stat != null && stat.getRatingHistory() != null ? stat.getRatingHistory() : List.of(),
                cp != null ? cp.getLastSyncedAt() : null,
                acc != null ? acc.getLastError() : null
            ));
        }

        List<CodingPlatformsSummaryResponse.TopicStatPoint> topTopics = mergedTopics.entrySet().stream()
            .sorted((a, b) -> Integer.compare(b.getValue(), a.getValue()))
            .limit(12)
            .map(e -> new CodingPlatformsSummaryResponse.TopicStatPoint(e.getKey(), e.getValue()))
            .toList();

        List<String> notices = List.of(
            "You can paste either a full profile URL or a username for any of the 4 platforms.",
            "Codeforces uses the official public REST API; LeetCode uses public GraphQL; HackerRank uses public profile/badge JSON endpoints.",
            "GeeksforGeeks pulls publicly exposed profile stats and offers a collapsible Manual Override if a profile is private or its page format changes."
        );

        return new CodingPlatformsSummaryResponse(
            totalSolved,
            easy,
            medium,
            hard,
            totalContests,
            highestRating,
            highestRatingPlatform,
            connectedCount,
            platformDtos,
            topTopics,
            cfHistory,
            notices
        );
    }

    private void recordFailure(ConnectedAccount acc, SyncHistory syncLog, String message) {
        acc.setConnectionStatus(ConnectionStatus.SYNC_FAILED);
        acc.setLastError(message);
        connectedAccountRepository.save(acc);

        syncLog.setStatus("FAILED");
        syncLog.setRecordsProcessed(0);
        syncLog.setMessage(message);
        syncLog.setCompletedAt(Instant.now());
        syncHistoryRepository.save(syncLog);
    }

    private ConnectedAccount getOrCreateAccount(User user, PlatformType platform) {
        return connectedAccountRepository.findByUserIdAndPlatform(user.getId(), platform)
            .orElseGet(() -> {
                ConnectedAccount c = new ConnectedAccount();
                c.setUser(user);
                c.setPlatform(platform);
                c.setConnectionStatus(ConnectionStatus.NOT_CONNECTED);
                return connectedAccountRepository.save(c);
            });
    }

    private CodingPlatformProfile getOrCreateCodingProfile(User user, PlatformType platform, String handle) {
        return codingProfileRepository.findByUserIdAndPlatform(user.getId(), platform)
            .orElseGet(() -> {
                CodingPlatformProfile p = new CodingPlatformProfile();
                p.setUser(user);
                p.setPlatform(platform);
                p.setHandle(handle);
                return p;
            });
    }

    private CodingStatistic getOrCreateTodayStat(CodingPlatformProfile profile) {
        LocalDate today = LocalDate.now(ZoneOffset.UTC);
        return codingStatisticRepository.findByCodingProfileIdAndSnapshotDate(profile.getId(), today)
            .orElseGet(() -> {
                CodingStatistic s = new CodingStatistic();
                s.setCodingProfile(profile);
                s.setSnapshotDate(today);
                return s;
            });
    }

    private String extractHandle(String rawInput, PlatformType platform) {
        if (rawInput == null) return "";
        String s = rawInput.trim();
        // Strip query string / hash / trailing slashes if user pasted a full profile URL
        int qIdx = s.indexOf('?');
        if (qIdx >= 0) s = s.substring(0, qIdx);
        int hIdx = s.indexOf('#');
        if (hIdx >= 0) s = s.substring(0, hIdx);
        while (s.endsWith("/")) s = s.substring(0, s.length() - 1);
        if (s.startsWith("http://") || s.startsWith("https://") || s.contains("/")) {
            int lastSlash = s.lastIndexOf('/');
            if (lastSlash >= 0 && lastSlash + 1 < s.length()) {
                s = s.substring(lastSlash + 1);
            }
        }
        return s.trim();
    }

    private User getUserOrThrow(Long userId) {
        return userRepository.findById(userId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "User not found."));
    }
}
