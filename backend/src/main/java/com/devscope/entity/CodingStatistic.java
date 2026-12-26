package com.devscope.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Entity
@Table(
    name = "coding_statistics",
    uniqueConstraints = @UniqueConstraint(name = "uk_coding_stats_profile_date", columnNames = {"coding_profile_id", "snapshot_date"})
)
public class CodingStatistic {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "coding_profile_id", nullable = false)
    private CodingPlatformProfile codingProfile;

    @Column(name = "total_solved", nullable = false)
    private int totalSolved = 0;

    @Column(name = "easy_solved")
    private Integer easySolved;

    @Column(name = "medium_solved")
    private Integer mediumSolved;

    @Column(name = "hard_solved")
    private Integer hardSolved;

    @Column(name = "contests_participated")
    private Integer contestsParticipated;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "topic_breakdown", columnDefinition = "json")
    private Map<String, Integer> topicBreakdown;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "rating_history", columnDefinition = "json")
    private List<Map<String, Object>> ratingHistory;

    @Column(name = "snapshot_date", nullable = false)
    private LocalDate snapshotDate;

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
    public CodingPlatformProfile getCodingProfile() { return codingProfile; }
    public void setCodingProfile(CodingPlatformProfile codingProfile) { this.codingProfile = codingProfile; }
    public int getTotalSolved() { return totalSolved; }
    public void setTotalSolved(int totalSolved) { this.totalSolved = totalSolved; }
    public Integer getEasySolved() { return easySolved; }
    public void setEasySolved(Integer easySolved) { this.easySolved = easySolved; }
    public Integer getMediumSolved() { return mediumSolved; }
    public void setMediumSolved(Integer mediumSolved) { this.mediumSolved = mediumSolved; }
    public Integer getHardSolved() { return hardSolved; }
    public void setHardSolved(Integer hardSolved) { this.hardSolved = hardSolved; }
    public Integer getContestsParticipated() { return contestsParticipated; }
    public void setContestsParticipated(Integer contestsParticipated) { this.contestsParticipated = contestsParticipated; }
    public Map<String, Integer> getTopicBreakdown() { return topicBreakdown; }
    public void setTopicBreakdown(Map<String, Integer> topicBreakdown) { this.topicBreakdown = topicBreakdown; }
    public List<Map<String, Object>> getRatingHistory() { return ratingHistory; }
    public void setRatingHistory(List<Map<String, Object>> ratingHistory) { this.ratingHistory = ratingHistory; }
    public LocalDate getSnapshotDate() { return snapshotDate; }
    public void setSnapshotDate(LocalDate snapshotDate) { this.snapshotDate = snapshotDate; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
