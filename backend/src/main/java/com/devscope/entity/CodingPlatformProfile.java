package com.devscope.entity;

import com.devscope.entity.enums.PlatformType;
import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(
    name = "coding_platform_profiles",
    uniqueConstraints = @UniqueConstraint(name = "uk_coding_profile_user_platform", columnNames = {"user_id", "platform"})
)
public class CodingPlatformProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private PlatformType platform;

    @Column(nullable = false, length = 120)
    private String handle;

    @Column(name = "current_rating")
    private Integer currentRating;

    @Column(name = "max_rating")
    private Integer maxRating;

    @Column(name = "rank_label", length = 80)
    private String rankLabel;

    @Column(name = "global_ranking")
    private Integer globalRanking;

    @Column(name = "data_availability", nullable = false, length = 30)
    private String dataAvailability = "UNAVAILABLE";

    @Column(name = "last_synced_at")
    private Instant lastSyncedAt;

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
    public PlatformType getPlatform() { return platform; }
    public void setPlatform(PlatformType platform) { this.platform = platform; }
    public String getHandle() { return handle; }
    public void setHandle(String handle) { this.handle = handle; }
    public Integer getCurrentRating() { return currentRating; }
    public void setCurrentRating(Integer currentRating) { this.currentRating = currentRating; }
    public Integer getMaxRating() { return maxRating; }
    public void setMaxRating(Integer maxRating) { this.maxRating = maxRating; }
    public String getRankLabel() { return rankLabel; }
    public void setRankLabel(String rankLabel) { this.rankLabel = rankLabel; }
    public Integer getGlobalRanking() { return globalRanking; }
    public void setGlobalRanking(Integer globalRanking) { this.globalRanking = globalRanking; }
    public String getDataAvailability() { return dataAvailability; }
    public void setDataAvailability(String dataAvailability) { this.dataAvailability = dataAvailability; }
    public Instant getLastSyncedAt() { return lastSyncedAt; }
    public void setLastSyncedAt(Instant lastSyncedAt) { this.lastSyncedAt = lastSyncedAt; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
