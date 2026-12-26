# DevScope — REST API Reference

Base URL (local): `http://localhost:8080/api`  
Interactive Swagger UI: `http://localhost:8080/swagger-ui.html`  
Standard response envelope for errors:

```json
{
  "timestamp": "2026-12-25T14:00:00Z",
  "status": 400,
  "error": "VALIDATION_ERROR",
  "message": "Validation failed",
  "path": "/api/auth/register",
  "fieldErrors": {
    "email": "Must be a valid email address"
  }
}
```

---

## Implemented in Phase 1

### Health & System

| Method | Path | Auth | Description |
|---|---|---|---|
| `GET` | `/api/health` | Public | Backend health check including DB & AI service connectivity status |

### Authentication (`/api/auth`)

| Method | Path | Auth | Description |
|---|---|---|---|
| `POST` | `/api/auth/register` | Public | Register user, hash password (BCrypt), create profile, return JWT pair |
| `POST` | `/api/auth/login` | Public | Authenticate by email or username + password, return JWT pair |
| `POST` | `/api/auth/refresh` | Public | Rotate refresh token and issue new access token |
| `POST` | `/api/auth/logout` | Bearer | Revoke current refresh token(s) |
| `POST` | `/api/auth/forgot-password` | Public | Generate hashed reset token with expiry (never leaks email existence) |
| `POST` | `/api/auth/reset-password` | Public | Validate reset token and update password hash |
| `GET` | `/api/auth/me` | Bearer | Return currently authenticated user summary |

### Developer Profile (`/api/profile`)

| Method | Path | Auth | Description |
|---|---|---|---|
| `GET` | `/api/profile` | Bearer | Get authenticated user's profile, connected accounts, skills, and sync status |
| `PUT` | `/api/profile` | Bearer | Update display name, bio, location, avatar URL, target role, public visibility, social links |
| `PUT` | `/api/profile/username` | Bearer | Update username (validated for uniqueness) |
| `PUT` | `/api/profile/password` | Bearer | Change password after verifying current password |
| `GET` | `/api/profile/skills` | Bearer | List user skills (self-reported & evidenced) |
| `POST` | `/api/profile/skills` | Bearer | Add or confirm a skill (`skillId` or `skillName`, `proficiencyLevel`, `source`) |
| `DELETE` | `/api/profile/skills/{userSkillId}` | Bearer | Remove a user skill belonging to the authenticated user |
| `GET` | `/api/skills/catalog` | Bearer | List normalized skill catalog grouped by category |
| `POST` | `/api/profile/sync` | Bearer | Trigger manual sync record (in Phase 1 records honest status of unconnected platforms) |
| `GET` | `/api/dashboard/summary` | Bearer | Unified dashboard summary with real DB counts and explicit connection/data availability flags |

---

## FastAPI AI Microservice (`http://localhost:8001`)

| Method | Path | Phase | Description |
|---|---|---|---|
| `GET` | `/health` | 1 | Service health + active LLM provider (`mock` or configured provider) |
| `GET` | `/api/v1/status` | 1 | Lists AI module capabilities and readiness |
| `POST` | `/api/v1/skills/analyze` | 4 | Evidence-based skill assessment |
| `POST` | `/api/v1/jobs/analyze` | 6 | Job description extraction & skill match |
| `POST` | `/api/v1/compare` | 5 | Developer profile comparison summary |
| `POST` | `/api/v1/roadmaps/generate` | 7 | Personalized roadmap generation |
| `POST` | `/api/v1/chat` | 7 | Context-aware AI assistant response |

---

## Planned Backend Endpoints (Phases 2–8)

- **GitHub (Phase 2)**: `/api/github/connect`, `/api/github/callback`, `/api/github/repositories`, `/api/github/analytics`, `/api/github/commits`
- **Coding Platforms (Phase 3)**: `/api/platforms/leetcode`, `/api/platforms/codeforces`, `/api/platforms/geeksforgeeks`, `/api/platforms/hackerrank`
- **Skill Analysis (Phase 4)**: `/api/skills/assessment`, `/api/skills/gaps`, `/api/skills/evidence`
- **Developer Comparison (Phase 5)**: `/api/compare/developers`
- **Job Analysis (Phase 6)**: `/api/jobs/analyze`, `/api/jobs/history`, `/api/jobs/prepare`
- **Roadmaps (Phase 7)**: `/api/roadmaps`, `/api/roadmaps/generate`, `/api/roadmaps/progress`
- **Applications (Phase 8)**: `/api/applications`, `/api/applications/status`
- **AI Assistant (Phase 7)**: `/api/ai/chat`
