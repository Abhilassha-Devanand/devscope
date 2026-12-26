package com.devscope.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;

@Entity
@Table(name = "job_match_reports")
public class JobMatchReport {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "job_description_id", nullable = false)
    private JobDescription jobDescription;

    @Column(name = "match_percentage", nullable = false, precision = 5, scale = 2)
    private BigDecimal matchPercentage = BigDecimal.ZERO;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "matched_skills", columnDefinition = "json")
    private List<Map<String, Object>> matchedSkills;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "partially_matched_skills", columnDefinition = "json")
    private List<Map<String, Object>> partiallyMatchedSkills;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "missing_skills", columnDefinition = "json")
    private List<Map<String, Object>> missingSkills;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "insufficient_evidence_skills", columnDefinition = "json")
    private List<Map<String, Object>> insufficientEvidenceSkills;

    @Column(name = "experience_gaps", columnDefinition = "TEXT")
    private String experienceGaps;

    @Column(name = "ai_summary", columnDefinition = "TEXT")
    private String aiSummary;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "preparation_plan", columnDefinition = "json")
    private Map<String, Object> preparationPlan;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        this.updatedAt = Instant.now();
    }

    public Long getId() { return id; }
    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }
    public JobDescription getJobDescription() { return jobDescription; }
    public void setJobDescription(JobDescription jobDescription) { this.jobDescription = jobDescription; }
    public BigDecimal getMatchPercentage() { return matchPercentage; }
    public void setMatchPercentage(BigDecimal matchPercentage) { this.matchPercentage = matchPercentage; }
    public List<Map<String, Object>> getMatchedSkills() { return matchedSkills; }
    public void setMatchedSkills(List<Map<String, Object>> matchedSkills) { this.matchedSkills = matchedSkills; }
    public List<Map<String, Object>> getPartiallyMatchedSkills() { return partiallyMatchedSkills; }
    public void setPartiallyMatchedSkills(List<Map<String, Object>> partiallyMatchedSkills) { this.partiallyMatchedSkills = partiallyMatchedSkills; }
    public List<Map<String, Object>> getMissingSkills() { return missingSkills; }
    public void setMissingSkills(List<Map<String, Object>> missingSkills) { this.missingSkills = missingSkills; }
    public List<Map<String, Object>> getInsufficientEvidenceSkills() { return insufficientEvidenceSkills; }
    public void setInsufficientEvidenceSkills(List<Map<String, Object>> insufficientEvidenceSkills) { this.insufficientEvidenceSkills = insufficientEvidenceSkills; }
    public String getExperienceGaps() { return experienceGaps; }
    public void setExperienceGaps(String experienceGaps) { this.experienceGaps = experienceGaps; }
    public String getAiSummary() { return aiSummary; }
    public void setAiSummary(String aiSummary) { this.aiSummary = aiSummary; }
    public Map<String, Object> getPreparationPlan() { return preparationPlan; }
    public void setPreparationPlan(Map<String, Object> preparationPlan) { this.preparationPlan = preparationPlan; }
    public Instant getCreatedAt() { return createdAt; }
}
