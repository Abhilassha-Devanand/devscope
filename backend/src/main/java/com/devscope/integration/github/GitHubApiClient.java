package com.devscope.integration.github;

import com.devscope.exception.ApiException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.*;

@Component
public class GitHubApiClient {

    private static final Logger log = LoggerFactory.getLogger(GitHubApiClient.class);

    private final RestClient apiClient;
    private final RestClient oauthClient;
    private final ObjectMapper objectMapper;
    private final String clientId;
    private final String clientSecret;
    private final String redirectUri;
    private final String fallbackPublicToken;

    public GitHubApiClient(
        @Value("${app.github.api-base-url:https://api.github.com}") String apiBaseUrl,
        @Value("${app.github.client-id:}") String clientId,
        @Value("${app.github.client-secret:}") String clientSecret,
        @Value("${app.github.redirect-uri:http://localhost:8080/api/github/callback}") String redirectUri,
        @Value("${app.github.public-api-token:}") String fallbackPublicToken,
        ObjectMapper objectMapper
    ) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(5000);
        factory.setReadTimeout(12000);
        this.apiClient = RestClient.builder()
            .baseUrl(apiBaseUrl)
            .requestFactory(factory)
            .defaultHeader("Accept", "application/vnd.github+json")
            .defaultHeader("X-GitHub-Api-Version", "2022-11-28")
            .defaultHeader("User-Agent", "DevScope-Platform/0.2")
            .build();
        this.oauthClient = RestClient.builder()
            .baseUrl("https://github.com")
            .requestFactory(factory)
            .defaultHeader("Accept", MediaType.APPLICATION_JSON_VALUE)
            .defaultHeader("User-Agent", "DevScope-Platform/0.2")
            .build();
        this.objectMapper = objectMapper;
        this.clientId = clientId == null ? "" : clientId.trim();
        this.clientSecret = clientSecret == null ? "" : clientSecret.trim();
        this.redirectUri = redirectUri;
        this.fallbackPublicToken = fallbackPublicToken == null ? "" : fallbackPublicToken.trim();
    }

    public boolean hasFallbackPublicToken() {
        return !fallbackPublicToken.isEmpty();
    }

    public boolean isOAuthConfigured() {
        return !clientId.isEmpty() && !clientSecret.isEmpty()
            && !clientId.equalsIgnoreCase("not-configured")
            && !clientSecret.equalsIgnoreCase("not-configured");
    }

    public String buildAuthorizationUrl(String state) {
        return "https://github.com/login/oauth/authorize"
            + "?client_id=" + urlEncode(clientId)
            + "&redirect_uri=" + urlEncode(redirectUri)
            + "&scope=" + urlEncode("read:user user:email repo")
            + "&state=" + urlEncode(state);
    }

    public record OAuthTokenResult(String accessToken, String tokenType, String scopes) {}

    public OAuthTokenResult exchangeCodeForToken(String code) {
        Map<String, String> payload = Map.of(
            "client_id", clientId,
            "client_secret", clientSecret,
            "code", code,
            "redirect_uri", redirectUri
        );
        try {
            JsonNode node = oauthClient.post()
                .uri("/login/oauth/access_token")
                .contentType(MediaType.APPLICATION_JSON)
                .body(payload)
                .retrieve()
                .body(JsonNode.class);
            if (node == null || !node.hasNonNull("access_token")) {
                String err = node != null && node.has("error_description")
                    ? node.get("error_description").asText()
                    : "GitHub did not return an access token.";
                throw new ApiException(HttpStatus.BAD_GATEWAY, "GITHUB_OAUTH_ERROR", err);
            }
            return new OAuthTokenResult(
                node.get("access_token").asText(),
                node.path("token_type").asText("bearer"),
                node.path("scope").asText("")
            );
        } catch (ApiException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "GITHUB_OAUTH_ERROR", "Failed to exchange GitHub OAuth code: " + ex.getMessage());
        }
    }

    public record GitHubUserInfo(Long id, String login, String htmlUrl, int publicRepos) {}

    public GitHubUserInfo fetchAuthenticatedUser(String oauthToken) {
        JsonNode node = getJson("/user", oauthToken);
        return new GitHubUserInfo(
            node.path("id").asLong(),
            node.path("login").asText(),
            node.path("html_url").asText(),
            node.path("public_repos").asInt(0)
        );
    }

    public GitHubUserInfo fetchPublicUser(String username) {
        JsonNode node = getJson("/users/" + urlEncode(username), effectiveToken(null));
        return new GitHubUserInfo(
            node.path("id").asLong(),
            node.path("login").asText(),
            node.path("html_url").asText(),
            node.path("public_repos").asInt(0)
        );
    }

    public record RepoData(
        Long externalId,
        String name,
        String fullName,
        String description,
        String primaryLanguage,
        String htmlUrl,
        boolean isPrivate,
        boolean isFork,
        String defaultBranch,
        int starsCount,
        int forksCount,
        int openIssuesCount,
        Instant updatedAt,
        List<String> topics
    ) {}

    public List<RepoData> fetchRepositories(String username, String oauthToken) {
        String uri = (oauthToken != null && !oauthToken.isBlank())
            ? "/user/repos?per_page=100&sort=updated&affiliation=owner,collaborator"
            : "/users/" + urlEncode(username) + "/repos?per_page=100&sort=updated&type=owner";
        JsonNode arr = getJson(uri, effectiveToken(oauthToken));
        if (arr == null || !arr.isArray()) {
            return List.of();
        }
        List<RepoData> repos = new ArrayList<>();
        for (JsonNode n : arr) {
            List<String> topics = new ArrayList<>();
            JsonNode topicsNode = n.path("topics");
            if (topicsNode.isArray()) {
                topicsNode.forEach(t -> topics.add(t.asText()));
            }
            Instant updated = null;
            String updatedStr = n.path("pushed_at").asText(n.path("updated_at").asText(""));
            if (!updatedStr.isBlank()) {
                try {
                    updated = Instant.parse(updatedStr);
                } catch (Exception ignored) {}
            }
            repos.add(new RepoData(
                n.path("id").asLong(),
                n.path("name").asText(),
                n.path("full_name").asText(),
                n.path("description").isNull() ? null : n.path("description").asText(null),
                n.path("language").isNull() ? null : n.path("language").asText(null),
                n.path("html_url").asText(),
                n.path("private").asBoolean(false),
                n.path("fork").asBoolean(false),
                n.path("default_branch").asText("main"),
                n.path("stargazers_count").asInt(0),
                n.path("forks_count").asInt(0),
                n.path("open_issues_count").asInt(0),
                updated,
                topics
            ));
        }
        return repos;
    }

    public Map<String, Long> fetchLanguages(String fullName, String oauthToken) {
        try {
            JsonNode node = getJson("/repos/" + fullName + "/languages", effectiveToken(oauthToken));
            Map<String, Long> map = new LinkedHashMap<>();
            if (node != null && node.isObject()) {
                node.fields().forEachRemaining(e -> map.put(e.getKey(), e.getValue().asLong(0)));
            }
            return map;
        } catch (Exception ex) {
            log.debug("Language fetch skipped for {}: {}", fullName, ex.getMessage());
            return Map.of();
        }
    }

    public record CommitSummary(String sha, Instant date) {}

    public List<CommitSummary> fetchRecentCommits(String fullName, String oauthToken) {
        try {
            JsonNode arr = getJson("/repos/" + fullName + "/commits?per_page=100", effectiveToken(oauthToken));
            if (arr == null || !arr.isArray()) return List.of();
            List<CommitSummary> list = new ArrayList<>();
            for (JsonNode n : arr) {
                String sha = n.path("sha").asText("");
                String dateStr = n.path("commit").path("author").path("date").asText("");
                Instant date = null;
                if (!dateStr.isBlank()) {
                    try {
                        date = Instant.parse(dateStr);
                    } catch (Exception ignored) {}
                }
                if (date != null) {
                    list.add(new CommitSummary(sha, date));
                }
            }
            return list;
        } catch (Exception ex) {
            log.debug("Commit fetch skipped for {}: {}", fullName, ex.getMessage());
            return List.of();
        }
    }

    public record PullRequestData(int number, String title, String state, String htmlUrl, Instant createdAt, Instant mergedAt) {}

    public List<PullRequestData> fetchPullRequests(String fullName, String oauthToken) {
        try {
            JsonNode arr = getJson("/repos/" + fullName + "/pulls?state=all&per_page=30", effectiveToken(oauthToken));
            if (arr == null || !arr.isArray()) return List.of();
            List<PullRequestData> list = new ArrayList<>();
            for (JsonNode n : arr) {
                Instant created = parseInstant(n.path("created_at").asText(""));
                Instant merged = parseInstant(n.path("merged_at").asText(""));
                String state = merged != null ? "merged" : n.path("state").asText("open");
                list.add(new PullRequestData(
                    n.path("number").asInt(),
                    truncate(n.path("title").asText(""), 490),
                    state,
                    n.path("html_url").asText(null),
                    created,
                    merged
                ));
            }
            return list;
        } catch (Exception ex) {
            log.debug("PR fetch skipped for {}: {}", fullName, ex.getMessage());
            return List.of();
        }
    }

    public List<String> fetchRootFiles(String fullName, String oauthToken) {
        try {
            JsonNode arr = getJson("/repos/" + fullName + "/contents", effectiveToken(oauthToken));
            if (arr == null || !arr.isArray()) return List.of();
            List<String> names = new ArrayList<>();
            for (JsonNode n : arr) {
                names.add(n.path("name").asText());
            }
            return names;
        } catch (Exception ex) {
            log.debug("Contents fetch skipped for {}: {}", fullName, ex.getMessage());
            return List.of();
        }
    }

    public String fetchReadmeExcerpt(String fullName, String oauthToken) {
        try {
            JsonNode node = getJson("/repos/" + fullName + "/readme", effectiveToken(oauthToken));
            if (node == null || !node.hasNonNull("content")) return null;
            String encoded = node.get("content").asText().replaceAll("\\s+", "");
            byte[] decoded = Base64.getDecoder().decode(encoded);
            String raw = new String(decoded, StandardCharsets.UTF_8).trim();
            return truncate(raw, 1500);
        } catch (Exception ex) {
            return null;
        }
    }

    private JsonNode getJson(String uri, String token) {
        try {
            RestClient.RequestHeadersSpec<?> req = apiClient.get().uri(uri);
            if (token != null && !token.isBlank()) {
                req = req.header("Authorization", "Bearer " + token);
            }
            ResponseEntity<String> resp = req.retrieve().toEntity(String.class);
            if (resp.getBody() == null || resp.getBody().isBlank()) {
                return objectMapper.createObjectNode();
            }
            return objectMapper.readTree(resp.getBody());
        } catch (HttpClientErrorException ex) {
            if (ex.getStatusCode() == HttpStatus.NOT_FOUND) {
                throw new ApiException(HttpStatus.NOT_FOUND, "GITHUB_NOT_FOUND", "GitHub user or resource not found.");
            }
            if (ex.getStatusCode() == HttpStatus.FORBIDDEN || ex.getStatusCode() == HttpStatus.TOO_MANY_REQUESTS) {
                String body = ex.getResponseBodyAsString();
                if (body.toLowerCase().contains("rate limit")) {
                    String resetInfo = "";
                    try {
                        String resetHeader = ex.getResponseHeaders() != null
                            ? ex.getResponseHeaders().getFirst("X-RateLimit-Reset")
                            : null;
                        if (resetHeader != null && !resetHeader.isBlank()) {
                            long resetEpoch = Long.parseLong(resetHeader.trim());
                            long minsLeft = Math.max(1, (resetEpoch - Instant.now().getEpochSecond() + 59) / 60);
                            resetInfo = " Resets in ~" + minsLeft + " min.";
                        }
                    } catch (Exception ignored) {}
                    throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "GITHUB_RATE_LIMITED",
                        "GitHub unauthenticated API rate limit (60 req/hr) reached." + resetInfo
                        + " Use a read-only Personal Access Token or GitHub OAuth for 5,000 req/hr.");
                }
            }
            if (ex.getStatusCode() == HttpStatus.UNAUTHORIZED) {
                throw new ApiException(HttpStatus.UNAUTHORIZED, "GITHUB_UNAUTHORIZED",
                    "GitHub token is invalid or expired. Please reconnect your GitHub account.");
            }
            throw new ApiException(HttpStatus.BAD_GATEWAY, "GITHUB_API_ERROR",
                "GitHub API returned " + ex.getStatusCode().value() + ".");
        } catch (ApiException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "GITHUB_API_ERROR",
                "Could not reach GitHub API: " + ex.getMessage());
        }
    }

    private String effectiveToken(String oauthToken) {
        if (oauthToken != null && !oauthToken.isBlank()) return oauthToken;
        return fallbackPublicToken;
    }

    private Instant parseInstant(String value) {
        if (value == null || value.isBlank() || value.equals("null")) return null;
        try {
            return Instant.parse(value);
        } catch (Exception ex) {
            return null;
        }
    }

    private String truncate(String s, int max) {
        if (s == null) return null;
        return s.length() <= max ? s : s.substring(0, max) + "…";
    }

    private String urlEncode(String s) {
        return java.net.URLEncoder.encode(s, StandardCharsets.UTF_8);
    }
}
