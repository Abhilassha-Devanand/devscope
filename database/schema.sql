-- ============================================================================
-- DevScope — MySQL Workbench Standalone Schema Setup Script
-- Mirrors backend/src/main/resources/db/migration/V1__init_schema.sql
-- ============================================================================

CREATE DATABASE IF NOT EXISTS devscope
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE devscope;

-- Run backend/src/main/resources/db/migration/V1__init_schema.sql
-- followed by backend/src/main/resources/db/migration/V2__seed_skills.sql,
-- OR let Spring Boot Flyway execute them automatically on startup.
--
-- To verify table creation after Flyway runs:
-- SHOW TABLES;
-- SELECT category, COUNT(*) AS skill_count FROM skills GROUP BY category ORDER BY category;
