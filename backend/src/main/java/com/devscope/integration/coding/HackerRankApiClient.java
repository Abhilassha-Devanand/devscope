package com.devscope.integration.coding;

import com.devscope.exception.ApiException;
import com.fasterxml.jackson.databind.JsonNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Independent integration service for HackerRank's public profile JSON endpoints.
 * Retrieves badges, stars, track-wise scores, and contest medals without requiring authentication.
 */
@Component
public class HackerRankApiClient {

    private static final Logger log = LoggerFactory.getLogger(HackerRankApiClient.class);
    private final RestClient restClient;

    public HackerRankApiClient() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(5000);
        factory.setReadTimeout(12000);
        this.restClient = RestClient.builder()
            .baseUrl("https://www.hackerrank.com")
            .requestFactory(factory)
            .defaultHeader("User-Agent", "Mozilla/5.0 (compatible; DevScope/0.3)")
            .defaultHeader("Accept", "application/json")
            .build();
    }

    public record HackerRankProfileData(
        String username,
        int totalSolved,
        Integer totalScore,
        String badgeSummary,
        Integer level,
        int goldMedals,
        int silverMedals,
        int bronzeMedals,
        Map<String, Integer> trackBreakdown,
        boolean partialData
    ) {}

    public HackerRankProfileData fetchProfile(String rawHandle) {
        String handle = rawHandle.trim();
        String encoded = URLEncoder.encode(handle, StandardCharsets.UTF_8);

        JsonNode profileRoot;
        try {
            profileRoot = restClient.get()
                .uri("/rest/contests/master/hackers/" + encoded + "/profile")
                .retrieve()
                .body(JsonNode.class);
        } catch (Exception ex) {
            throw new ApiException(HttpStatus.NOT_FOUND, "HACKERRANK_NOT_FOUND",
                "Could not fetch HackerRank profile '" + handle + "'. Verify the username/link or use manual entry.");
        }

        JsonNode model = profileRoot != null ? profileRoot.path("model") : null;
        if (model == null || model.isMissingNode() || model.isNull() || model.path("deleted").asBoolean(false)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "HACKERRANK_NOT_FOUND",
                "HackerRank profile '" + handle + "' was not found.");
        }

        String canonical = model.path("username").asText(handle);
        Integer level = model.hasNonNull("level") ? model.get("level").asInt() : null;
        boolean partial = false;

        int totalSolved = 0;
        int totalStars = 0;
        int badgeCount = 0;
        Map<String, Integer> trackBreakdown = new LinkedHashMap<>();

        // Badges endpoint
        try {
            JsonNode badgesRoot = restClient.get()
                .uri("/rest/hackers/" + URLEncoder.encode(canonical, StandardCharsets.UTF_8) + "/badges")
                .retrieve()
                .body(JsonNode.class);
            JsonNode models = badgesRoot != null ? badgesRoot.path("models") : null;
            if (models != null && models.isArray()) {
                for (JsonNode b : models) {
                    int solved = b.path("solved").asInt(0);
                    int stars = b.path("stars").asInt(0);
                    String name = b.path("badge_name").asText(b.path("badge_type").asText("Badge"));
                    totalSolved += solved;
                    totalStars += stars;
                    if (stars > 0 || solved > 0) badgeCount++;
                    if (solved > 0) {
                        trackBreakdown.put(name, solved);
                    }
                }
            }
        } catch (Exception ex) {
            partial = true;
            log.debug("HackerRank badges unavailable for {}: {}", canonical, ex.getMessage());
        }

        // Track scores & contest medals endpoint
        double practiceScoreSum = 0.0;
        int gold = 0;
        int silver = 0;
        int bronze = 0;
        try {
            JsonNode scoresRoot = restClient.get()
                .uri("/rest/hackers/" + URLEncoder.encode(canonical, StandardCharsets.UTF_8) + "/scores_elo")
                .retrieve()
                .body(JsonNode.class);
            if (scoresRoot != null && scoresRoot.isArray()) {
                for (JsonNode track : scoresRoot) {
                    double pScore = track.path("practice").path("score").asDouble(0.0);
                    practiceScoreSum += pScore;
                    JsonNode medals = track.path("contest").path("medals");
                    if (!medals.isMissingNode()) {
                        gold += medals.path("gold").asInt(0);
                        silver += medals.path("silver").asInt(0);
                        bronze += medals.path("bronze").asInt(0);
                    }
                    String tName = track.path("name").asText("");
                    if (!tName.isBlank() && pScore > 0 && !trackBreakdown.containsKey(tName)) {
                        trackBreakdown.put(tName + " (pts)", (int) Math.round(pScore));
                    }
                }
            }
        } catch (Exception ex) {
            partial = true;
            log.debug("HackerRank scores unavailable for {}: {}", canonical, ex.getMessage());
        }

        String badgeSummary;
        if (badgeCount > 0) {
            badgeSummary = badgeCount + " badges · " + totalStars + "★";
        } else if (gold + silver + bronze > 0) {
            badgeSummary = gold + "G " + silver + "S " + bronze + "B medals";
        } else if (level != null) {
            badgeSummary = "Level " + level;
        } else {
            badgeSummary = "Profile linked";
        }

        Integer totalScore = practiceScoreSum > 0 ? (int) Math.round(practiceScoreSum) : null;

        return new HackerRankProfileData(
            canonical,
            totalSolved,
            totalScore,
            badgeSummary,
            level,
            gold,
            silver,
            bronze,
            trackBreakdown,
            partial
        );
    }
}
