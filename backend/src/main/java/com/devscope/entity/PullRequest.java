package com.devscope.entity;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(
    name = "pull_requests",
    uniqueConstraints = @UniqueConstraint(name = "uk_pr_repo_num", columnNames = {"repository_id", "external_pr_number"})
)
public class PullRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "repository_id", nullable = false)
    private GitHubRepository repository;

    @Column(name = "external_pr_number", nullable = false)
    private int externalPrNumber;

    @Column(nullable = false, length = 500)
    private String title;

    @Column(nullable = false, length = 20)
    private String state;

    @Column(name = "html_url", length = 500)
    private String htmlUrl;

    @Column(name = "pr_created_at")
    private Instant prCreatedAt;

    @Column(name = "pr_merged_at")
    private Instant prMergedAt;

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
    public GitHubRepository getRepository() { return repository; }
    public void setRepository(GitHubRepository repository) { this.repository = repository; }
    public int getExternalPrNumber() { return externalPrNumber; }
    public void setExternalPrNumber(int externalPrNumber) { this.externalPrNumber = externalPrNumber; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getState() { return state; }
    public void setState(String state) { this.state = state; }
    public String getHtmlUrl() { return htmlUrl; }
    public void setHtmlUrl(String htmlUrl) { this.htmlUrl = htmlUrl; }
    public Instant getPrCreatedAt() { return prCreatedAt; }
    public void setPrCreatedAt(Instant prCreatedAt) { this.prCreatedAt = prCreatedAt; }
    public Instant getPrMergedAt() { return prMergedAt; }
    public void setPrMergedAt(Instant prMergedAt) { this.prMergedAt = prMergedAt; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
