package com.devscope.service;

import com.devscope.dto.timeline.TimelineDtos.*;
import com.devscope.entity.*;
import com.devscope.exception.ApiException;
import com.devscope.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.util.*;

@Service
public class TimelineService {

    private final UserRepository userRepository;
    private final ActivityHistoryRepository activityRepository;
    private final GitHubRepositoryRepository repoRepository;
    private final PullRequestRepository prRepository;
    private final CodingPlatformProfileRepository codingProfileRepository;
    private final CodingStatisticRepository codingStatisticRepository;
    private final LearningRoadmapRepository roadmapRepository;
    private final JobDescriptionRepository jdRepository;
    private final JobApplicationRepository appRepository;

    public TimelineService(
        UserRepository userRepository,
        ActivityHistoryRepository activityRepository,
        GitHubRepositoryRepository repoRepository,
        PullRequestRepository prRepository,
        CodingPlatformProfileRepository codingProfileRepository,
        CodingStatisticRepository codingStatisticRepository,
        LearningRoadmapRepository roadmapRepository,
        JobDescriptionRepository jdRepository,
        JobApplicationRepository appRepository
    ) {
        this.userRepository = userRepository;
        this.activityRepository = activityRepository;
        this.repoRepository = repoRepository;
        this.prRepository = prRepository;
        this.codingProfileRepository = codingProfileRepository;
        this.codingStatisticRepository = codingStatisticRepository;
        this.roadmapRepository = roadmapRepository;
        this.jdRepository = jdRepository;
        this.appRepository = appRepository;
    }

