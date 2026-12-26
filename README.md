<<<<<<< HEAD
# DevScope — AI-Powered Developer Intelligence & Career Growth Platform

DevScope consolidates a developer's GitHub engineering footprint, competitive programming statistics, verified technical skills, and career targets into a unified intelligence platform.

> **Current Status: Complete — All 8 Phases Implemented & Verified**  
> All 15 frontend pages, all 9 intelligence & career modules, Spring Boot 3 REST APIs, FastAPI AI microservice (with live Gemini / OpenAI / Groq support), normalized 26-table MySQL 8 schema + Flyway migrations, and deployment blueprints (`frontend/vercel.json`, `backend/Dockerfile`, `ai-service/Dockerfile`, `render.yaml`) are implemented and verified.

---

## Architecture Overview

```
React + Vite (5173)  ──REST/JWT──▶  Spring Boot 3 (8080)  ──MySQL/JPA/Flyway──▶  MySQL 8 (3306)
                                           │
                                           ├──HTTP/JSON (no secrets)──▶  FastAPI AI Service (8001) ──▶ Configurable LLM
                                           └──HTTPS (Phase 2/3)───────▶  GitHub, LeetCode, Codeforces
```

- **Frontend (`frontend/`)**: React 18, Vite, JavaScript, Tailwind CSS, React Router, Axios, Recharts, Lucide React.
- **Backend (`backend/`)**: Java 21 target, Spring Boot 3.4, Spring Web, Spring Security, OAuth2 Client, JWT (jjwt), Spring Data JPA, Hibernate, Flyway, MySQL 8, Bean Validation, Springdoc OpenAPI.
- **AI Microservice (`ai-service/`)**: Python 3, FastAPI, Uvicorn, Pydantic v2, configurable LLM provider (`mock` fallback when no key is set so the service works cleanly offline).
- **Database (`database/`)**: Normalized MySQL 8 schema (24 tables), Flyway migrations, seed taxonomy for skills & developer roles, Workbench-ready scripts.

---

## Project Structure

```
DevScope/
├── frontend/      # Independent React + Vite web app (VS Code)
├── backend/       # Independent Spring Boot Maven project (IntelliJ IDEA)
├── ai-service/    # Independent Python FastAPI microservice (VS Code / PyCharm)
├── database/      # MySQL Workbench SQL scripts, seed data, schema docs
├── docs/          # Architecture, API reference, ER diagrams
├── .env.example
├── .gitignore
└── README.md
```

---

## Independent Startup Instructions

### 1. Database — MySQL 8

Create the database in MySQL Workbench or CLI:

```sql
CREATE DATABASE devscope CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

Flyway runs `backend/src/main/resources/db/migration/V1__init_schema.sql` and `V2__seed_skills.sql` automatically when Spring Boot starts. Alternatively, you can inspect and run `database/schema.sql` and `database/seed_skills.sql` directly in MySQL Workbench.

> **No local MySQL yet?** You can run the backend immediately using the optional H2 in-memory profile (`h2`), which mimics MySQL syntax:
> `SPRING_PROFILES_ACTIVE=h2` (see below).

### 2. Backend — Spring Boot (`backend/`)

Requirements: JDK 21+ and Maven 3.9+ (or import `backend/pom.xml` in IntelliJ IDEA).

```bash
cd backend

# With MySQL 8 (default profile):
# Set DB_HOST, DB_PORT, DB_NAME, DB_USERNAME, DB_PASSWORD, JWT_SECRET
mvn spring-boot:run

# Quick local smoke test without MySQL (in-memory H2 in MySQL mode):
mvn spring-boot:run -Dspring-boot.run.profiles=h2
```

- API Base URL: `http://localhost:8080/api`
- Health Check: `http://localhost:8080/api/health`
- Swagger UI: `http://localhost:8080/swagger-ui.html`
- OpenAPI JSON: `http://localhost:8080/v3/api-docs`

### 3. AI Microservice — FastAPI (`ai-service/`)

Requirements: Python 3.10+.

