package com.devscope.integration.ai;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.Map;

@Component
public class AiServiceClient {

    private final RestClient restClient;
    private final String apiKey;

    public AiServiceClient(
        @Value("${app.ai-service.base-url}") String baseUrl,
        @Value("${app.ai-service.api-key:}") String apiKey,
        @Value("${app.ai-service.timeout-ms:10000}") int timeoutMs
    ) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Math.min(timeoutMs, 3000));
        factory.setReadTimeout(Math.max(timeoutMs, 10000));
        this.restClient = RestClient.builder()
            .baseUrl(baseUrl)
            .requestFactory(factory)
            .build();
        this.apiKey = apiKey;
    }

    public record AiHealthStatus(boolean online, String provider, String status) {}

    @SuppressWarnings("unchecked")
    public Map<String, Object> postJson(String path, Map<String, Object> payload) {
        RestClient.RequestBodySpec req = restClient.post()
            .uri(path)
            .contentType(MediaType.APPLICATION_JSON);
        if (apiKey != null && !apiKey.isBlank()) {
            req = req.header("X-Internal-API-Key", apiKey);
        }
        return req.body(payload).retrieve().body(Map.class);
    }

    @SuppressWarnings("unchecked")
    public AiHealthStatus checkHealth() {
        try {
            RestClient.RequestHeadersSpec<?> req = restClient.get().uri("/health");
            if (apiKey != null && !apiKey.isBlank()) {
                req = req.header("X-Internal-API-Key", apiKey);
            }
            Map<String, Object> body = req.retrieve().body(Map.class);
            if (body != null) {
                String provider = String.valueOf(body.getOrDefault("llm_provider", "unknown"));
                String status = String.valueOf(body.getOrDefault("status", "ok"));
                return new AiHealthStatus(true, provider, status);
            }
            return new AiHealthStatus(false, "unreachable", "offline");
        } catch (Exception ex) {
            return new AiHealthStatus(false, "unavailable", "offline");
        }
    }
}
