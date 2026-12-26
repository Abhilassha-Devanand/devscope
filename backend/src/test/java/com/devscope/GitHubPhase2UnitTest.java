package com.devscope;

import com.devscope.security.TokenEncryptionService;
import com.devscope.service.ProjectIntelligenceService;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class GitHubPhase2UnitTest {

    @Test
    void tokenEncryptionRoundTripsWithRandomIv() {
        TokenEncryptionService svc = new TokenEncryptionService("super-secret-devscope-test-key-2026");
        String plain = "gho_exampleRealStyleToken1234567890";
        String enc1 = svc.encrypt(plain);
        String enc2 = svc.encrypt(plain);

        assertNotEquals(plain, enc1);
        assertNotEquals(enc1, enc2); // random IV per encryption
        assertEquals(plain, svc.decrypt(enc1));
        assertEquals(plain, svc.decrypt(enc2));
    }

    @Test
    @SuppressWarnings("unchecked")
    void projectIntelligenceDetectsFullStackSignals() {
        ProjectIntelligenceService analyzer = new ProjectIntelligenceService();
        Map<String, Object> result = analyzer.analyze(
            "devscope-platform",
            "Full-stack Spring Boot and React platform with MySQL and Docker",
            "Java",
            Map.of("Java", 50000L, "JavaScript", 30000L, "Python", 10000L),
            List.of("pom.xml", "Dockerfile", "docker-compose.yml", "tests", ".github"),
            List.of("spring-boot", "react", "mysql", "fastapi"),
            "# DevScope\nA full-stack developer intelligence platform built with Spring Boot, React, Tailwind CSS, FastAPI, MySQL, Flyway, JUnit, and Docker Compose. Includes REST API design and OpenAPI documentation.",
            true
        );

        assertEquals("BASIC", result.get("documentationQuality"));
        assertTrue(((List<String>) result.get("frameworks")).contains("Spring Boot"));
        assertTrue(((List<String>) result.get("frameworks")).contains("React"));
        assertTrue(((List<String>) result.get("databases")).contains("MySQL"));
        assertTrue(((List<String>) result.get("deployment")).contains("Docker"));
        assertTrue(((List<String>) result.get("testing")).contains("JUnit / Mockito"));
        assertTrue(((List<String>) result.get("architecturePatterns")).contains("Full-Stack Application"));
    }
}
