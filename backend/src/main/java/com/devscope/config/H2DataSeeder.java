package com.devscope.config;

import com.devscope.entity.Skill;
import com.devscope.repository.SkillRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Seeds canonical skills when running under the optional local H2 profile
 * (where Flyway MySQL migrations are disabled). Under default/prod MySQL 8,
 * Flyway V2__seed_skills.sql handles seeding instead.
 */
@Component
@Profile("h2")
public class H2DataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(H2DataSeeder.class);
    private final SkillRepository skillRepository;

    public H2DataSeeder(SkillRepository skillRepository) {
        this.skillRepository = skillRepository;
    }

    @Override
    public void run(String... args) {
        if (skillRepository.count() > 0) {
            return;
        }
        List<Skill> skills = List.of(
            new Skill("Java", "java", "PROGRAMMING_LANGUAGES", "Object-oriented JVM programming language"),
            new Skill("Python", "python", "PROGRAMMING_LANGUAGES", "General-purpose language for backend, AI, and scripting"),
            new Skill("JavaScript", "javascript", "PROGRAMMING_LANGUAGES", "Core language of the modern web"),
            new Skill("TypeScript", "typescript", "PROGRAMMING_LANGUAGES", "Statically typed superset of JavaScript"),
            new Skill("C++", "cpp", "PROGRAMMING_LANGUAGES", "High-performance systems and competitive programming language"),
            new Skill("Go", "go", "PROGRAMMING_LANGUAGES", "Compiled language for cloud-native backend services"),
            new Skill("SQL", "sql", "PROGRAMMING_LANGUAGES", "Structured Query Language for relational databases"),
            new Skill("React", "react", "FRONTEND_DEVELOPMENT", "Component-based UI library"),
            new Skill("Next.js", "nextjs", "FRONTEND_DEVELOPMENT", "React meta-framework with SSR/SSG"),
            new Skill("Tailwind CSS", "tailwind-css", "FRONTEND_DEVELOPMENT", "Utility-first CSS framework"),
            new Skill("HTML & CSS", "html-css", "FRONTEND_DEVELOPMENT", "Semantic markup and responsive styling"),
            new Skill("State Management", "state-management", "FRONTEND_DEVELOPMENT", "Redux, Zustand, Context API patterns"),
            new Skill("Spring Boot", "spring-boot", "BACKEND_DEVELOPMENT", "Production Java backend application framework"),
            new Skill("Spring Security", "spring-security", "BACKEND_DEVELOPMENT", "Authentication, authorization, OAuth2, JWT in Spring"),
            new Skill("Node.js", "nodejs", "BACKEND_DEVELOPMENT", "JavaScript runtime for backend services"),
            new Skill("Express.js", "expressjs", "BACKEND_DEVELOPMENT", "Minimal Node.js web framework"),
            new Skill("FastAPI", "fastapi", "BACKEND_DEVELOPMENT", "Modern async Python API framework"),
            new Skill("REST API Design", "rest-api-design", "BACKEND_DEVELOPMENT", "Resource modeling, status codes, pagination, OpenAPI"),
            new Skill("GraphQL", "graphql", "BACKEND_DEVELOPMENT", "Schema-driven API query language"),
            new Skill("MySQL", "mysql", "DATABASE_MANAGEMENT", "Relational database management system"),
            new Skill("PostgreSQL", "postgresql", "DATABASE_MANAGEMENT", "Advanced open-source relational database"),
            new Skill("MongoDB", "mongodb", "DATABASE_MANAGEMENT", "Document-oriented NoSQL database"),
            new Skill("Redis", "redis", "DATABASE_MANAGEMENT", "In-memory key-value cache and message broker"),
            new Skill("JPA & Hibernate", "jpa-hibernate", "DATABASE_MANAGEMENT", "Java ORM and persistence layer"),
            new Skill("Database Indexing & Tuning", "database-indexing", "DATABASE_MANAGEMENT", "Query plans, normalization, and optimization"),
            new Skill("Arrays & Strings", "arrays-strings", "DSA", "Linear data structures and manipulation techniques"),
            new Skill("Trees & Graphs", "trees-graphs", "DSA", "BFS, DFS, shortest paths, spanning trees"),
            new Skill("Dynamic Programming", "dynamic-programming", "DSA", "Memoization, tabulation, state transitions"),
            new Skill("Greedy & Backtracking", "greedy-backtracking", "DSA", "Optimization and constraint search algorithms"),
            new Skill("Sorting & Searching", "sorting-searching", "DSA", "Binary search, divide-and-conquer patterns"),
            new Skill("Git & Version Control", "git", "SOFTWARE_ENGINEERING", "Branching, PR workflows, code reviews"),
            new Skill("OOP & Design Patterns", "oop-design-patterns", "SOFTWARE_ENGINEERING", "SOLID principles and reusable architecture patterns"),
            new Skill("Clean Code & Refactoring", "clean-code", "SOFTWARE_ENGINEERING", "Maintainability, readability, and modularity"),
            new Skill("CI/CD Pipelines", "cicd", "SOFTWARE_ENGINEERING", "Automated build, test, and deployment pipelines"),
            new Skill("Docker", "docker", "CLOUD_DEVOPS", "Containerization and multi-stage builds"),
            new Skill("Kubernetes", "kubernetes", "CLOUD_DEVOPS", "Container orchestration and scaling"),
            new Skill("AWS", "aws", "CLOUD_DEVOPS", "Amazon Web Services cloud infrastructure"),
            new Skill("Linux Administration", "linux", "CLOUD_DEVOPS", "Shell scripting, processes, networking"),
            new Skill("JUnit & Mockito", "junit-mockito", "TESTING", "Java unit testing and mocking"),
            new Skill("Pytest", "pytest", "TESTING", "Python unit and API testing framework"),
            new Skill("React Testing Library", "react-testing-library", "TESTING", "Component and interaction testing"),
            new Skill("API Integration Testing", "api-integration-testing", "TESTING", "End-to-end REST contract verification"),
            new Skill("Microservices Architecture", "microservices", "SYSTEM_DESIGN", "Service boundaries, API gateways, resilience"),
            new Skill("Caching Strategies", "caching", "SYSTEM_DESIGN", "Read/write-through, eviction, invalidation"),
            new Skill("Message Queues & Events", "message-queues", "SYSTEM_DESIGN", "Kafka, RabbitMQ, async event-driven systems"),
            new Skill("Scalability & Load Balancing", "scalability", "SYSTEM_DESIGN", "Horizontal scaling, rate limiting, partitioning")
        );
        skillRepository.saveAll(skills);
        log.info("Seeded {} canonical skills into H2 in-memory database", skills.size());
    }
}
