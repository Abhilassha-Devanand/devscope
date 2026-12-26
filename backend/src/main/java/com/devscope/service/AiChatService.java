package com.devscope.service;

import com.devscope.dto.ai.ChatMessageRequest;
import com.devscope.dto.ai.ChatMessageResponse;
import com.devscope.dto.ai.ChatMessageResponse.HistoryMessageDto;
import com.devscope.dto.ai.ChatMessageResponse.SessionSummaryDto;
import com.devscope.entity.*;
import com.devscope.entity.enums.EvidenceStatus;
import com.devscope.entity.enums.PlatformType;
import com.devscope.exception.ApiException;
import com.devscope.integration.ai.AiServiceClient;
import com.devscope.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
public class AiChatService {

    private final UserRepository userRepository;
    private final UserProfileRepository userProfileRepository;
    private final UserSkillRepository userSkillRepository;
    private final GitHubRepositoryRepository repoRepository;
    private final CodingPlatformProfileRepository codingProfileRepository;
    private final CodingStatisticRepository codingStatisticRepository;
    private final SkillAssessmentRepository assessmentRepository;
    private final JobDescriptionRepository jobDescriptionRepository;
    private final JobMatchReportRepository jobMatchReportRepository;
    private final AIConversationRepository conversationRepository;
    private final AiServiceClient aiServiceClient;

    public AiChatService(
        UserRepository userRepository,
        UserProfileRepository userProfileRepository,
        UserSkillRepository userSkillRepository,
        GitHubRepositoryRepository repoRepository,
        CodingPlatformProfileRepository codingProfileRepository,
        CodingStatisticRepository codingStatisticRepository,
        SkillAssessmentRepository assessmentRepository,
        JobDescriptionRepository jobDescriptionRepository,
        JobMatchReportRepository jobMatchReportRepository,
        AIConversationRepository conversationRepository,
        AiServiceClient aiServiceClient
    ) {
        this.userRepository = userRepository;
        this.userProfileRepository = userProfileRepository;
        this.userSkillRepository = userSkillRepository;
        this.repoRepository = repoRepository;
        this.codingProfileRepository = codingProfileRepository;
        this.codingStatisticRepository = codingStatisticRepository;
        this.assessmentRepository = assessmentRepository;
        this.jobDescriptionRepository = jobDescriptionRepository;
        this.jobMatchReportRepository = jobMatchReportRepository;
        this.conversationRepository = conversationRepository;
        this.aiServiceClient = aiServiceClient;
    }

