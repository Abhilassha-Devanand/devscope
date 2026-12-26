package com.devscope.service;

import com.devscope.dto.skills.SkillAssessmentReportResponse;
import com.devscope.dto.skills.SkillAssessmentReportResponse.*;
import com.devscope.entity.*;
import com.devscope.entity.enums.EvidenceStatus;
import com.devscope.exception.ApiException;
import com.devscope.integration.ai.AiServiceClient;
import com.devscope.repository.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.*;

@Service
public class SkillAnalysisService {

    private static final Logger log = LoggerFactory.getLogger(SkillAnalysisService.class);

    private final UserRepository userRepository;
    private final UserProfileRepository userProfileRepository;
    private final SkillRepository skillRepository;
    private final UserSkillRepository userSkillRepository;
    private final GitHubRepositoryRepository gitHubRepositoryRepository;
    private final PullRequestRepository pullRequestRepository;
    private final CodingPlatformProfileRepository codingProfileRepository;
    private final CodingStatisticRepository codingStatisticRepository;
    private final SkillAssessmentRepository assessmentRepository;
    private final SkillEvidenceRepository evidenceRepository;
    private final AiServiceClient aiServiceClient;

    public SkillAnalysisService(
        UserRepository userRepository,
        UserProfileRepository userProfileRepository,
        SkillRepository skillRepository,
        UserSkillRepository userSkillRepository,
        GitHubRepositoryRepository gitHubRepositoryRepository,
        PullRequestRepository pullRequestRepository,
        CodingPlatformProfileRepository codingProfileRepository,
        CodingStatisticRepository codingStatisticRepository,
        SkillAssessmentRepository assessmentRepository,
        SkillEvidenceRepository evidenceRepository,
        AiServiceClient aiServiceClient
    ) {
        this.userRepository = userRepository;
        this.userProfileRepository = userProfileRepository;
        this.skillRepository = skillRepository;
        this.userSkillRepository = userSkillRepository;
        this.gitHubRepositoryRepository = gitHubRepositoryRepository;
        this.pullRequestRepository = pullRequestRepository;
        this.codingProfileRepository = codingProfileRepository;
        this.codingStatisticRepository = codingStatisticRepository;
        this.assessmentRepository = assessmentRepository;
        this.evidenceRepository = evidenceRepository;
        this.aiServiceClient = aiServiceClient;
    }

