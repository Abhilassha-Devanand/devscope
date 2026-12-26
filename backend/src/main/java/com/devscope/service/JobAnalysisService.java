package com.devscope.service;

import com.devscope.dto.jobs.AnalyzeJobRequest;
import com.devscope.dto.jobs.JobReportResponse;
import com.devscope.dto.jobs.JobReportResponse.JobHistoryItemDto;
import com.devscope.dto.profile.UpsertUserSkillRequest;
import com.devscope.entity.*;
import com.devscope.entity.enums.ProficiencyLevel;
import com.devscope.exception.ApiException;
import com.devscope.integration.ai.AiServiceClient;
import com.devscope.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

@Service
public class JobAnalysisService {

    private final UserRepository userRepository;
    private final UserProfileRepository userProfileRepository;
    private final UserSkillRepository userSkillRepository;
    private final GitHubRepositoryRepository repoRepository;
    private final CodingPlatformProfileRepository codingProfileRepository;
    private final CodingStatisticRepository codingStatisticRepository;
    private final JobDescriptionRepository jobDescriptionRepository;
    private final JobSkillRequirementRepository requirementRepository;
    private final JobMatchReportRepository matchReportRepository;
    private final ProfileService profileService;
    private final AiServiceClient aiServiceClient;

    public JobAnalysisService(
        UserRepository userRepository,
        UserProfileRepository userProfileRepository,
        UserSkillRepository userSkillRepository,
        GitHubRepositoryRepository repoRepository,
        CodingPlatformProfileRepository codingProfileRepository,
        CodingStatisticRepository codingStatisticRepository,
        JobDescriptionRepository jobDescriptionRepository,
        JobSkillRequirementRepository requirementRepository,
        JobMatchReportRepository matchReportRepository,
        ProfileService profileService,
        AiServiceClient aiServiceClient
    ) {
        this.userRepository = userRepository;
        this.userProfileRepository = userProfileRepository;
        this.userSkillRepository = userSkillRepository;
        this.repoRepository = repoRepository;
        this.codingProfileRepository = codingProfileRepository;
        this.codingStatisticRepository = codingStatisticRepository;
        this.jobDescriptionRepository = jobDescriptionRepository;
        this.requirementRepository = requirementRepository;
        this.matchReportRepository = matchReportRepository;
        this.profileService = profileService;
        this.aiServiceClient = aiServiceClient;
    }

