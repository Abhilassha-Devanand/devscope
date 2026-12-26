package com.devscope.controller;

import com.devscope.integration.ai.AiServiceClient;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.sql.DataSource;
import java.sql.Connection;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/health")
@Tag(name = "Health", description = "Service health and dependency checks")
public class HealthController {

    private final DataSource dataSource;
    private final AiServiceClient aiServiceClient;

    public HealthController(DataSource dataSource, AiServiceClient aiServiceClient) {
        this.dataSource = dataSource;
        this.aiServiceClient = aiServiceClient;
    }

    @GetMapping
    @Operation(summary = "Check Spring Boot backend, database, and AI microservice health")
    public Map<String, Object> health() {
        boolean dbUp = false;
        String dbProduct = "unknown";
        try (Connection conn = dataSource.getConnection()) {
            dbUp = conn.isValid(2);
            dbProduct = conn.getMetaData().getDatabaseProductName();
        } catch (Exception ignored) {
            dbUp = false;
        }

        AiServiceClient.AiHealthStatus ai = aiServiceClient.checkHealth();

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("status", dbUp ? "UP" : "DEGRADED");
        res.put("service", "devscope-backend");
        res.put("phase", "Phase 1 - Foundation");
        res.put("timestamp", Instant.now().toString());
        res.put("database", Map.of("up", dbUp, "engine", dbProduct));
        res.put("aiService", Map.of("online", ai.online(), "provider", ai.provider(), "status", ai.status()));
        return res;
    }
}
