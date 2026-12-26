package com.devscope.integration.coding;

import com.devscope.exception.ApiException;
import com.fasterxml.jackson.databind.JsonNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.*;

/**
 * Independent integration service for the official public Codeforces REST API.
 * Endpoints: /user.info, /user.rating, /user.status
 */
@Component
public class CodeforcesApiClient {

    private static final Logger log = LoggerFactory.getLogger(CodeforcesApiClient.class);
    private final RestClient restClient;

    public CodeforcesApiClient(@Value("${app.platforms.codeforces-api-url:https://codeforces.com/api}") String baseUrl) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(5000);
        factory.setReadTimeout(12000);
        this.restClient = RestClient.builder()
            .baseUrl(baseUrl)
            .requestFactory(factory)
            .defaultHeader("User-Agent", "DevScope-Platform/0.3")
            .build();
    }

    public record CodeforcesProfileData(
        String handle,
        Integer currentRating,
        Integer maxRating,
        String rank,
        String maxRank,
        int totalSolved,
        int contestsParticipated,
        Map<String, Integer> topicBreakdown,
        List<Map<String, Object>> ratingHistory,
        boolean partialData
    ) {}

    public CodeforcesProfileData fetchProfile(String rawHandle) {
        String handle = rawHandle.trim();
        String encoded = URLEncoder.encode(handle, StandardCharsets.UTF_8);

        JsonNode info = getJson("/user.info?handles=" + encoded, true);
        JsonNode userObj = info.path("result").isArray() && !info.path("result").isEmpty()
            ? info.path("result").get(0)
            : null;
        if (userObj == null) {
            throw new ApiException(HttpStatus.NOT_FOUND, "CODEFORCES_NOT_FOUND",
                "Codeforces handle '" + handle + "' was not found.");
        }

        String canonicalHandle = userObj.path("handle").asText(handle);
        Integer rating = userObj.hasNonNull("rating") ? userObj.get("rating").asInt() : null;
        Integer maxRating = userObj.hasNonNull("maxRating") ? userObj.get("maxRating").asInt() : null;
        String rank = userObj.hasNonNull("rank") ? userObj.get("rank").asText() : "Unrated";
        String maxRank = userObj.hasNonNull("maxRank") ? userObj.get("maxRank").asText() : null;

        boolean partial = false;

        // Contest rating history
        List<Map<String, Object>> ratingHistory = new ArrayList<>();
        try {
            JsonNode ratingRes = getJson("/user.rating?handle=" + URLEncoder.encode(canonicalHandle, StandardCharsets.UTF_8), false);
            if (ratingRes != null && ratingRes.path("result").isArray()) {
                for (JsonNode c : ratingRes.path("result")) {
                    long epoch = c.path("ratingUpdateTimeSeconds").asLong(0);
                    LocalDate date = Instant.ofEpochSecond(epoch).atZone(ZoneOffset.UTC).toLocalDate();
                    Map<String, Object> point = new LinkedHashMap<>();
                    point.put("date", date.toString());
                    point.put("contest", c.path("contestName").asText(""));
                    point.put("rating", c.path("newRating").asInt());
                    point.put("rank", c.path("rank").asInt());
                    ratingHistory.add(point);
                }
            }
        } catch (Exception ex) {
            partial = true;
            log.debug("Codeforces rating history skipped for {}: {}", canonicalHandle, ex.getMessage());
        }

        // Solved problems & topic tags (latest 1000 submissions)
        Set<String> solvedKeys = new HashSet<>();
        Map<String, Integer> topicCounts = new HashMap<>();
        try {
            JsonNode statusRes = getJson(
                "/user.status?handle=" + URLEncoder.encode(canonicalHandle, StandardCharsets.UTF_8) + "&from=1&count=1000",
                false
            );
            if (statusRes != null && statusRes.path("result").isArray()) {
                for (JsonNode sub : statusRes.path("result")) {
                    if (!"OK".equalsIgnoreCase(sub.path("verdict").asText(""))) continue;
                    JsonNode prob = sub.path("problem");
                    String key = prob.path("contestId").asText("") + "-" + prob.path("index").asText("");
                    if (solvedKeys.add(key)) {
                        JsonNode tags = prob.path("tags");
                        if (tags.isArray()) {
                            for (JsonNode tag : tags) {
                                topicCounts.merge(tag.asText(), 1, Integer::sum);
                            }
                        }
                    }
                }
            }
        } catch (Exception ex) {
            partial = true;
            log.debug("Codeforces submission history skipped for {}: {}", canonicalHandle, ex.getMessage());
        }

        // Sort top 12 tags descending
        Map<String, Integer> topTopics = new LinkedHashMap<>();
        topicCounts.entrySet().stream()
            .sorted((a, b) -> Integer.compare(b.getValue(), a.getValue()))
            .limit(12)
            .forEach(e -> topTopics.put(e.getKey(), e.getValue()));

        return new CodeforcesProfileData(
            canonicalHandle,
            rating,
            maxRating,
            rank,
            maxRank,
            solvedKeys.size(),
            ratingHistory.size(),
            topTopics,
            ratingHistory,
            partial
        );
    }

    private JsonNode getJson(String uri, boolean required) {
        try {
            JsonNode node = restClient.get().uri(uri).retrieve().body(JsonNode.class);
            if (node == null || !"OK".equalsIgnoreCase(node.path("status").asText(""))) {
                String comment = node != null ? node.path("comment").asText("Codeforces API error") : "Empty response";
                if (required) {
                    if (comment.toLowerCase().contains("not found")) {
                        throw new ApiException(HttpStatus.NOT_FOUND, "CODEFORCES_NOT_FOUND", comment);
                    }
                    throw new ApiException(HttpStatus.BAD_GATEWAY, "CODEFORCES_API_ERROR", comment);
                }
                return null;
            }
            return node;
        } catch (ApiException ex) {
            throw ex;
        } catch (Exception ex) {
            if (required) {
                throw new ApiException(HttpStatus.BAD_GATEWAY, "CODEFORCES_API_ERROR",
                    "Could not reach Codeforces API: " + ex.getMessage());
            }
            return null;
        }
    }
}