    @Transactional
    @SuppressWarnings("unchecked")
    public ChatMessageResponse chat(Long userId, ChatMessageRequest req) {
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "User not found."));

        String sessionId = (req.sessionId() != null && !req.sessionId().isBlank())
            ? req.sessionId().trim()
            : UUID.randomUUID().toString();

        // Persist user turn
        AIConversationMessage userMsg = new AIConversationMessage();
        userMsg.setUser(user);
        userMsg.setSessionId(sessionId);
        userMsg.setRole("user");
        userMsg.setContent(req.message().trim());
        conversationRepository.save(userMsg);

        List<Map<String, String>> history = conversationRepository.findByUserIdAndSessionIdOrderByCreatedAtAsc(userId, sessionId).stream()
            .map(m -> Map.of("role", m.getRole(), "content", m.getContent()))
            .toList();

        Map<String, Object> aiResp;
        try {
            aiResp = aiServiceClient.postJson("/api/v1/chat", Map.of(
                "message", req.message().trim(),
                "context", buildSanitizedContext(user),
                "history", history
            ));
        } catch (Exception ex) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "AI_SERVICE_UNAVAILABLE",
                "Python FastAPI AI service is unreachable on port 8001.");
        }

        String reply = String.valueOf(aiResp.getOrDefault("reply", ""));
        String provider = String.valueOf(aiResp.getOrDefault("provider_used", "context-aware-baseline-engine"));
        List<String> followups = aiResp.get("suggested_followups") instanceof List<?> list
            ? list.stream().map(String::valueOf).toList()
            : List.of();

        AIConversationMessage assistantMsg = new AIConversationMessage();
        assistantMsg.setUser(user);
        assistantMsg.setSessionId(sessionId);
        assistantMsg.setRole("assistant");
        assistantMsg.setContent(reply);
        assistantMsg = conversationRepository.save(assistantMsg);

        return new ChatMessageResponse(sessionId, reply, provider, followups, assistantMsg.getCreatedAt());
    }

    @Transactional(readOnly = true)
    public List<SessionSummaryDto> listSessions(Long userId) {
        Map<String, SessionSummaryDto> seen = new LinkedHashMap<>();
        List<AIConversationMessage> all = conversationRepository.findByUserIdOrderByCreatedAtDesc(userId);
        // Prefer the user's message as the sidebar conversation title (like ChatGPT!)
        for (AIConversationMessage m : all) {
            if ("user".equalsIgnoreCase(m.getRole())) {
                String text = m.getContent().trim();
                seen.putIfAbsent(m.getSessionId(), new SessionSummaryDto(
                    m.getSessionId(),
                    text.length() > 56 ? text.substring(0, 56) + "…" : text,
                    m.getCreatedAt()
                ));
            }
        }
        for (AIConversationMessage m : all) {
            String text = m.getContent().trim();
            seen.putIfAbsent(m.getSessionId(), new SessionSummaryDto(
                m.getSessionId(),
                text.length() > 56 ? text.substring(0, 56) + "…" : text,
                m.getCreatedAt()
            ));
        }
        return new ArrayList<>(seen.values());
    }

    @Transactional(readOnly = true)
    public List<HistoryMessageDto> getSessionMessages(Long userId, String sessionId) {
        return conversationRepository.findByUserIdAndSessionIdOrderByCreatedAtAsc(userId, sessionId).stream()
            .map(m -> new HistoryMessageDto(m.getId(), m.getRole(), m.getContent(), m.getCreatedAt()))
            .toList();
    }

    @Transactional
    public void deleteSession(Long userId, String sessionId) {
        conversationRepository.deleteByUserIdAndSessionId(userId, sessionId);
    }

    private Map<String, Object> buildSanitizedContext(User user) {
        Long userId = user.getId();
        UserProfile profile = userProfileRepository.findByUserId(userId).orElse(null);

        List<GitHubRepository> repos = repoRepository.findByUserIdOrderByRepoUpdatedAtDesc(userId);
        Set<String> langs = new LinkedHashSet<>();
        Set<String> techs = new LinkedHashSet<>();
        for (GitHubRepository r : repos) {
            if (r.getPrimaryLanguage() != null) langs.add(r.getPrimaryLanguage());
            Map<String, Object> s = r.getDetectedStack() != null ? r.getDetectedStack() : Map.of();
            if (s.get("technologies") instanceof List<?> tl) tl.forEach(x -> techs.add(String.valueOf(x)));
        }

        int solved = 0;
        Integer highest = null;
        for (CodingPlatformProfile cp : codingProfileRepository.findByUserId(userId)) {
            var st = codingStatisticRepository.findTopByCodingProfileIdOrderBySnapshotDateDesc(cp.getId());
            if (st.isPresent()) solved += st.get().getTotalSolved();
            if (cp.getCurrentRating() != null && (cp.getPlatform() == PlatformType.CODEFORCES || cp.getPlatform() == PlatformType.LEETCODE)) {
                if (highest == null || cp.getCurrentRating() > highest) highest = cp.getCurrentRating();
            }
        }

        List<String> selfSkills = userSkillRepository.findByUserIdOrderByCreatedAtDesc(userId).stream()
            .map(us -> us.getSkill().getName()).toList();
        List<SkillAssessment> assessments = assessmentRepository.findByUserIdOrderByAssessedAtDesc(userId);
        List<String> gaps = assessments.stream()
            .filter(a -> a.getEvidenceStatus() != EvidenceStatus.DEMONSTRATED)
            .map(a -> a.getSkill().getName()).distinct().limit(8).toList();
        List<String> demos = assessments.stream()
            .filter(a -> a.getEvidenceStatus() == EvidenceStatus.DEMONSTRATED)
            .map(a -> a.getSkill().getName()).distinct().limit(8).toList();

        List<JobDescription> jobs = jobDescriptionRepository.findByUserIdOrderByCreatedAtDesc(userId);
        Set<String> jobMissing = new LinkedHashSet<>();
        for (JobDescription jd : jobs) {
            jobMatchReportRepository.findTopByJobDescriptionIdAndUserIdOrderByCreatedAtDesc(jd.getId(), userId).ifPresent(rep -> {
                if (rep.getMissingSkills() != null) {
                    rep.getMissingSkills().forEach(m -> jobMissing.add(String.valueOf(m.getOrDefault("skill", ""))));
                }
            });
        }

        Map<String, Object> ctx = new LinkedHashMap<>();
        ctx.put("username", user.getUsername());
        ctx.put("target_role", profile != null ? profile.getTargetRole() : "Software Engineer");
        ctx.put("github_repos", repos.size());
        ctx.put("github_languages", new ArrayList<>(langs));
        ctx.put("github_technologies", new ArrayList<>(techs));
        ctx.put("problems_solved", solved);
        ctx.put("highest_rating", highest);
        ctx.put("self_reported_skills", selfSkills);
        ctx.put("skill_gaps", gaps);
        ctx.put("demonstrated_skills", demos);
        ctx.put("saved_jobs_count", jobs.size());
        ctx.put("top_missing_job_skills", new ArrayList<>(jobMissing));
        return ctx;
    }
}
