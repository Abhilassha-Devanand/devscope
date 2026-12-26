package com.devscope.entity;

import com.devscope.entity.enums.EvidenceStatus;
import com.devscope.entity.enums.ProficiencyLevel;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(
    name = "user_skills",
    uniqueConstraints = @UniqueConstraint(name = "uk_user_skills_user_skill", columnNames = {"user_id", "skill_id"})
)
public class UserSkill {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "skill_id", nullable = false)
    private Skill skill;

    @Enumerated(EnumType.STRING)
    @Column(name = "evidence_status", nullable = false, length = 30)
    private EvidenceStatus evidenceStatus = EvidenceStatus.SELF_REPORTED;

    @Enumerated(EnumType.STRING)
    @Column(name = "proficiency_level", nullable = false, length = 30)
    private ProficiencyLevel proficiencyLevel = ProficiencyLevel.INTERMEDIATE;

    @Column(name = "estimated_score", precision = 5, scale = 2)
    private BigDecimal estimatedScore;

    @Column(name = "years_used", precision = 4, scale = 1)
    private BigDecimal yearsUsed;

    @Column(name = "is_user_confirmed", nullable = false)
    private boolean isUserConfirmed = true;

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
    public Skill getSkill() { return skill; }
    public void setSkill(Skill skill) { this.skill = skill; }
    public EvidenceStatus getEvidenceStatus() { return evidenceStatus; }
    public void setEvidenceStatus(EvidenceStatus evidenceStatus) { this.evidenceStatus = evidenceStatus; }
    public ProficiencyLevel getProficiencyLevel() { return proficiencyLevel; }
    public void setProficiencyLevel(ProficiencyLevel proficiencyLevel) { this.proficiencyLevel = proficiencyLevel; }
    public BigDecimal getEstimatedScore() { return estimatedScore; }
    public void setEstimatedScore(BigDecimal estimatedScore) { this.estimatedScore = estimatedScore; }
    public BigDecimal getYearsUsed() { return yearsUsed; }
    public void setYearsUsed(BigDecimal yearsUsed) { this.yearsUsed = yearsUsed; }
    public boolean isUserConfirmed() { return isUserConfirmed; }
    public void setUserConfirmed(boolean userConfirmed) { isUserConfirmed = userConfirmed; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
