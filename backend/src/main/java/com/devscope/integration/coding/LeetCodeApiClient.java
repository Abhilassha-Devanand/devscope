package com.devscope.integration.coding;

import com.devscope.exception.ApiException;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Independent integration service for LeetCode's public GraphQL endpoint.
 * Note: LeetCode does not offer a versioned official developer API; errors,
 * blocks, and omitted fields are handled gracefully and surfaced honestly.
 */
@Component
public class LeetCodeApiClient {

    private static final String PROFILE_QUERY = """
        query userProfile($username: String!) {
          matchedUser(username: $username) {
            username
            profile {
              ranking
            }
            submitStatsGlobal {
              acSubmissionNum {
                difficulty
                count
              }
            }
            tagProblemCounts {
              advanced { tagName problemsSolved }
              intermediate { tagName problemsSolved }
              fundamental { tagName problemsSolved }
            }
          }
          userContestRanking(username: $username) {
            rating
            globalRanking
            attendedContestsCount
          }
        }
        """;

    private final RestClient restClient;

    public LeetCodeApiClient(@Value("${app.platforms.leetcode-graphql-url:https://leetcode.com/graphql}") String graphqlUrl) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(5000);
        factory.setReadTimeout(12000);
        this.restClient = RestClient.builder()
            .baseUrl(graphqlUrl)
            .requestFactory(factory)
            .defaultHeader("Content-Type", MediaType.APPLICATION_JSON_VALUE)
            .defaultHeader("Referer", "https://leetcode.com/")
            .defaultHeader("User-Agent", "Mozilla/5.0 (compatible; DevScope/0.3)")
            .build();
    }

    public record LeetCodeProfileData(
        String username,
        int totalSolved,
        Integer easySolved,
        Integer mediumSolved,
        Integer hardSolved,
        Integer contestRating,
        Integer globalRanking,
        Integer contestsParticipated,
        Map<String, Integer> topicBreakdown,
        boolean partialData
    ) {}

    public LeetCodeProfileData fetchProfile(String rawUsername) {
        String username = rawUsername.trim();
        Map<String, Object> body = Map.of(
            "query", PROFILE_QUERY,
            "variables", Map.of("username", username)
        );

        JsonNode root;
        try {
            root = restClient.post()
                .body(body)
                .retrieve()
                .body(JsonNode.class);
        } catch (Exception ex) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "LEETCODE_API_ERROR",
                "Could not reach LeetCode GraphQL endpoint right now (" + ex.getMessage() + ").");
        }

        if (root == null || root.path("data").isMissingNode()) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "LEETCODE_API_ERROR",
                "LeetCode returned an unexpected response or temporarily blocked the request.");
        }

        JsonNode user = root.path("data").path("matchedUser");
        if (user.isMissingNode() || user.isNull()) {
            throw new ApiException(HttpStatus.NOT_FOUND, "LEETCODE_NOT_FOUND",
                "LeetCode username '" + username + "' was not found.");
        }

        int total = 0;
        Integer easy = null;
        Integer medium = null;
        Integer hard = null;
        JsonNode acStats = user.path("submitStatsGlobal").path("acSubmissionNum");
        if (acStats.isArray()) {
            for (JsonNode entry : acStats) {
                String diff = entry.path("difficulty").asText("");
                int count = entry.path("count").asInt(0);
                switch (diff) {
                    case "All" -> total = count;
                    case "Easy" -> easy = count;
                    case "Medium" -> medium = count;
                    case "Hard" -> hard = count;
                    default -> {}
                }
            }
        }

        // Contest ranking (may be null if user hasn't participated in contests)
        JsonNode contest = root.path("data").path("userContestRanking");
        Integer contestRating = null;
        Integer globalRanking = null;
        Integer contestsAttended = null;
        if (contest != null && !contest.isNull() && !contest.isMissingNode()) {
            if (contest.hasNonNull("rating")) {
                contestRating = (int) Math.round(contest.get("rating").asDouble());
            }
            if (contest.hasNonNull("globalRanking")) {
                globalRanking = contest.get("globalRanking").asInt();
            }
            if (contest.hasNonNull("attendedContestsCount")) {
                contestsAttended = contest.get("attendedContestsCount").asInt();
            }
        }
        if (globalRanking == null && user.path("profile").hasNonNull("ranking")) {
            globalRanking = user.path("profile").get("ranking").asInt();
        }

        // Topic breakdown
        Map<String, Integer> rawTopics = new HashMap<>();
        JsonNode tagCounts = user.path("tagProblemCounts");
        for (String tier : new String[]{"fundamental", "intermediate", "advanced"}) {
            JsonNode arr = tagCounts.path(tier);
            if (arr.isArray()) {
                for (JsonNode t : arr) {
                    String name = t.path("tagName").asText("");
                    int solved = t.path("problemsSolved").asInt(0);
                    if (!name.isBlank() && solved > 0) {
                        rawTopics.merge(name, solved, Integer::sum);
                    }
                }
            }
        }

        Map<String, Integer> topTopics = new LinkedHashMap<>();
        rawTopics.entrySet().stream()
            .sorted((a, b) -> Integer.compare(b.getValue(), a.getValue()))
            .limit(12)
            .forEach(e -> topTopics.put(e.getKey(), e.getValue()));

        boolean partial = (easy == null && medium == null && hard == null) || rawTopics.isEmpty();

        return new LeetCodeProfileData(
            user.path("username").asText(username),
            total,
            easy,
            medium,
            hard,
            contestRating,
            globalRanking,
            contestsAttended,
            topTopics,
            partial
        );
    }
}
