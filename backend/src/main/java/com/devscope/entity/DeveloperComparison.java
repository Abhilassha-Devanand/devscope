package com.devscope.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.Map;

@Entity
@Table(name = "developer_comparisons")
public class DeveloperComparison {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "compared_target_type", nullable = false, length = 30)
    private String comparedTargetType;

    @Column(name = "compared_identifier", nullable = false, length = 150)
    private String comparedIdentifier;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "comparison_snapshot", columnDefinition = "json")
    private Map<String, Object> comparisonSnapshot;

    @Column(name = "ai_summary", columnDefinition = "TEXT")
    private String aiSummary;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    void onCreate() {
        this.createdAt = Instant.now();
    }

    public Long getId() { return id; }
    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }
    public String getComparedTargetType() { return comparedTargetType; }
    public void setComparedTargetType(String comparedTargetType) { this.comparedTargetType = comparedTargetType; }
    public String getComparedIdentifier() { return comparedIdentifier; }
    public void setComparedIdentifier(String comparedIdentifier) { this.comparedIdentifier = comparedIdentifier; }
    public Map<String, Object> getComparisonSnapshot() { return comparisonSnapshot; }
    public void setComparisonSnapshot(Map<String, Object> comparisonSnapshot) { this.comparisonSnapshot = comparisonSnapshot; }
    public String getAiSummary() { return aiSummary; }
    public void setAiSummary(String aiSummary) { this.aiSummary = aiSummary; }
    public Instant getCreatedAt() { return createdAt; }
}