    @Transactional
    @SuppressWarnings("unchecked")
    public SkillAssessmentReportResponse runAssessment(Long userId, String requestedRole) {
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "User not found."));
        UserProfile profile = userProfileRepository.findByUserId(userId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "PROFILE_NOT_FOUND", "Profile not found."));

        String targetRole = (requestedRole != null && !requestedRole.isBlank())
            ? requestedRole.trim()
            : (profile.getTargetRole() != null ? profile.getTargetRole() : "Software Engineer");

        List<Skill> catalog = skillRepository.findAllByOrderByCategoryAscNameAsc();
        Map<Long, Skill> skillById = new HashMap<>();
        catalog.forEach(s -> skillById.put(s.getId(), s));

        // Build strictly sanitized payload (zero emails, passwords, JWTs, or OAuth tokens!)
        Map<String, Object> payload = buildSanitizedEvidencePayload(userId, targetRole, catalog);

        Map<String, Object> aiResult;
        try {
            aiResult = aiServiceClient.postJson("/api/v1/skills/analyze", payload);
        } catch (Exception ex) {
            log.warn("FastAPI skill analysis unreachable, returning clear error: {}", ex.getMessage());
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "AI_SERVICE_UNAVAILABLE",
                "Python FastAPI AI service is unreachable on port 8001. Start ai-service to run skill gap analysis.");
        }

        if (aiResult == null || !aiResult.containsKey("assessments")) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "AI_INVALID_RESPONSE", "AI service returned an invalid assessment payload.");
        }

        // Remove previous assessment rows for this user & role cleanly (children first for H2 compatibility)
        List<SkillAssessment> oldRows = assessmentRepository.findByUserIdAndTargetRoleOrderBySkillCategoryAscSkillNameAsc(userId, targetRole);
        for (SkillAssessment old : oldRows) {
            evidenceRepository.deleteByAssessmentId(old.getId());
        }
        evidenceRepository.flush();
        assessmentRepository.deleteAll(oldRows);
        assessmentRepository.flush();

        Instant now = Instant.now();
        List<Map<String, Object>> rawAssessments = (List<Map<String, Object>>) aiResult.get("assessments");

        for (Map<String, Object> raw : rawAssessments) {
            Long skillId = Long.valueOf(String.valueOf(raw.get("skill_id")));
            Skill skill = skillById.get(skillId);
            if (skill == null) continue;

            SkillAssessment entity = new SkillAssessment();
            entity.setUser(user);
            entity.setSkill(skill);
            entity.setTargetRole(targetRole);
            Object est = raw.get("estimated_score");
            if (est instanceof Number num) {
                entity.setEstimatedScore(BigDecimal.valueOf(num.doubleValue()).setScale(2, RoundingMode.HALF_UP));
            }
            entity.setConfidenceLevel(String.valueOf(raw.getOrDefault("confidence_level", "LOW")));
            entity.setEvidenceStatus(parseStatus(String.valueOf(raw.getOrDefault("evidence_status", "INSUFFICIENT_EVIDENCE"))));
            entity.setRationale(str(raw.get("rationale")));
            entity.setMissingEvidence(str(raw.get("missing_evidence")));
            entity.setRecommendations(str(raw.get("recommendations")));
            entity.setAssessedAt(now);
            entity = assessmentRepository.save(entity);

            List<Map<String, Object>> evList = (List<Map<String, Object>>) raw.getOrDefault("evidence", List.of());
            for (Map<String, Object> ev : evList) {
                SkillEvidence se = new SkillEvidence();
                se.setAssessment(entity);
                se.setSourceType(truncate(str(ev.get("source_type")), 40));
                se.setSourceReference(truncate(str(ev.get("source_reference")), 300));
                se.setSummary(truncate(str(ev.get("summary")), 500));
                Object w = ev.get("weight");
                if (w instanceof Number wn) {
                    se.setWeight(BigDecimal.valueOf(wn.doubleValue()).setScale(2, RoundingMode.HALF_UP));
                }
                evidenceRepository.save(se);
            }
        }

        double readiness = aiResult.get("overall_readiness_score") instanceof Number n ? n.doubleValue() : 0.0;
        String provider = String.valueOf(aiResult.getOrDefault("provider_used", "deterministic-evidence-engine"));
        String summary = String.valueOf(aiResult.getOrDefault("summary", ""));
        List<String> notes = aiResult.get("methodology_notes") instanceof List<?> nl
            ? nl.stream().map(String::valueOf).toList()
            : List.of();

        return buildReport(userId, targetRole, readiness, provider, summary, notes);
    }

    @Transactional(readOnly = true)
    public SkillAssessmentReportResponse getLatestReport(Long userId, String requestedRole) {
        UserProfile profile = userProfileRepository.findByUserId(userId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "PROFILE_NOT_FOUND", "Profile not found."));
        String targetRole = (requestedRole != null && !requestedRole.isBlank())
            ? requestedRole.trim()
            : profile.getTargetRole();

        List<SkillAssessment> rows = assessmentRepository.findByUserIdAndTargetRoleOrderBySkillCategoryAscSkillNameAsc(userId, targetRole);
        if (rows.isEmpty()) {
            return new SkillAssessmentReportResponse(
                targetRole, 0.0, "none", "No skill assessment has been run for this role yet. Click 'Run Skill Assessment' to analyze your connected evidence.",
                0, 0, 0, 0, null, List.of(), List.of(),
                List.of("Missing repository evidence is never treated as lack of knowledge.",
                    "Raw commit counts are intentionally excluded from proficiency scoring.")
            );
        }

        double avg = rows.stream()
            .filter(r -> r.getEstimatedScore() != null)
            .mapToDouble(r -> r.getEstimatedScore().doubleValue())
            .average()
            .orElse(0.0);

        return buildReport(
            userId, targetRole, Math.round(avg * 10.0) / 10.0, "persisted-assessment",
            "Loaded your most recent persisted evidence-based assessment for " + targetRole + ".",
            List.of(
                "Missing repository evidence is never treated as lack of knowledge.",
                "Raw commit counts are intentionally excluded from proficiency scoring.",
                "Self-reported skills remain unscored until corroborated by external project or platform evidence."
            )
        );
    }

    @Transactional(readOnly = true)
    public List<SkillAssessmentItemDto> getGaps(Long userId, String requestedRole) {
        SkillAssessmentReportResponse report = getLatestReport(userId, requestedRole);
        return report.assessments().stream()
            .filter(a -> !"DEMONSTRATED".equals(a.evidenceStatus()))
            .toList();
    }

    @Transactional(readOnly = true)
    public List<EvidenceDto> getAllEvidence(Long userId) {
        return evidenceRepository.findByAssessmentUserIdOrderByCreatedAtDesc(userId).stream()
            .map(e -> new EvidenceDto(e.getSourceType(), e.getSourceReference(), e.getSummary(), e.getWeight()))
            .toList();
    }

    private SkillAssessmentReportResponse buildReport(
        Long userId, String targetRole, double readiness, String provider, String summary, List<String> notes
    ) {
        List<SkillAssessment> rows = assessmentRepository.findByUserIdAndTargetRoleOrderBySkillCategoryAscSkillNameAsc(userId, targetRole);
        int demo = 0, partial = 0, self = 0, insuff = 0;
        Instant assessedAt = null;
        Map<String, List<SkillAssessment>> byCategory = new LinkedHashMap<>();
        List<SkillAssessmentItemDto> items = new ArrayList<>();

        for (SkillAssessment a : rows) {
            if (assessedAt == null || a.getAssessedAt().isAfter(assessedAt)) assessedAt = a.getAssessedAt();
            switch (a.getEvidenceStatus()) {
                case DEMONSTRATED -> demo++;
                case PARTIALLY_DEMONSTRATED -> partial++;
                case SELF_REPORTED -> self++;
                case INSUFFICIENT_EVIDENCE -> insuff++;
            }
            byCategory.computeIfAbsent(a.getSkill().getCategory(), k -> new ArrayList<>()).add(a);

            List<EvidenceDto> evDtos = evidenceRepository.findByAssessmentId(a.getId()).stream()
                .map(e -> new EvidenceDto(e.getSourceType(), e.getSourceReference(), e.getSummary(), e.getWeight()))
                .toList();

            items.add(new SkillAssessmentItemDto(
                a.getId(),
                a.getSkill().getId(),
                a.getSkill().getName(),
                a.getSkill().getSlug(),
                a.getSkill().getCategory(),
                a.getEstimatedScore(),
                a.getConfidenceLevel(),
                a.getEvidenceStatus().name(),
                a.getRationale(),
                a.getMissingEvidence(),
                a.getRecommendations(),
                evDtos
            ));
        }

        List<CategoryScorePoint> catPoints = new ArrayList<>();
        for (Map.Entry<String, List<SkillAssessment>> e : byCategory.entrySet()) {
            List<SkillAssessment> list = e.getValue();
            int demoInCat = (int) list.stream().filter(x -> x.getEvidenceStatus() == EvidenceStatus.DEMONSTRATED).count();
            double avg = list.stream()
                .mapToDouble(x -> x.getEstimatedScore() != null ? x.getEstimatedScore().doubleValue() : 0.0)
                .average()
                .orElse(0.0);
            catPoints.add(new CategoryScorePoint(e.getKey(), Math.round(avg * 10.0) / 10.0, demoInCat, list.size()));
        }

        return new SkillAssessmentReportResponse(
            targetRole, readiness, provider, summary,
            demo, partial, self, insuff, assessedAt,
            catPoints, items, notes
        );
    }

    private Map<String, Object> buildSanitizedEvidencePayload(Long userId, String targetRole, List<Skill> catalog) {
        List<Map<String, Object>> catalogInput = catalog.stream().map(s -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("skill_id", s.getId());
            m.put("name", s.getName());
            m.put("slug", s.getSlug());
            m.put("category", s.getCategory());
            return m;
        }).toList();

        List<Map<String, Object>> selfSkills = userSkillRepository.findByUserIdOrderByCreatedAtDesc(userId).stream()
            .map(us -> {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("skill_id", us.getSkill().getId());
                m.put("name", us.getSkill().getName());
                m.put("slug", us.getSkill().getSlug());
                m.put("category", us.getSkill().getCategory());
                m.put("proficiency_level", us.getProficiencyLevel().name());
                m.put("years_used", us.getYearsUsed());
                return m;
            }).toList();

        List<Map<String, Object>> repos = gitHubRepositoryRepository.findByUserIdOrderByRepoUpdatedAtDesc(userId).stream()
            .map(r -> {
                Map<String, Object> stack = r.getDetectedStack() != null ? r.getDetectedStack() : Map.of();
                boolean hasPrs = !pullRequestRepository.findByRepositoryIdOrderByPrCreatedAtDesc(r.getId()).isEmpty();
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("name", r.getName());
                m.put("primary_language", r.getPrimaryLanguage());
                m.put("languages", stack.getOrDefault("languages", List.of()));
                m.put("technologies", stack.getOrDefault("technologies", List.of()));
                m.put("frameworks", stack.getOrDefault("frameworks", List.of()));
                m.put("databases", stack.getOrDefault("databases", List.of()));
                m.put("testing", stack.getOrDefault("testing", List.of()));
                m.put("deployment", stack.getOrDefault("deployment", List.of()));
                m.put("architecture_patterns", stack.getOrDefault("architecturePatterns", List.of()));
                m.put("documentation_quality", stack.getOrDefault("documentationQuality", "MISSING"));
                m.put("has_pull_requests", hasPrs);
                m.put("is_fork", r.isFork());
                return m;
            }).toList();

        List<Map<String, Object>> platforms = new ArrayList<>();
        for (CodingPlatformProfile cp : codingProfileRepository.findByUserId(userId)) {
            CodingStatistic stat = codingStatisticRepository.findTopByCodingProfileIdOrderBySnapshotDateDesc(cp.getId()).orElse(null);
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("platform", cp.getPlatform().name());
            m.put("total_solved", stat != null ? stat.getTotalSolved() : 0);
            m.put("easy_solved", stat != null ? stat.getEasySolved() : null);
            m.put("medium_solved", stat != null ? stat.getMediumSolved() : null);
            m.put("hard_solved", stat != null ? stat.getHardSolved() : null);
            m.put("current_rating", cp.getCurrentRating());
            m.put("contests_participated", stat != null ? stat.getContestsParticipated() : null);
            m.put("data_availability", cp.getDataAvailability());
            m.put("topic_breakdown", stat != null && stat.getTopicBreakdown() != null ? stat.getTopicBreakdown() : Map.of());
            platforms.add(m);
        }

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("target_role", targetRole);
        body.put("catalog_skills", catalogInput);
        body.put("self_reported_skills", selfSkills);
        body.put("github_repos", repos);
        body.put("coding_platforms", platforms);
        return body;
    }

    private EvidenceStatus parseStatus(String raw) {
        try {
            return EvidenceStatus.valueOf(raw.trim().toUpperCase());
        } catch (Exception ex) {
            return EvidenceStatus.INSUFFICIENT_EVIDENCE;
        }
    }

    private String str(Object o) {
        return o == null ? "" : String.valueOf(o);
    }

    private String truncate(String s, int max) {
        return s.length() <= max ? s : s.substring(0, max);
    }
}