    @Transactional
    @SuppressWarnings("unchecked")
    public JobReportResponse analyzeJob(Long userId, AnalyzeJobRequest req) {
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "User not found."));

        Map<String, Object> aiResp = callAnalyze(userId, req.companyName(), req.jobTitle(), req.rawDescription());

        JobDescription jd = new JobDescription();
        jd.setUser(user);
        jd.setCompanyName(blankToNull(req.companyName()));
        jd.setJobTitle(truncate(String.valueOf(aiResp.getOrDefault("job_title", "Software Role")), 200));
        jd.setRawDescription(req.rawDescription());
        jd.setExperienceRequirements(truncate(str(aiResp.get("experience_requirements")), 300));
        jd.setEducationRequirements(truncate(str(aiResp.get("education_requirements")), 300));
        jd.setExtractedMetadata(buildMetadata(aiResp));
        jd = jobDescriptionRepository.save(jd);

        saveRequirements(jd, aiResp);
        JobMatchReport report = createAndSaveReport(user, jd, aiResp, null);
        return toResponse(jd, report);
    }

    @Transactional
    public JobReportResponse confirmSkillAndRescore(Long userId, Long jobId, String skillName) {
        JobDescription jd = getOwnedJob(userId, jobId);
        // Persist user confirmation in user_skills (creates custom skill if needed)
        profileService.upsertUserSkill(
            userId,
            new UpsertUserSkillRequest(null, skillName.trim(), "SOFTWARE_ENGINEERING", ProficiencyLevel.INTERMEDIATE, null, true)
        );

        Map<String, Object> aiResp = callAnalyze(userId, jd.getCompanyName(), jd.getJobTitle(), jd.getRawDescription());
        jd.setExtractedMetadata(buildMetadata(aiResp));
        jobDescriptionRepository.save(jd);

        JobMatchReport old = matchReportRepository.findTopByJobDescriptionIdAndUserIdOrderByCreatedAtDesc(jobId, userId).orElse(null);
        Map<String, Object> existingPrep = old != null ? old.getPreparationPlan() : null;
        if (old != null) {
            matchReportRepository.delete(old);
            matchReportRepository.flush();
        }
        JobMatchReport updated = createAndSaveReport(jd.getUser(), jd, aiResp, existingPrep);
        return toResponse(jd, updated);
    }

    @Transactional
    @SuppressWarnings("unchecked")
    public JobReportResponse generatePreparationPlan(Long userId, Long jobId) {
        JobDescription jd = getOwnedJob(userId, jobId);
        JobMatchReport report = matchReportRepository.findTopByJobDescriptionIdAndUserIdOrderByCreatedAtDesc(jobId, userId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "REPORT_NOT_FOUND", "Match report not found."));

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("job_title", jd.getJobTitle());
        payload.put("company_name", jd.getCompanyName());
        payload.put("missing_skills", extractSkillNames(report.getMissingSkills()));
        payload.put("partial_skills", extractSkillNames(report.getPartiallyMatchedSkills()));
        payload.put("matched_skills", extractSkillNames(report.getMatchedSkills()));

        Map<String, Object> prep;
        try {
            prep = aiServiceClient.postJson("/api/v1/jobs/prepare", payload);
        } catch (Exception ex) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "AI_SERVICE_UNAVAILABLE",
                "Python FastAPI AI service is unreachable on port 8001.");
        }

        report.setPreparationPlan(prep);
        report = matchReportRepository.save(report);
        return toResponse(jd, report);
    }

    @Transactional(readOnly = true)
    public List<JobHistoryItemDto> getHistory(Long userId) {
        List<JobHistoryItemDto> out = new ArrayList<>();
        for (JobDescription jd : jobDescriptionRepository.findByUserIdOrderByCreatedAtDesc(userId)) {
            JobMatchReport report = matchReportRepository.findTopByJobDescriptionIdAndUserIdOrderByCreatedAtDesc(jd.getId(), userId).orElse(null);
            int missing = report != null && report.getMissingSkills() != null ? report.getMissingSkills().size() : 0;
            boolean hasPrep = report != null && report.getPreparationPlan() != null && !report.getPreparationPlan().isEmpty();
            BigDecimal pct = report != null ? report.getMatchPercentage() : BigDecimal.ZERO;
            out.add(new JobHistoryItemDto(jd.getId(), jd.getCompanyName(), jd.getJobTitle(), pct, missing, hasPrep, jd.getCreatedAt()));
        }
        return out;
    }

    @Transactional(readOnly = true)
    public JobReportResponse getReport(Long userId, Long jobId) {
        JobDescription jd = getOwnedJob(userId, jobId);
        JobMatchReport report = matchReportRepository.findTopByJobDescriptionIdAndUserIdOrderByCreatedAtDesc(jobId, userId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "REPORT_NOT_FOUND", "Match report not found."));
        return toResponse(jd, report);
    }

    @Transactional
    public void deleteJob(Long userId, Long jobId) {
        JobDescription jd = getOwnedJob(userId, jobId);
        requirementRepository.deleteByJobDescriptionId(jobId);
        matchReportRepository.deleteByJobDescriptionId(jobId);
        requirementRepository.flush();
        matchReportRepository.flush();
        jobDescriptionRepository.delete(jd);
    }

    private Map<String, Object> callAnalyze(Long userId, String company, String title, String rawDescription) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("company_name", company);
        payload.put("job_title", title);
        payload.put("raw_description", rawDescription);
        payload.put("developer_evidence", buildDeveloperEvidence(userId));
        try {
            return aiServiceClient.postJson("/api/v1/jobs/analyze", payload);
        } catch (Exception ex) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "AI_SERVICE_UNAVAILABLE",
                "Python FastAPI AI service is unreachable on port 8001.");
        }
    }

    private Map<String, Object> buildDeveloperEvidence(Long userId) {
        UserProfile profile = userProfileRepository.findByUserId(userId).orElse(null);
        Set<String> ghLangs = new LinkedHashSet<>();
        Set<String> ghTechs = new LinkedHashSet<>();
        List<String> repoNames = new ArrayList<>();

        for (GitHubRepository r : repoRepository.findByUserIdOrderByRepoUpdatedAtDesc(userId)) {
            repoNames.add(r.getName());
            if (r.getPrimaryLanguage() != null) ghLangs.add(r.getPrimaryLanguage());
            Map<String, Object> stack = r.getDetectedStack() != null ? r.getDetectedStack() : Map.of();
            if (stack.get("languages") instanceof List<?> l) l.forEach(x -> ghLangs.add(String.valueOf(x)));
            if (stack.get("technologies") instanceof List<?> t) t.forEach(x -> ghTechs.add(String.valueOf(x)));
            if (stack.get("frameworks") instanceof List<?> f) f.forEach(x -> ghTechs.add(String.valueOf(x)));
            if (stack.get("databases") instanceof List<?> d) d.forEach(x -> ghTechs.add(String.valueOf(x)));
            if (stack.get("deployment") instanceof List<?> dp) dp.forEach(x -> ghTechs.add(String.valueOf(x)));
            if (stack.get("testing") instanceof List<?> ts) ts.forEach(x -> ghTechs.add(String.valueOf(x)));
        }

        List<String> confirmed = userSkillRepository.findByUserIdOrderByCreatedAtDesc(userId).stream()
            .map(us -> us.getSkill().getName())
            .toList();

        Map<String, Integer> topics = new HashMap<>();
        for (CodingPlatformProfile cp : codingProfileRepository.findByUserId(userId)) {
            codingStatisticRepository.findTopByCodingProfileIdOrderBySnapshotDateDesc(cp.getId()).ifPresent(stat -> {
                if (stat.getTopicBreakdown() != null) {
                    stat.getTopicBreakdown().forEach((k, v) -> topics.merge(k, v, Integer::sum));
                }
            });
        }

        Map<String, Object> ev = new LinkedHashMap<>();
        ev.put("github_languages", new ArrayList<>(ghLangs));
        ev.put("github_technologies", new ArrayList<>(ghTechs));
        ev.put("github_repo_names", repoNames);
        ev.put("confirmed_skills", confirmed);
        ev.put("coding_topics", topics);
        ev.put("experience_years", profile != null && profile.getExperienceYears() != null ? profile.getExperienceYears().doubleValue() : null);
        return ev;
    }

    private Map<String, Object> buildMetadata(Map<String, Object> aiResp) {
        Map<String, Object> meta = new LinkedHashMap<>();
        meta.put("requiredLanguages", aiResp.getOrDefault("required_languages", List.of()));
        meta.put("requiredFrameworks", aiResp.getOrDefault("required_frameworks", List.of()));
        meta.put("requiredSkills", aiResp.getOrDefault("required_skills", List.of()));
        meta.put("preferredSkills", aiResp.getOrDefault("preferred_skills", List.of()));
        meta.put("toolsAndTechnologies", aiResp.getOrDefault("tools_and_technologies", List.of()));
        meta.put("responsibilities", aiResp.getOrDefault("responsibilities", List.of()));
        meta.put("importantKeywords", aiResp.getOrDefault("important_keywords", List.of()));
        meta.put("recommendedImprovements", aiResp.getOrDefault("recommended_improvements", List.of()));
        return meta;
    }

    @SuppressWarnings("unchecked")
    private void saveRequirements(JobDescription jd, Map<String, Object> aiResp) {
        List<Map<String, Object>> combined = new ArrayList<>();
        for (String key : List.of("matched_skills", "partially_matched_skills", "missing_skills", "insufficient_evidence_skills")) {
            if (aiResp.get(key) instanceof List<?> list) {
                for (Object item : list) {
                    if (item instanceof Map<?, ?> m) combined.add((Map<String, Object>) m);
                }
            }
        }
        for (Map<String, Object> m : combined) {
            JobSkillRequirement req = new JobSkillRequirement();
            req.setJobDescription(jd);
            req.setSkillName(truncate(str(m.get("skill")), 120));
            req.setRequirementType(truncate(str(m.getOrDefault("requirement_type", "REQUIRED")), 20));
            req.setCategory(truncate(str(m.get("category")), 60));
            requirementRepository.save(req);
        }
    }

    @SuppressWarnings("unchecked")
    private JobMatchReport createAndSaveReport(User user, JobDescription jd, Map<String, Object> aiResp, Map<String, Object> existingPrep) {
        JobMatchReport r = new JobMatchReport();
        r.setUser(user);
        r.setJobDescription(jd);
        double pct = aiResp.get("match_percentage") instanceof Number n ? n.doubleValue() : 0.0;
        r.setMatchPercentage(BigDecimal.valueOf(pct).setScale(2, RoundingMode.HALF_UP));
        r.setMatchedSkills((List<Map<String, Object>>) aiResp.getOrDefault("matched_skills", List.of()));
        r.setPartiallyMatchedSkills((List<Map<String, Object>>) aiResp.getOrDefault("partially_matched_skills", List.of()));
        r.setMissingSkills((List<Map<String, Object>>) aiResp.getOrDefault("missing_skills", List.of()));
        r.setInsufficientEvidenceSkills((List<Map<String, Object>>) aiResp.getOrDefault("insufficient_evidence_skills", List.of()));
        r.setExperienceGaps(str(aiResp.get("experience_gaps")));
        r.setAiSummary(str(aiResp.get("ai_summary")));
        r.setPreparationPlan(existingPrep);
        return matchReportRepository.save(r);
    }

    private JobReportResponse toResponse(JobDescription jd, JobMatchReport r) {
        return new JobReportResponse(
            jd.getId(),
            jd.getCompanyName(),
            jd.getJobTitle(),
            jd.getExperienceRequirements(),
            jd.getEducationRequirements(),
            r.getMatchPercentage(),
            r.getExperienceGaps(),
            r.getAiSummary(),
            jd.getExtractedMetadata() != null ? jd.getExtractedMetadata() : Map.of(),
            r.getMatchedSkills() != null ? r.getMatchedSkills() : List.of(),
            r.getPartiallyMatchedSkills() != null ? r.getPartiallyMatchedSkills() : List.of(),
            r.getMissingSkills() != null ? r.getMissingSkills() : List.of(),
            r.getInsufficientEvidenceSkills() != null ? r.getInsufficientEvidenceSkills() : List.of(),
            r.getPreparationPlan(),
            jd.getCreatedAt()
        );
    }

    private List<String> extractSkillNames(List<Map<String, Object>> list) {
        if (list == null) return List.of();
        return list.stream().map(m -> String.valueOf(m.getOrDefault("skill", ""))).filter(s -> !s.isBlank()).toList();
    }

    private JobDescription getOwnedJob(Long userId, Long jobId) {
        return jobDescriptionRepository.findByIdAndUserId(jobId, userId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "JOB_NOT_FOUND", "Job analysis not found."));
    }

    private String blankToNull(String s) { return (s == null || s.isBlank()) ? null : s.trim(); }
    private String str(Object o) { return o == null ? "" : String.valueOf(o); }
    private String truncate(String s, int max) { return s.length() <= max ? s : s.substring(0, max); }
}
