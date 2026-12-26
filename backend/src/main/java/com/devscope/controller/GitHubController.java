package com.devscope.controller;

import com.devscope.dto.common.MessageResponse;
import com.devscope.dto.github.*;
import com.devscope.security.SecurityUtils;
import com.devscope.service.GitHubService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/github")
@Tag(name = "GitHub Intelligence", description = "OAuth2 & public GitHub integration, sync, analytics, and project intelligence")
public class GitHubController {

    private final GitHubService gitHubService;

    public GitHubController(GitHubService gitHubService) {
        this.gitHubService = gitHubService;
    }

    @GetMapping("/status")
    @Operation(summary = "Get current GitHub connection status")
    public ResponseEntity<GitHubStatusDto> status() {
        return ResponseEntity.ok(gitHubService.getStatus(SecurityUtils.getCurrentUserId()));
    }

    @GetMapping("/connect")
    @Operation(summary = "Initiate GitHub OAuth 2.0 connection")
    public ResponseEntity<GitHubOAuthUrlResponse> connectOAuth() {
        return ResponseEntity.ok(gitHubService.initiateOAuth(SecurityUtils.getCurrentUserId()));
    }

    @GetMapping("/callback")
    @Operation(summary = "Handle GitHub OAuth 2.0 callback redirect")
    public ResponseEntity<Void> callback(@RequestParam String code, @RequestParam String state) {
        String redirectUrl = gitHubService.handleOAuthCallback(code, state);
        return ResponseEntity.status(HttpStatus.FOUND).location(URI.create(redirectUrl)).build();
    }

    @PostMapping("/connect-public")
    @Operation(summary = "Connect a public GitHub username and synchronize real public repository data")
    public ResponseEntity<GitHubAnalyticsResponse> connectPublic(@Valid @RequestBody ConnectPublicGitHubRequest request) {
        return ResponseEntity.ok(gitHubService.connectPublicUsername(SecurityUtils.getCurrentUserId(), request.username()));
    }

    @PostMapping("/connect-token")
    @Operation(summary = "Connect using a GitHub Personal Access Token (encrypted with AES-256-GCM at rest)")
    public ResponseEntity<GitHubAnalyticsResponse> connectToken(@Valid @RequestBody ConnectTokenGitHubRequest request) {
        return ResponseEntity.ok(gitHubService.connectWithToken(SecurityUtils.getCurrentUserId(), request.token()));
    }

    @PostMapping("/sync")
    @Operation(summary = "Re-synchronize GitHub repositories, languages, commits, PRs, and project intelligence")
    public ResponseEntity<GitHubAnalyticsResponse> sync() {
        return ResponseEntity.ok(gitHubService.sync(SecurityUtils.getCurrentUserId()));
    }

    @DeleteMapping("/disconnect")
    @Operation(summary = "Disconnect GitHub account and remove stored OAuth tokens and synced repos")
    public ResponseEntity<MessageResponse> disconnect() {
        gitHubService.disconnect(SecurityUtils.getCurrentUserId());
        return ResponseEntity.ok(new MessageResponse("GitHub account disconnected and synced data cleared."));
    }

    @GetMapping("/analytics")
    @Operation(summary = "Get aggregated GitHub statistics, language distribution, commit activity, and repositories")
    public ResponseEntity<GitHubAnalyticsResponse> analytics() {
        return ResponseEntity.ok(gitHubService.getAnalytics(SecurityUtils.getCurrentUserId()));
    }

    @GetMapping("/repositories")
    @Operation(summary = "List synced GitHub repositories with optional search and language filter")
    public ResponseEntity<List<GitHubRepositoryDto>> repositories(
        @RequestParam(required = false) String search,
        @RequestParam(required = false) String language
    ) {
        return ResponseEntity.ok(gitHubService.getRepositories(SecurityUtils.getCurrentUserId(), search, language));
    }

    @GetMapping("/repositories/{repoId}")
    @Operation(summary = "Get detailed Project Intelligence report for a single repository")
    public ResponseEntity<GitHubRepositoryDetailDto> repositoryDetail(@PathVariable Long repoId) {
        return ResponseEntity.ok(gitHubService.getRepositoryDetail(SecurityUtils.getCurrentUserId(), repoId));
    }
}
