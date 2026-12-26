# DevScope — System Architecture

## 1. High-Level System Architecture

```mermaid
flowchart LR
    User["Developer Browser"] --> FE["React + Vite Frontend\n(:5173)"]
    FE -->|"HTTPS REST + JWT\nAxios Interceptors"| BE["Spring Boot 3 Backend\n(:8080)"]
    BE -->|"Spring Data JPA\nHibernate + Flyway"| DB[("MySQL 8\n(:3306)")]
    BE -->|"Internal HTTP + X-API-Key\n(Sanitized context only)"| AI["FastAPI AI Service\n(:8001)"]
    AI --> LLM["Configurable LLM Provider\n(OpenAI / Gemini / Anthropic / Mock)"]
    BE -->|"OAuth2 + REST/GraphQL"| GH["GitHub API"]
    BE -->|"REST API"| CF["Codeforces API"]
    BE -->|"GraphQL / Permitted Adapter"| LC["LeetCode Data Adapter"]
```

### Architectural Principles

1. **Three independently runnable & deployable services**:
   - `frontend/` (Vercel) — UI, routing, state, interactive Recharts visualizations.
   - `backend/` (Render / Railway / AWS) — Single source of truth for auth, persistence, external API sync, security, and business logic.
   - `ai-service/` (Render / Fly.io / Cloud Run) — Stateless AI orchestration with Pydantic-validated JSON contracts and pluggable LLM providers.
2. **Zero-secret AI boundary**: The Spring Boot backend strips passwords, JWTs, OAuth tokens, and private emails before sending structured developer context to FastAPI.
3. **Graceful degradation**: External platform outages and unconfigured LLM keys never crash the platform; every response carries explicit availability/status metadata (`CONNECTED`, `NOT_CONNECTED`, `SYNC_FAILED`, `PARTIAL_DATA`, `DEMO`).
4. **Evidence-based analytics**: Raw counts (commits, problems solved) are never equated directly to proficiency. Every skill assessment binds scores to explicit evidence records and confidence levels.

---

## 2. Project Folder Structure

```
DevScope/
├── frontend/
│   ├── public/
│   ├── src/
│   │   ├── assets/
│   │   ├── components/
│   │   │   ├── common/          # Button, Card, Badge, Modal, Toast, EmptyState, Skeleton
│   │   │   ├── layout/          # AppLayout, Sidebar, TopBar, ThemeToggle
│   │   │   └── dashboard/       # StatCard, ConnectionStatusCard, ModulePlaceholder
│   │   ├── context/             # AuthContext, ThemeContext, ToastContext
│   │   ├── hooks/               # useAuth, useTheme, useToast
│   │   ├── pages/               # Landing, Login, Register, Forgot/ResetPassword, Dashboard,
│   │   │                        # Profile, Settings, + clean Phase 2–8 module pages
│   │   ├── routes/              # ProtectedRoute, PublicRoute, AppRoutes
│   │   ├── services/            # api.js (Axios + JWT refresh), authService, profileService, systemService
│   │   ├── utils/               # constants, formatters, validators
│   │   ├── App.jsx
│   │   ├── index.css
│   │   └── main.jsx
│   ├── index.html
│   ├── package.json
│   ├── tailwind.config.js
│   ├── postcss.config.js
│   └── vite.config.js
│
├── backend/
│   ├── pom.xml
│   └── src/
│       ├── main/
│       │   ├── java/com/devscope/
│       │   │   ├── DevScopeApplication.java
│       │   │   ├── config/          # CorsConfig, OpenApiConfig, WebClientConfig, AsyncConfig
│       │   │   ├── controller/      # AuthController, ProfileController, HealthController,
│       │   │   │                    # IntegrationStatusController
│       │   │   ├── dto/             # auth/, profile/, common/, ai/
│       │   │   ├── entity/          # JPA entities matching MySQL schema
│       │   │   ├── exception/       # GlobalExceptionHandler, custom exceptions
│       │   │   ├── integration/     # ai/AiServiceClient (+ placeholders for github/, coding/)
│       │   │   ├── mapper/          # UserMapper, ProfileMapper
│       │   │   ├── repository/      # Spring Data JPA repositories
│       │   │   ├── security/        # JwtService, JwtAuthenticationFilter, SecurityConfig,
│       │   │   │                    # CustomUserDetailsService, SecurityUtils
│       │   │   └── service/         # AuthService, ProfileService, SkillService, SyncService
│       │   └── resources/
│       │       ├── application.yml
│       │       ├── application-h2.yml
│       │       ├── application-prod.yml
│       │       └── db/migration/
│       │           ├── V1__init_schema.sql
│       │           └── V2__seed_skills.sql
│       └── test/
│           └── java/com/devscope/
│
├── ai-service/
│   ├── main.py
│   ├── requirements.txt
│   ├── .env.example
│   ├── routers/         # health.py, skills.py, jobs.py, compare.py, roadmaps.py, chat.py
│   ├── services/        # llm_client.py, skill_analyzer.py, job_analyzer.py, comparator.py,
│   │                    # roadmap_generator.py, chat_assistant.py
│   ├── models/          # Internal domain models
│   ├── schemas/         # Pydantic v2 request/response schemas
│   ├── prompts/         # Prompt templates per capability
│   ├── utils/           # config.py, security.py, logging_config.py
│   └── tests/           # pytest API tests
│
├── database/
│   ├── schema.sql       # Full MySQL Workbench reference script
│   ├── seed_skills.sql  # Reference skills taxonomy & role mappings
│   └── README.md        # Setup & Workbench instructions
│
├── docs/
│   ├── ARCHITECTURE.md
│   ├── API.md
│   └── DATABASE.md
│
├── .env.example
├── .gitignore
└── README.md
```

