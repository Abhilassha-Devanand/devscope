# DevScope — Database Design & ER Diagram

Database engine: **MySQL 8.0+** (`utf8mb4`, `utf8mb4_unicode_ci`, InnoDB).  
Migrations: Managed by **Flyway** in `backend/src/main/resources/db/migration/`.  
Workbench reference copy: `database/schema.sql` and `database/seed_skills.sql`.

---

## Entity-Relationship Diagram

```mermaid
erDiagram
    users ||--|| user_profiles : "has"
    users ||--o{ refresh_tokens : "issues"
    users ||--o{ password_reset_tokens : "requests"
    users ||--o{ connected_accounts : "links"
    connected_accounts ||--o| oauth_tokens : "stores"
    users ||--o{ github_repositories : "owns"
    github_repositories ||--o{ repository_languages : "uses"
    github_repositories ||--o{ commit_statistics : "tracks"
    github_repositories ||--o{ pull_requests : "contains"
    users ||--o{ coding_platform_profiles : "has"
    coding_platform_profiles ||--o{ coding_statistics : "records"
    skills ||--o{ user_skills : "categorizes"
    users ||--o{ user_skills : "declares"
    users ||--o{ skill_assessments : "receives"
    skills ||--o{ skill_assessments : "measured_in"
    skill_assessments ||--o{ skill_evidence : "supported_by"
    users ||--o{ job_descriptions : "saves"
    job_descriptions ||--o{ job_skill_requirements : "requires"
    skills ||--o{ job_skill_requirements : "referenced_by"
    job_descriptions ||--o{ job_match_reports : "produces"
    users ||--o{ job_match_reports : "views"
    users ||--o{ developer_comparisons : "runs"
    users ||--o{ learning_roadmaps : "follows"
    learning_roadmaps ||--o{ roadmap_tasks : "contains"
    users ||--o{ job_applications : "tracks"
    job_descriptions ||--o| job_applications : "linked_to"
    users ||--o{ activity_history : "logs"
    users ||--o{ sync_history : "triggers"
    users ||--o{ ai_conversation_history : "asks"
```

---

## Table Inventory (26 Tables)

| # | Table | Purpose |
|---|---|---|
| 1 | `users` | Core auth identity (`email`, `username`, `password_hash`, `role`, `enabled`) |
| 2 | `user_profiles` | Extended developer profile (`full_name`, `bio`, `avatar_url`, `target_role`, `is_public`, links) |
| 3 | `refresh_tokens` | Hashed JWT refresh tokens with expiration & revocation flag |
| 4 | `password_reset_tokens` | Hashed one-time password reset tokens with expiration |
| 5 | `connected_accounts` | Linked external accounts (`GITHUB`, `LEETCODE`, `CODEFORCES`, `GEEKSFORGEEKS`, `HACKERRANK`) |
| 6 | `oauth_tokens` | Encrypted OAuth access/refresh tokens (never sent to AI service) |
| 7 | `github_repositories` | Synced repository metadata, visibility, stars, forks, README summary |
| 8 | `repository_languages` | Per-repository byte counts and percentage language breakdown |
| 9 | `commit_statistics` | Daily/weekly commit aggregates per repository |
| 10 | `pull_requests` | Synced PR metadata and states |
| 11 | `coding_platform_profiles` | External platform handle, ratings, rankings, sync status |
| 12 | `coding_statistics` | Problem counts (easy/medium/hard), topic JSON breakdown, contest count |
| 13 | `skills` | Normalized canonical skill catalog across 9 skill categories |
| 14 | `user_skills` | User-declared, confirmed, or detected skills with evidence status |
| 15 | `skill_assessments` | Role-scoped AI/evidence assessment score, confidence, missing evidence notes |
| 16 | `skill_evidence` | Concrete evidence rows pointing to repos, PRs, or coding stats |
| 17 | `job_descriptions` | Saved raw job descriptions & extracted metadata |
| 18 | `job_skill_requirements` | Extracted required/preferred skills linked to canonical skills |
| 19 | `job_match_reports` | Compatibility percentage, matched/partial/missing/insufficient JSON & summary |
| 20 | `developer_comparisons` | Saved comparison snapshots (strictly respecting privacy flags) |
| 21 | `learning_roadmaps` | AI-generated career/interview preparation roadmaps |
| 22 | `roadmap_tasks` | Actionable daily/weekly tasks with completion tracking |
| 23 | `job_applications` | Job tracker entries (`INTERESTED`..`SELECTED`), notes, dates |
| 24 | `activity_history` | Growth timeline milestones and historical events |
| 25 | `sync_history` | Audit log of manual/scheduled sync runs and errors |
| 26 | `ai_conversation_history` | Per-user AI assistant conversation messages & session grouping |

---

## Key Design Decisions

- **Monetary/score precision**: `DECIMAL(5,2)` for proficiency and match percentages (`0.00` to `100.00`).
- **Flexible semi-structured analytics**: MySQL `JSON` columns for topic breakdowns, extracted tech stacks, and report lists, while keeping searchable attributes and foreign keys strictly relational.
- **Security at rest**: `refresh_tokens.token_hash` and `password_reset_tokens.token_hash` store SHA-256 digests, never plaintext tokens. `oauth_tokens` stores AES-encrypted ciphertext.
- **Timestamps**: Every mutable table carries `created_at` and `updated_at` (`TIMESTAMP DEFAULT CURRENT_TIMESTAMP`).
- **Cascading rules**: User-owned data uses `ON DELETE CASCADE` for clean GDPR/account-deletion semantics. Optional references (like `job_applications.job_description_id` or `job_skill_requirements.skill_id`) use `ON DELETE SET NULL`.
