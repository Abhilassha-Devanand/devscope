package com.devscope.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.Map;

@Entity
@Table(
    name = "github_repositories",
    uniqueConstraints = @UniqueConstraint(name = "uk_github_repo_user_ext", columnNames = {"user_id", "external_repo_id"})
)
public class GitHubRepository {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "external_repo_id", nullable = false)
    private Long externalRepoId;

    @Column(nullable = false, length = 200)
    private String name;

    @Column(name = "full_name", nullable = false, length = 300)
    private String fullName;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(name = "primary_language", length = 80)
    private String primaryLanguage;

    @Column(name = "html_url", nullable = false, length = 500)
    private String htmlUrl;

    @Column(name = "is_private", nullable = false)
    private boolean isPrivate = false;

    @Column(name = "is_fork", nullable = false)
    private boolean isFork = false;

    @Column(name = "default_branch", length = 100)
    private String defaultBranch;

    @Column(name = "stars_count", nullable = false)
    private int starsCount = 0;

    @Column(name = "forks_count", nullable = false)
    private int forksCount = 0;

    @Column(name = "open_issues_count", nullable = false)
    private int openIssuesCount = 0;

    @Column(name = "commit_count", nullable = false)
    private int commitCount = 0;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "detected_stack", columnDefinition = "json")
    private Map<String, Object> detectedStack;

    @Column(name = "readme_excerpt", columnDefinition = "TEXT")
    private String readmeExcerpt;

    @Column(name = "repo_updated_at")
    private Instant repoUpdatedAt;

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
    public Long getExternalRepoId() { return externalRepoId; }
    public void setExternalRepoId(Long externalRepoId) { this.externalRepoId = externalRepoId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getPrimaryLanguage() { return primaryLanguage; }
    public void setPrimaryLanguage(String primaryLanguage) { this.primaryLanguage = primaryLanguage; }
    public String getHtmlUrl() { return htmlUrl; }
    public void setHtmlUrl(String htmlUrl) { this.htmlUrl = htmlUrl; }
    public boolean isPrivate() { return isPrivate; }
    public void setPrivate(boolean aPrivate) { isPrivate = aPrivate; }
    public boolean isFork() { return isFork; }
    public void setFork(boolean fork) { isFork = fork; }
    public String getDefaultBranch() { return defaultBranch; }
    public void setDefaultBranch(String defaultBranch) { this.defaultBranch = defaultBranch; }
    public int getStarsCount() { return starsCount; }
    public void setStarsCount(int starsCount) { this.starsCount = starsCount; }
    public int getForksCount() { return forksCount; }
    public void setForksCount(int forksCount) { this.forksCount = forksCount; }
    public int getOpenIssuesCount() { return openIssuesCount; }
    public void setOpenIssuesCount(int openIssuesCount) { this.openIssuesCount = openIssuesCount; }
    public int getCommitCount() { return commitCount; }
    public void setCommitCount(int commitCount) { this.commitCount = commitCount; }
    public Map<String, Object> getDetectedStack() { return detectedStack; }
    public void setDetectedStack(Map<String, Object> detectedStack) { this.detectedStack = detectedStack; }
    public String getReadmeExcerpt() { return readmeExcerpt; }
    public void setReadmeExcerpt(String readmeExcerpt) { this.readmeExcerpt = readmeExcerpt; }
    public Instant getRepoUpdatedAt() { return repoUpdatedAt; }
    public void setRepoUpdatedAt(Instant repoUpdatedAt) { this.repoUpdatedAt = repoUpdatedAt; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