    @Transactional(readOnly = true)
    public TimelineResponse getTimeline(Long userId) {
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "User not found."));

        List<MilestoneItemDto> items = new ArrayList<>();

        // 1. Account joined
        items.add(new MilestoneItemDto(
            "join", null, "ACCOUNT", "AUTO",
            "Joined DevScope",
            "Started tracking developer growth for @" + user.getUsername() + ".",
            user.getCreatedAt().atZone(ZoneOffset.UTC).toLocalDate()
        ));

        // 2. Real GitHub milestones
        List<GitHubRepository> repos = repoRepository.findByUserIdOrderByRepoUpdatedAtDesc(userId);
        Set<String> seenLangs = new HashSet<>();
        for (GitHubRepository r : repos.stream().limit(10).toList()) {
            LocalDate dt = (r.getRepoUpdatedAt() != null ? r.getRepoUpdatedAt() : r.getCreatedAt())
                .atZone(ZoneOffset.UTC).toLocalDate();
            items.add(new MilestoneItemDto(
                "repo-" + r.getId(), null, "GITHUB_REPO", "AUTO",
                "Active Repository: " + r.getName(),
                (r.getPrimaryLanguage() != null ? r.getPrimaryLanguage() + " · " : "") + r.getStarsCount() + " stars",
                dt
            ));
            if (r.getPrimaryLanguage() != null && seenLangs.add(r.getPrimaryLanguage())) {
                items.add(new MilestoneItemDto(
                    "lang-" + r.getPrimaryLanguage(), null, "LANGUAGE", "AUTO",
                    "Language Detected: " + r.getPrimaryLanguage(),
                    "Observed in repository " + r.getName() + ".",
                    dt
                ));
            }
        }
        List<PullRequest> prs = prRepository.findByRepositoryUserId(userId);
        if (!prs.isEmpty()) {
            LocalDate prDate = prs.get(0).getPrCreatedAt() != null
                ? prs.get(0).getPrCreatedAt().atZone(ZoneOffset.UTC).toLocalDate()
                : LocalDate.now();
            items.add(new MilestoneItemDto(
                "prs", null, "PULL_REQUEST", "AUTO",
                prs.size() + " Pull Request(s) Synced",
                "Collaborative pull request workflow detected on GitHub.",
                prDate
            ));
        }

        // 3. Coding platform milestones
        for (CodingPlatformProfile cp : codingProfileRepository.findByUserId(userId)) {
            int solved = codingStatisticRepository.findTopByCodingProfileIdOrderBySnapshotDateDesc(cp.getId())
                .map(CodingStatistic::getTotalSolved).orElse(0);
            LocalDate dt = (cp.getLastSyncedAt() != null ? cp.getLastSyncedAt() : cp.getCreatedAt())
                .atZone(ZoneOffset.UTC).toLocalDate();
            items.add(new MilestoneItemDto(
                "cp-" + cp.getId(), null, "CODING_PLATFORM", "AUTO",
                cp.getPlatform().name() + " Milestone: " + solved + " solved",
                "Handle @" + cp.getHandle() + (cp.getCurrentRating() != null ? " · Rating " + cp.getCurrentRating() : ""),
                dt
            ));
        }

        // 4. Completed / created roadmaps
        for (LearningRoadmap rm : roadmapRepository.findByUserIdOrderByCreatedAtDesc(userId)) {
            items.add(new MilestoneItemDto(
                "rm-" + rm.getId(), null, "ROADMAP", "AUTO",
                ("COMPLETED".equals(rm.getStatus()) ? "Completed Roadmap: " : "Started Roadmap: ") + rm.getTitle(),
                rm.getProgressPercentage() + "% complete (" + rm.getDurationDays() + "-day plan)",
                rm.getCreatedAt().atZone(ZoneOffset.UTC).toLocalDate()
            ));
        }

        // 5. Analyzed jobs & applications
        for (JobDescription jd : jdRepository.findByUserIdOrderByCreatedAtDesc(userId)) {
            items.add(new MilestoneItemDto(
                "jd-" + jd.getId(), null, "JOB_ANALYSIS", "AUTO",
                "Analyzed Role: " + jd.getJobTitle(),
                jd.getCompanyName() != null ? jd.getCompanyName() : "Saved JD analysis",
                jd.getCreatedAt().atZone(ZoneOffset.UTC).toLocalDate()
            ));
        }
        for (JobApplication app : appRepository.findByUserIdOrderByUpdatedAtDesc(userId)) {
            items.add(new MilestoneItemDto(
                "app-" + app.getId(), null, "APPLICATION", "AUTO",
                "Application (" + app.getApplicationStatus() + "): " + app.getJobTitle(),
                app.getCompanyName(),
                app.getAppliedDate() != null ? app.getAppliedDate() : app.getCreatedAt().atZone(ZoneOffset.UTC).toLocalDate()
            ));
        }

        // 6. Custom user-added milestones
        for (ActivityHistory ah : activityRepository.findByUserIdOrderByEventDateDescCreatedAtDesc(userId)) {
            items.add(new MilestoneItemDto(
                "custom-" + ah.getId(), ah.getId(), ah.getEventType(), "CUSTOM",
                ah.getTitle(), ah.getDescription(), ah.getEventDate()
            ));
        }

        items.sort(Comparator.comparing(MilestoneItemDto::eventDate).reversed());

        // Monthly progress aggregation (last 6 months)
        Map<YearMonth, Integer> monthCounts = new LinkedHashMap<>();
        YearMonth now = YearMonth.now();
        for (int i = 5; i >= 0; i--) {
            monthCounts.put(now.minusMonths(i), 0);
        }
        for (MilestoneItemDto item : items) {
            YearMonth ym = YearMonth.from(item.eventDate());
            if (monthCounts.containsKey(ym)) {
                monthCounts.merge(ym, 1, Integer::sum);
            }
        }
        List<MonthlyCountDto> monthly = monthCounts.entrySet().stream()
            .map(e -> new MonthlyCountDto(e.getKey().toString(), e.getValue()))
            .toList();

        return new TimelineResponse(items.size(), monthly, items);
    }

    @Transactional
    public MilestoneItemDto addCustomMilestone(Long userId, CreateMilestoneRequest req) {
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "User not found."));
        ActivityHistory ah = new ActivityHistory();
        ah.setUser(user);
        ah.setEventType(req.eventType().trim().toUpperCase());
        ah.setTitle(req.title().trim());
        ah.setDescription(req.description() != null ? req.description().trim() : null);
        ah.setEventDate(req.eventDate());
        ah = activityRepository.save(ah);
        return new MilestoneItemDto("custom-" + ah.getId(), ah.getId(), ah.getEventType(), "CUSTOM",
            ah.getTitle(), ah.getDescription(), ah.getEventDate());
    }

    @Transactional
    public void deleteCustomMilestone(Long userId, Long dbId) {
        ActivityHistory ah = activityRepository.findByIdAndUserId(dbId, userId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "MILESTONE_NOT_FOUND", "Custom milestone not found."));
        activityRepository.delete(ah);
    }
}
