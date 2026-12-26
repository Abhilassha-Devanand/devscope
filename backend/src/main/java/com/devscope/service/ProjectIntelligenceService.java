package com.devscope.service;

import org.springframework.stereotype.Service;

import java.util.*;

/**
 * Deterministic, evidence-based Project Intelligence analyzer.
 * Derives tech stacks, architecture patterns, and documentation signals from
 * real repository metadata, languages, root filenames, topics, and README excerpts.
 * Never equates raw commit counts to technical proficiency.
 */
@Service
public class ProjectIntelligenceService {

    public Map<String, Object> analyze(
        String name,
        String description,
        String primaryLanguage,
        Map<String, Long> languages,
        List<String> rootFiles,
        List<String> topics,
        String readmeExcerpt,
        boolean hasPullRequests
    ) {
        Set<String> frontend = new LinkedHashSet<>();
        Set<String> backend = new LinkedHashSet<>();
        Set<String> databases = new LinkedHashSet<>();
        Set<String> testing = new LinkedHashSet<>();
        Set<String> deployment = new LinkedHashSet<>();
        Set<String> frameworks = new LinkedHashSet<>();
        Set<String> architectures = new LinkedHashSet<>();
        List<String> insights = new ArrayList<>();

        Set<String> lowerFiles = new HashSet<>();
        rootFiles.forEach(f -> lowerFiles.add(f.toLowerCase()));

        String haystack = String.join(" ",
            safe(name),
            safe(description),
            safe(readmeExcerpt),
            String.join(" ", topics),
            String.join(" ", rootFiles)
        ).toLowerCase();

        // Language-based signals
        Set<String> langSet = new LinkedHashSet<>();
        if (primaryLanguage != null && !primaryLanguage.isBlank()) langSet.add(primaryLanguage);
        langSet.addAll(languages.keySet());

        // Backend signals
        if (hasAny(haystack, "spring boot", "springboot", "spring-boot") || lowerFiles.contains("pom.xml") || lowerFiles.contains("build.gradle")) {
            backend.add("Java / JVM");
            if (hasAny(haystack, "spring")) {
                frameworks.add("Spring Boot");
                backend.add("Spring Boot");
            }
            if (hasAny(haystack, "spring security", "jwt", "oauth")) backend.add("Spring Security / Auth");
            if (hasAny(haystack, "jpa", "hibernate")) databases.add("JPA / Hibernate");
        }
        if (hasAny(haystack, "fastapi")) { frameworks.add("FastAPI"); backend.add("FastAPI"); }
        if (hasAny(haystack, "django")) { frameworks.add("Django"); backend.add("Django"); }
        if (hasAny(haystack, "flask")) { frameworks.add("Flask"); backend.add("Flask"); }
        if (hasAny(haystack, "express")) { frameworks.add("Express.js"); backend.add("Express.js"); }
        if (hasAny(haystack, "node.js", "nodejs") || lowerFiles.contains("package.json") && hasAny(haystack, "express", "nestjs")) {
            backend.add("Node.js");
        }
        if (hasAny(haystack, "nestjs")) { frameworks.add("NestJS"); backend.add("NestJS"); }
        if (hasAny(haystack, "graphql")) backend.add("GraphQL");
        if (hasAny(haystack, "rest api", "restful", "openapi", "swagger")) architectures.add("REST API");

        // Frontend signals
        if (hasAny(haystack, "react", "jsx", "tsx")) { frameworks.add("React"); frontend.add("React"); }
        if (hasAny(haystack, "next.js", "nextjs") || lowerFiles.contains("next.config.js") || lowerFiles.contains("next.config.mjs")) {
            frameworks.add("Next.js"); frontend.add("Next.js");
        }
        if (hasAny(haystack, "vite") || lowerFiles.contains("vite.config.js") || lowerFiles.contains("vite.config.ts")) {
            frontend.add("Vite");
        }
        if (hasAny(haystack, "tailwind") || lowerFiles.contains("tailwind.config.js")) frontend.add("Tailwind CSS");
        if (hasAny(haystack, "vue") || lowerFiles.contains("vue.config.js")) { frameworks.add("Vue.js"); frontend.add("Vue.js"); }
        if (hasAny(haystack, "angular") || lowerFiles.contains("angular.json")) { frameworks.add("Angular"); frontend.add("Angular"); }
        if (langSet.contains("TypeScript")) frontend.add("TypeScript");
        if (langSet.contains("HTML") || langSet.contains("CSS")) frontend.add("HTML/CSS");

        // Database signals
        if (hasAny(haystack, "mysql")) databases.add("MySQL");
        if (hasAny(haystack, "postgresql", "postgres")) databases.add("PostgreSQL");
        if (hasAny(haystack, "mongodb", "mongoose")) databases.add("MongoDB");
        if (hasAny(haystack, "redis")) databases.add("Redis");
        if (hasAny(haystack, "sqlite")) databases.add("SQLite");
        if (hasAny(haystack, "prisma")) databases.add("Prisma ORM");
        if (hasAny(haystack, "flyway")) databases.add("Flyway Migrations");

        // Testing signals
        if (hasAny(haystack, "junit", "mockito")) testing.add("JUnit / Mockito");
        if (hasAny(haystack, "pytest")) testing.add("Pytest");
        if (hasAny(haystack, "jest")) testing.add("Jest");
        if (hasAny(haystack, "vitest")) testing.add("Vitest");
        if (hasAny(haystack, "cypress", "playwright")) testing.add("E2E Testing");
        if (lowerFiles.stream().anyMatch(f -> f.equals("tests") || f.equals("test") || f.equals("__tests__"))) {
            testing.add("Test Directory Present");
        }

        // Cloud & DevOps signals
        if (lowerFiles.contains("dockerfile") || hasAny(haystack, "docker")) deployment.add("Docker");
        if (lowerFiles.contains("docker-compose.yml") || lowerFiles.contains("docker-compose.yaml")) deployment.add("Docker Compose");
        if (hasAny(haystack, "kubernetes", "k8s", "helm")) deployment.add("Kubernetes");
        if (lowerFiles.contains(".github") || hasAny(haystack, "github actions", "ci/cd")) deployment.add("GitHub Actions / CI");
        if (hasAny(haystack, "aws", "s3", "ec2", "lambda")) deployment.add("AWS");
        if (hasAny(haystack, "vercel") || lowerFiles.contains("vercel.json")) deployment.add("Vercel");
        if (hasAny(haystack, "render") || lowerFiles.contains("render.yaml")) deployment.add("Render");
        if (hasAny(haystack, "netlify") || lowerFiles.contains("netlify.toml")) deployment.add("Netlify");

        // Architecture patterns
        if (hasAny(haystack, "microservice")) architectures.add("Microservices");
        if (!frontend.isEmpty() && !backend.isEmpty()) architectures.add("Full-Stack Application");
        else if (!backend.isEmpty()) architectures.add("Backend Service");
        else if (!frontend.isEmpty()) architectures.add("Frontend Application");
        if (hasAny(haystack, "mvc", "layered", "clean architecture")) architectures.add("Layered / MVC");

        // Documentation quality
        String docsQuality;
        int readmeLen = readmeExcerpt == null ? 0 : readmeExcerpt.trim().length();
        boolean hasDescription = description != null && !description.isBlank();
        if (readmeLen >= 400 && hasDescription) docsQuality = "STRONG";
        else if (readmeLen >= 100 || (hasDescription && readmeLen > 0)) docsQuality = "BASIC";
        else if (hasDescription || readmeLen > 0) docsQuality = "MINIMAL";
        else docsQuality = "MISSING";

        // Project-specific engineering insights
        if (docsQuality.equals("MISSING") || docsQuality.equals("MINIMAL")) {
            insights.add("Add a concise README with setup steps, architecture overview, and screenshots to strengthen portfolio clarity.");
        } else if (docsQuality.equals("STRONG")) {
            insights.add("Well-documented repository with both a summary description and detailed README content.");
        }
        if (testing.isEmpty()) {
            insights.add("No automated test signals detected from repository root metadata or README (may live inside nested modules).");
        } else {
            insights.add("Automated testing evidence detected: " + String.join(", ", testing) + ".");
        }
        if (!deployment.isEmpty()) {
            insights.add("Deployment/DevOps readiness demonstrated via " + String.join(", ", deployment) + ".");
        }
        if (hasPullRequests) {
            insights.add("Collaborative workflow evidence detected through pull request history.");
        }
        if (langSet.size() >= 3) {
            insights.add("Polyglot repository spanning " + langSet.size() + " languages (" + String.join(", ", langSet.stream().limit(4).toList()) + ").");
        }
        if (insights.isEmpty()) {
            insights.add("Limited metadata available for automated classification; inspect source code directly for deeper architectural evidence.");
        }

        // Flat technologies list for quick chips
        Set<String> allTech = new LinkedHashSet<>();
        allTech.addAll(frameworks);
        allTech.addAll(databases);
        allTech.addAll(deployment);
        allTech.addAll(testing.stream().filter(t -> !t.equals("Test Directory Present")).toList());
        if (allTech.isEmpty() && primaryLanguage != null) allTech.add(primaryLanguage);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("languages", new ArrayList<>(langSet));
        result.put("frameworks", new ArrayList<>(frameworks));
        result.put("frontend", new ArrayList<>(frontend));
        result.put("backend", new ArrayList<>(backend));
        result.put("databases", new ArrayList<>(databases));
        result.put("testing", new ArrayList<>(testing));
        result.put("deployment", new ArrayList<>(deployment));
        result.put("architecturePatterns", new ArrayList<>(architectures));
        result.put("documentationQuality", docsQuality);
        result.put("technologies", new ArrayList<>(allTech));
        result.put("insights", insights);
        return result;
    }

    private boolean hasAny(String haystack, String... needles) {
        for (String n : needles) {
            if (haystack.contains(n)) return true;
        }
        return false;
    }

    private String safe(String s) {
        return s == null ? "" : s;
    }
}
