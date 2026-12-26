package com.devscope.integration.coding;

import com.devscope.exception.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Independent integration service for GeeksforGeeks public profile pages.
 * Extracts publicly embedded profile summary fields honestly; gracefully
 * signals PARTIAL_DATA or SYNC_FAILED if GFG changes layout or blocks access.
 */
@Component
public class GeeksforGeeksApiClient {

    private static final Pattern TOTAL_SOLVED_PATTERN = Pattern.compile("total_problems_solved\\\\?\"\\s*:\\s*(\\d+)");
    private static final Pattern CODING_SCORE_PATTERN = Pattern.compile("\"score\\\\?\"\\s*:\\s*(\\d+)");
    private static final Pattern MONTHLY_SCORE_PATTERN = Pattern.compile("monthly_score\\\\?\"\\s*:\\s*(\\d+)");
    private static final Pattern LONGEST_STREAK_PATTERN = Pattern.compile("pod_solved_longest_streak\\\\?\"\\s*:\\s*(\\d+)");
    private static final Pattern CURRENT_STREAK_PATTERN = Pattern.compile("pod_solved_current_streak\\\\?\"\\s*:\\s*(\\d+)");
    private static final Pattern INSTITUTE_RANK_PATTERN = Pattern.compile("institute_rank\\\\?\"\\s*:\\s*\\\\?\"([^\"\\\\]*)");

    private final RestClient restClient;

    public GeeksforGeeksApiClient() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(5000);
        factory.setReadTimeout(12000);
        this.restClient = RestClient.builder()
            .baseUrl("https://www.geeksforgeeks.org")
            .requestFactory(factory)
            .defaultHeader("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36")
            .defaultHeader("Accept", "text/html,application/xhtml+xml")
            .build();
    }

    public record GeeksforGeeksProfileData(
        String handle,
        int totalSolved,
        Integer codingScore,
        String rankLabel,
        Map<String, Integer> highlights,
        boolean partialData
    ) {}

    public GeeksforGeeksProfileData fetchProfile(String rawHandle) {
        String handle = rawHandle.trim();
        String encoded = URLEncoder.encode(handle, StandardCharsets.UTF_8);

        String html;
        try {
            html = restClient.get()
                .uri("/user/" + encoded + "/")
                .retrieve()
                .body(String.class);
        } catch (Exception ex) {
            throw new ApiException(HttpStatus.NOT_FOUND, "GFG_NOT_FOUND",
                "Could not load GeeksforGeeks profile '" + handle + "'. Check the profile URL/username or use manual override.");
        }

        if (html == null || html.isBlank() || html.contains("404 - Page Not Found") || html.contains("User not found")) {
            throw new ApiException(HttpStatus.NOT_FOUND, "GFG_NOT_FOUND",
                "GeeksforGeeks profile '" + handle + "' was not found.");
        }

        Integer totalSolved = extractInt(TOTAL_SOLVED_PATTERN, html);
        Integer codingScore = extractInt(CODING_SCORE_PATTERN, html);
        Integer monthlyScore = extractInt(MONTHLY_SCORE_PATTERN, html);
        Integer longestStreak = extractInt(LONGEST_STREAK_PATTERN, html);
        Integer currentStreak = extractInt(CURRENT_STREAK_PATTERN, html);
        String instituteRank = extractString(INSTITUTE_RANK_PATTERN, html);

        if (totalSolved == null && codingScore == null) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "GFG_PARSE_UNAVAILABLE",
                "GeeksforGeeks profile page loaded, but public stats were not exposed in the expected format. Use manual override to record stats.");
        }

        Map<String, Integer> highlights = new LinkedHashMap<>();
        if (monthlyScore != null && monthlyScore > 0) highlights.put("Monthly Score", monthlyScore);
        if (longestStreak != null && longestStreak > 0) highlights.put("Longest POTD Streak", longestStreak);
        if (currentStreak != null && currentStreak > 0) highlights.put("Current POTD Streak", currentStreak);

        String rankLabel = (instituteRank != null && !instituteRank.isBlank())
            ? "Institute Rank #" + instituteRank
            : "Public Profile";

        boolean partial = (totalSolved == null || codingScore == null);

        return new GeeksforGeeksProfileData(
            handle,
            totalSolved != null ? totalSolved : 0,
            codingScore,
            rankLabel,
            highlights,
            partial
        );
    }

    private Integer extractInt(Pattern pattern, String text) {
        Matcher m = pattern.matcher(text);
        if (m.find()) {
            try {
                return Integer.parseInt(m.group(1));
            } catch (NumberFormatException ignored) {}
        }
        return null;
    }

    private String extractString(Pattern pattern, String text) {
        Matcher m = pattern.matcher(text);
        return m.find() ? m.group(1).trim() : null;
    }
}