```bash
cd ai-service
python -m venv .venv

# Windows PowerShell:
.\.venv\Scripts\Activate.ps1
# macOS / Linux:
# source .venv/bin/activate

pip install -r requirements.txt
copy .env.example .env   # Windows (cp .env.example .env on Unix)
uvicorn main:app --reload --port 8001
```

- Health Check: `http://localhost:8001/health`
- Interactive Docs: `http://localhost:8001/docs`

### 4. Frontend — React + Vite (`frontend/`)

Requirements: Node.js 20+ and npm.

```bash
cd frontend
copy .env.example .env   # Windows (cp .env.example .env on Unix)
npm install
npm run dev
```

- Web App: `http://localhost:5173`

> **Windows PowerShell note:** If script execution policy blocks `npm`, use `npm.cmd install` and `npm.cmd run dev`.

---

## Documentation

- [System Architecture](docs/ARCHITECTURE.md)
- [REST API Reference](docs/API.md)
- [Database Design & ER Diagram](docs/DATABASE.md)
- [Database Scripts Guide](database/README.md)

---

## Implementation Phases

| Phase | Module | Status |
|---|---|---|
| Phase 1 | Foundation, Auth (JWT), Profile, Custom Skills, DB Schema, Dashboard, FastAPI Core | Implemented |
| Phase 2 | GitHub OAuth & PAT (AES-256-GCM), Repo Sync, Commit/PR & Project Intelligence | Implemented |
| Phase 3 | Coding Platforms (Codeforces, LeetCode, HackerRank, GeeksforGeeks URL/Handle Sync) | Implemented |
| Phase 4 | Evidence-Based AI Skill Gap Analyzer (9 categories, 8 roles, Radar/Bar charts) | Implemented |
| Phase 5 | Developer Comparison (GitHub Public + Opted-in DevScope Peers, Privacy Enforced) | Implemented |
| Phase 6 | AI Job Description Analyzer, Skill Confirmation & "Prepare Me For This Job" | Implemented |
| Phase 7 | Personalized AI Roadmap Generator & Live LLM-Powered AI Assistant Chat | Implemented |
| Phase 8 | Job Application Tracker, Developer Growth Timeline & Deployment Blueprints | Implemented |

---

## Production Deployment Guide

1. **MySQL 8 Database**: Provision a managed MySQL 8 instance (Aiven, Railway, PlanetScale/RDS) and create the `devscope` database. Flyway executes `V1__init_schema.sql` and `V2__seed_skills.sql` automatically on Spring Boot startup.
2. **FastAPI AI Service (`ai-service/`)**: Deploy via `ai-service/Dockerfile` or `render.yaml`. Configure `LLM_PROVIDER`, `LLM_API_KEY`, `LLM_MODEL`, and `AI_INTERNAL_API_KEY`.
3. **Spring Boot Backend (`backend/`)**: Deploy via `backend/Dockerfile` or `render.yaml` with `SPRING_PROFILES_ACTIVE=prod`, DB credentials, `JWT_SECRET`, `TOKEN_ENCRYPTION_SECRET`, `AI_SERVICE_URL`, `AI_INTERNAL_API_KEY`, and `CORS_ALLOWED_ORIGINS`.
4. **React Frontend (`frontend/`)**: Deploy to Vercel (uses `frontend/vercel.json` for SPA routing) with `VITE_API_BASE_URL=https://your-backend-url/api`.

---

## Data Integrity Principles

1. Never fabricate user statistics as real data. Unconnected integrations show honest connection states and empty states.
2. Missing GitHub evidence is never equated to lack of knowledge — skill states distinguish `DEMONSTRATED`, `PARTIALLY_DEMONSTRATED`, `INSUFFICIENT_EVIDENCE`, and `SELF_REPORTED`.
3. OAuth tokens and passwords never leave the Spring Boot security boundary and are never forwarded to the Python AI service.
=======
# devscope
>>>>>>> a54846246a04815da75d355b7e8e71826bcce52a