---

## 3. Spring Boot Layered Architecture

- **Controllers**: Thin HTTP adapters performing `@Valid` DTO validation and delegating strictly to services.
- **Services**: Transactional business logic, ownership checks (`SecurityUtils.getCurrentUserId()`), password hashing, token lifecycle, and sync orchestration.
- **Repositories**: Spring Data JPA interfaces with derived queries and indexes matching foreign keys.
- **Security**: Stateless JWT filter chain (`HS256`), short-lived access token (15 min) + rotated refresh token (7 days) stored hashed in `refresh_tokens`, BCrypt password encoding (strength 12), CORS allowlist, per-user isolation.
- **Integrations**: Typed HTTP clients for the FastAPI AI service (Phase 1) and future GitHub / LeetCode / Codeforces clients (Phases 2–3).
- **Exceptions**: Centralized `@RestControllerAdvice` returning consistent JSON error envelopes with HTTP status, error code, message, field errors, and timestamp.

---

## 4. FastAPI AI Microservice Architecture

- Exposes REST JSON endpoints under `/api/v1/...` protected by optional `X-Internal-API-Key` header in production.
- **Provider Abstraction (`services/llm_client.py`)**:
  - `mock` (default when no API key is configured): Returns deterministic, clearly labelled structured baseline output so the whole stack runs and tests cleanly offline.
  - `openai` / `openai_compatible` / `gemini` / `anthropic`: Pluggable adapters configured solely via environment variables (`LLM_PROVIDER`, `LLM_API_KEY`, `LLM_MODEL`, `LLM_BASE_URL`).
- All outputs are validated against Pydantic v2 schemas before returning to Spring Boot.

---

## 5. External API Credential Requirements

| Integration | Phase | Credentials Needed | Official / Notes |
|---|---|---|---|
| MySQL 8 | 1 | `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USERNAME`, `DB_PASSWORD` | Local MySQL 8 or managed MySQL (Aiven, Railway, RDS). |
| SMTP Mail (optional) | 1 | `MAIL_HOST`, `MAIL_PORT`, `MAIL_USERNAME`, `MAIL_PASSWORD` | For emailing password-reset links (in dev, reset token is logged / returned safely for testing). |
| GitHub OAuth & API | 2 | `GITHUB_CLIENT_ID`, `GITHUB_CLIENT_SECRET`, `GITHUB_REDIRECT_URI` | Create OAuth App at GitHub → Settings → Developer settings. Supports REST v3 + GraphQL v4. |
| Codeforces API | 3 | None (public API) | Official public REST API (`https://codeforces.com/api`). Rate-limit to ≤1 req/2s. |
| LeetCode Data | 3 | None (public GraphQL endpoint) | Community/public GraphQL endpoint; subject to change — handle gracefully with explicit `PARTIAL_DATA` / `SYNC_FAILED` status. |
| GFG / HackerRank | 3 | None (manual/limited) | Neither provides a stable official public stats API; clearly mark unavailable metrics instead of scraping aggressively or fabricating data. |
| LLM Provider | 4–7 | `LLM_PROVIDER`, `LLM_API_KEY`, `LLM_MODEL` | OpenAI, Google Gemini, Anthropic, or any OpenAI-compatible endpoint. |

---

## 6. Phase-by-Phase Implementation Plan

1. **Phase 1 — Foundation (Current)**: Project structure, full MySQL 8 schema & Flyway migrations, Spring Boot auth (register, login, logout, refresh, forgot/reset password, profile & skills CRUD, health), FastAPI AI service skeleton & health, React + Vite design system (dark/light themes, collapsible sidebar, landing/auth/dashboard/profile/settings pages).
2. **Phase 2 — GitHub Intelligence**: OAuth2 connect flow with `state` validation & AES token encryption, async repo/language/commit/PR/issue sync, GitHub analytics page, project tech-stack detector.
3. **Phase 3 — Coding Platform Intelligence**: Codeforces official API integration, LeetCode GraphQL adapter with resilience, honest GFG/HackerRank connectors, unified coding statistics charts & sync history.
4. **Phase 4 — AI Skill Gap Analyzer**: Evidence aggregation engine, FastAPI scoring prompt/service, target role templates, `DEMONSTRATED` / `PARTIALLY_DEMONSTRATED` / `INSUFFICIENT_EVIDENCE` / `SELF_REPORTED` breakdown & radar/bar visualizations.
5. **Phase 5 — Developer Comparison**: Public GitHub lookup + opted-in DevScope user comparison, side-by-side radar charts, AI narrative comparison summary.
6. **Phase 6 — AI Job Description Analyzer**: JD paste & extraction, requirement-vs-evidence matching, user skill confirmation overrides, compatibility reports, "Prepare Me For This Job" trigger.
7. **Phase 7 — AI Roadmap Generator & Chat Assistant**: Personalized multi-week roadmaps with task tracking, progress % calculations, interview prep, context-aware AI assistant chat with persisted history.
8. **Phase 8 — Career Management & Deployment**: Job application Kanban/table tracker with analytics, developer growth timeline milestones, comprehensive unit/integration test suites, deployment configs (Vercel + Render + Managed MySQL).
