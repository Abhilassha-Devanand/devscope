import re
from schemas.chat import ChatRequest, ChatResponse
from services.llm_client import llm_client

ROLE_GUIDES: dict[str, dict[str, list[str]]] = {
    "data analyst": {
        "core": ["SQL (joins, CTEs, window functions)", "Excel / Google Sheets (pivot tables, lookups)", "Python (Pandas, NumPy) or R", "Data Visualization (Power BI, Tableau, Matplotlib)", "Statistics & Probability (distributions, A/B testing, hypothesis testing)", "Data Cleaning & Exploratory Data Analysis (EDA)"],
        "bonus": ["ETL basics & dbt", "Cloud warehouses (BigQuery, Snowflake, Redshift)", "Business storytelling & KPI dashboards", "Basic Git & SQL query optimization"],
        "projects": ["End-to-end sales/churn KPI dashboard in Power BI or Tableau backed by SQL", "Customer cohort & retention analysis notebook in Python (Pandas + Seaborn)"],
    },
    "data scientist": {
        "core": ["Python (NumPy, Pandas, Scikit-learn)", "Statistics, Probability & Linear Algebra", "SQL & Data Wrangling", "Feature Engineering & Model Evaluation", "Supervised & Unsupervised Machine Learning", "Data Visualization & Experiment Design (A/B Testing)"],
        "bonus": ["Deep Learning (PyTorch / TensorFlow)", "NLP / Time Series Forecasting", "MLflow, Docker & basic cloud deployment", "Spark for large datasets"],
        "projects": ["Churn or demand forecasting pipeline with cross-validation & SHAP explainability", "Deployed recommendation or NLP classifier API using FastAPI + Docker"],
    },
    "machine learning engineer": {
        "core": ["Python & Production Software Engineering", "PyTorch or TensorFlow", "Data Structures, Algorithms & Complexity", "ML Pipelines, Feature Stores & Model Evaluation", "Docker, Kubernetes & CI/CD for ML (MLOps)", "REST API Serving (FastAPI / Triton / TorchServe)"],
        "bonus": ["Distributed training & GPU optimization", "LLM fine-tuning / RAG / Vector DBs", "Cloud ML (AWS SageMaker / GCP Vertex AI)", "Model monitoring & drift detection"],
        "projects": ["RAG document Q&A microservice with FastAPI, embeddings, eval harness & Docker", "End-to-end MLOps pipeline with automated retraining & drift alerts"],
    },
    "java developer": {
        "core": ["Java 17/21 (Collections, Streams, Concurrency, JVM internals)", "Spring Boot (REST APIs, DI, Validation, Profiles)", "Spring Data JPA / Hibernate & MySQL/PostgreSQL", "Spring Security (JWT, OAuth2, RBAC)", "Unit & Integration Testing (JUnit 5, Mockito)", "Git, Maven/Gradle & Clean OOP / SOLID Design"],
        "bonus": ["Docker & CI/CD (GitHub Actions)", "Redis caching & Kafka/RabbitMQ messaging", "Microservices & Observability (Actuator, OpenTelemetry)", "System Design & Query Tuning"],
        "projects": ["Multi-role SaaS REST API with Spring Boot, Flyway, JWT + refresh tokens & JUnit tests", "Event-driven order service with Kafka, Redis cache & Docker Compose"],
    },
    "backend developer": {
        "core": ["One strong backend stack (Java/Spring Boot, Python/FastAPI, Node/Express, or Go)", "REST API Design, OpenAPI & Auth (JWT / OAuth2)", "Relational DBs (MySQL/PostgreSQL), Indexing & Transactions", "Caching (Redis) & Async Processing / Queues", "Testing, Logging, Error Handling & Security", "Data Structures, Algorithms & System Design"],
        "bonus": ["Docker, Kubernetes & Cloud (AWS/GCP/Render)", "Microservices & Rate Limiting", "GraphQL & gRPC", "Observability (metrics, tracing)"],
        "projects": ["High-read API with Redis caching, rate limiting, Flyway migrations & integration tests", "Webhook / job queue microservice with retry/dead-letter handling"],
    },
    "frontend developer": {
        "core": ["HTML5, Semantic Markup & Accessibility (a11y)", "Modern CSS, Flexbox/Grid & Tailwind CSS", "JavaScript (ES6+, async/await, closures, DOM)", "TypeScript", "React (Hooks, routing, performance, state management)", "REST/GraphQL API integration & error/loading states"],
        "bonus": ["Next.js (SSR / SSG / App Router)", "Testing (Vitest, React Testing Library, Playwright)", "Core Web Vitals & bundle optimization", "Design systems & Storybook"],
        "projects": ["Interactive SaaS analytics dashboard with dark/light theme, charts & responsive states", "Accessible component library documented with Storybook & tested with RTL"],
    },
    "full-stack developer": {
        "core": ["React + JavaScript/TypeScript + Tailwind CSS", "Backend Framework (Spring Boot, Node.js, or FastAPI)", "SQL (MySQL/PostgreSQL) & ORM / Migrations", "Authentication (JWT, OAuth2, sessions, CORS)", "Git workflows, REST API Design & Testing", "Deployment (Docker, Vercel, Render/AWS)"],
        "bonus": ["Redis caching & background jobs", "CI/CD pipelines & monitoring", "WebSockets / real-time updates", "System Design fundamentals"],
        "projects": ["Full-stack SaaS platform (like DevScope!) with separate frontend, API, DB & auth", "Real-time collaborative Kanban board with WebSockets & PostgreSQL"],
    },
    "software engineer": {
        "core": ["Data Structures & Algorithms (arrays, trees, graphs, DP)", "One primary OOP/systems language (Java, C++, Python, Go)", "CS Fundamentals (OS, DBMS, Computer Networks, OOP)", "Git, Debugging, Testing & Clean Code", "REST APIs & Relational Databases", "System Design basics (scaling, caching, DB sharding)"],
        "bonus": ["Cloud & Docker fundamentals", "CI/CD & automated testing", "Strong project architecture documentation", "Open-source contributions / code reviews"],
        "projects": ["Production-grade web app with clean layered architecture, tests & live deployment", "Systems project (e.g., custom HTTP server, rate limiter, or mini search index)"],
    },
}

TECH_TIPS: dict[str, str] = {
    "docker": "**Docker** packages your app + runtime into portable containers. Focus on: `Dockerfile` multi-stage builds (smaller images), `.dockerignore`, `docker-compose.yml` for multi-service stacks (app + DB + Redis), environment variables (never hardcode secrets), and healthchecks.",
    "kubernetes": "**Kubernetes (K8s)** orchestrates containerized apps at scale. Learn Pods, Deployments, Services, ConfigMaps/Secrets, Ingress, Horizontal Pod Autoscaling, and liveness/readiness probes. Start locally with `minikube` or `kind`.",
    "spring boot": "**Spring Boot** shines for production Java backends. Master layered architecture (`controller → service → repository`), DTOs + Bean Validation, `@RestControllerAdvice` global errors, Spring Data JPA + Flyway migrations, Spring Security (JWT/OAuth2), and JUnit/Mockito testing.",
    "react": "**React** core mastery: component composition, `useState`/`useEffect`/`useMemo`/`useCallback` (and when *not* to use them), Context vs Zustand/Redux, clean API loading/error/empty states, React Router, and TypeScript.",
    "sql": "**SQL** is high-leverage across every engineering & analyst role. Practice `INNER`/`LEFT` joins, `GROUP BY`/`HAVING`, CTEs (`WITH`), window functions (`ROW_NUMBER`, `RANK`, `LAG`/`LEAD`), indexing (`EXPLAIN`), and normalization (1NF–3NF).",
    "redis": "**Redis** is an in-memory data store used for caching (cache-aside pattern), rate limiting, session storage, and pub/sub queues. Understand TTLs, cache invalidation, eviction policies (`LRU`), and hot-key issues.",
    "kafka": "**Apache Kafka** is a distributed event-streaming platform. Learn topics, partitions, consumer groups, offsets, ordering guarantees, idempotent producers, and dead-letter topics for microservices decoupling.",
    "aws": "**AWS** essentials for developers: **IAM** (least privilege), **EC2 / ECS** (compute), **S3** (object storage), **RDS** (managed MySQL/Postgres), **Lambda** (serverless), **CloudWatch** (logs/metrics), and VPC basics.",
    "system design": "**System Design** checklist: clarify functional/non-functional requirements, estimate QPS & storage, sketch high-level API + DB schema, identify bottlenecks, add caching/queues/load balancing, and clearly state trade-offs.",
    "resume": "**Strong SWE Resume tips:** lead bullets with strong action verbs + concrete impact/metrics, highlight tech stack accurately, link live deployments + clean GitHub READMEs, and tailor keywords honestly to each JD using DevScope's Job Analyzer.",
    "python": "**Python** strengths span backend (`FastAPI`/`Django`), data (`Pandas`/`NumPy`), and AI (`PyTorch`). Focus on type hints, Pydantic v2 validation, virtual environments, async/await, and `pytest`.",
}


def _build_system_prompt(req: ChatRequest) -> str:
    ctx = req.context
    return (
        "You are DevScope AI, a sharp, concise, ChatGPT-quality developer career assistant embedded inside DevScope.\n"
        "Answer ANY question naturally, directly, and helpfully using clean Markdown formatting (headings, bullets, bold, inline code).\n"
        "Never give repetitive canned replies; always tailor your response to the user's exact question.\n"
        "When relevant to the user's career/skills, ground your advice in their real profile snapshot below (and never treat missing evidence as lack of knowledge):\n"
        f"- Username: @{ctx.username}\n"
        f"- Target Role: {ctx.target_role}\n"
        f"- Synced GitHub Repos: {ctx.github_repos}\n"
        f"- GitHub Languages: {', '.join(ctx.github_languages) or 'none synced yet'}\n"
        f"- GitHub Technologies: {', '.join(ctx.github_technologies) or 'none detected yet'}\n"
        f"- Coding Problems Solved: {ctx.problems_solved} (highest rating: {ctx.highest_rating or 'unrated'})\n"
        f"- Demonstrated Skills: {', '.join(ctx.demonstrated_skills) or 'none assessed yet'}\n"
        f"- Skill Gaps / Insufficient Evidence: {', '.join(ctx.skill_gaps) or 'none assessed yet'}\n"
        f"- Self-Reported Skills: {', '.join(ctx.self_reported_skills) or 'none declared yet'}\n"
        f"- Saved Job Analyses: {ctx.saved_jobs_count} (missing JD skills: {', '.join(ctx.top_missing_job_skills) or 'none'})\n"
    )


def _match_role_in_query(q: str) -> str | None:
    aliases = {
        "data analyst": ["data analyst", "data analytics", "business analyst", "bi analyst"],
        "data scientist": ["data scientist", "data science"],
        "machine learning engineer": ["ml engineer", "machine learning engineer", "machine learning", "ai engineer"],
        "java developer": ["java developer", "java backend", "java engineer", "spring boot developer"],
        "backend developer": ["backend developer", "backend engineer", "back-end", "backend"],
        "frontend developer": ["frontend developer", "frontend engineer", "front-end", "frontend"],
        "full-stack developer": ["full-stack", "fullstack", "full stack"],
        "software engineer": ["software engineer", "swe", "sde"],
    }
    for role, terms in aliases.items():
        if any(t in q for t in terms):
            return role
    return None


def _smart_local_reply(req: ChatRequest) -> tuple[str, list[str]]:
    raw = req.message.strip()
    q = raw.lower()
    ctx = req.context
    user_langs_lower = {l.lower() for l in ctx.github_languages}
    lang_str = ", ".join(ctx.github_languages[:6]) if ctx.github_languages else "no synced GitHub languages yet"
    tech_str = ", ".join(ctx.github_technologies[:8]) if ctx.github_technologies else "none detected yet"
    gaps_str = ", ".join(ctx.skill_gaps[:5]) if ctx.skill_gaps else "none assessed yet (run Skill Gap Analyzer)"
    demo_str = ", ".join(ctx.demonstrated_skills[:5]) if ctx.demonstrated_skills else "none corroborated yet"

    # 1. Pure greetings / casual conversation (warm & natural, like ChatGPT)
    if re.fullmatch(r"(hi|hello|hey|yo|sup|good morning|good afternoon|good evening|hii+|heyy+|namaste)[!. ]*", q):
        return (
            f"Hey **@{ctx.username}**! 👋 Good to see you. What are we working on today?",
            [
                "What skills do I need for a Data Analyst?",
                "Review my GitHub profile",
                "What should I learn this week?",
            ],
        )

    if re.search(r"\b(how (are|r|u) (you|u)|how u doing|how'?s it going|what'?s up|how do you do|how are things)\b", q):
        return (
            f"Doing great, thanks for asking **@{ctx.username}**! 😊 Ready to help you level up your **{ctx.target_role}** prep, "
            "explore a new career path, break down a tricky concept, or review your GitHub projects. What's on your mind?",
            [
                "Skills needed for Data Analyst",
                "Review my GitHub profile",
                "Explain Docker simply",
            ],
        )

    if re.search(r"\b(who are you|what are you|what can you do|your name|help me)\b", q):
        return (
            "I'm **DevScope AI** — your personal developer career & coding assistant. Here's what we can chat about:\n\n"
            "- **Career paths:** *\"Skills needed for Data Analyst / Backend / ML Engineer\"*\n"
            "- **Your profile:** *\"Review my GitHub profile\"* or *\"What are my weakest skills?\"*\n"
            "- **Tech concepts:** *\"Explain Docker / Spring Boot / SQL / Redis / Kafka\"*\n"
            "- **Prep & projects:** *\"What should I learn this week?\"*, *\"Project ideas\"*, *\"Interview prep\"*\n\n"
            "Just ask naturally — I'll tailor everything to your actual DevScope workspace!",
            [
                "Review my GitHub profile",
                "Skills needed for Java Developer",
                "Which projects should I build next?",
            ],
        )

    if re.fullmatch(r"(bye|goodbye|see ya|cya|good night|gn|take care|ttyl)[!. ]*", q):
        return (
            f"Take care, **@{ctx.username}**! Come back anytime when you're ready to keep building. 👋",
            [],
        )

    if re.search(r"\b(bored|tired|stressed|demotivated|overwhelmed|stuck|confused)\b", q):
        return (
            "That's completely normal when you're learning and preparing for tech roles — don't try to tackle everything at once.\n\n"
            "**Simple reset:** pick just **one** tiny win for today (one 20-minute SQL/DSA problem, or one small README/test tweak on a repo). "
            "Momentum beats intensity every time. Want me to pick a quick 20-minute task for you?",
            ["Give me one 20-minute task", "What should I learn this week?"],
        )

    if "20-minute" in q or "tiny win" in q or "quick task" in q:
        lang = ctx.github_languages[0] if ctx.github_languages else "your main language"
        return (
            f"**Your 20-minute win:**\n\n"
            f"1. Pick one medium-easy problem in **{lang}** (e.g., Two Sum, Valid Parentheses, or Top K Frequent).\n"
            f"2. Solve it cleanly without looking up hints for the first 12 minutes.\n"
            f"3. Write 2 lines noting its time & space complexity.\n\n"
            "Done! Tell me when you've knocked it out.",
            ["Another quick task", "Skills needed for Backend Developer"],
        )

    if re.fullmatch(r"(thanks|thank you|thx|ty|awesome|great|nice|cool|ok|okay|got it|sounds good)[!. ]*", q):
        return (
            "You got it! 😊 Anything else you want to explore or work on?",
            ["What should I learn this week?", "Review my GitHub profile"],
        )

    # 2. Specific role skills / roadmap / requirements question (e.g. "skills needed for data analyst")
    matched_role = _match_role_in_query(q)
    if matched_role and any(w in q for w in ["skill", "need", "require", "roadmap", "learn", "become", "how to", "prepare", "what is", "role", "job"]):
        guide = ROLE_GUIDES[matched_role]
        title = matched_role.title()

        # Check overlap with user's actual synced GitHub languages / skills
        have_notes = []
        if matched_role in {"data analyst", "data scientist", "machine learning engineer"} and "python" in user_langs_lower:
            have_notes.append("**Python** (detected on your GitHub)")
        if matched_role in {"java developer", "backend developer", "full-stack developer", "software engineer"} and "java" in user_langs_lower:
            have_notes.append("**Java** (detected on your GitHub)")
        if matched_role in {"frontend developer", "full-stack developer"} and ("javascript" in user_langs_lower or "typescript" in user_langs_lower):
            have_notes.append("**JavaScript / TypeScript** (detected on your GitHub)")
        if "css" in user_langs_lower and matched_role in {"frontend developer", "full-stack developer"}:
            have_notes.append("**HTML/CSS** (detected on your GitHub)")

        overlap_block = (
            f"\n**Where you already have head-start evidence:** {', '.join(have_notes)}.\n"
            if have_notes
            else f"\n*Tip:* Update your target role or sync more repos/skills so I can map your exact overlap with **{title}**.\n"
        )

        core_md = "\n".join(f"- {s}" for s in guide["core"])
        bonus_md = "\n".join(f"- {s}" for s in guide["bonus"])
        proj_md = "\n".join(f"- {p}" for p in guide["projects"])
        reply = (
            f"### Skills Needed for a {title}\n\n"
            f"**Core Must-Have Skills:**\n{core_md}\n\n"
            f"**Strong Bonus / Differentiators:**\n{bonus_md}\n"
            f"{overlap_block}\n"
            f"**Best Portfolio Projects to Prove It:**\n{proj_md}\n\n"
            f"You can also switch your target role to **{title}** in **Skill Gap Analyzer** or paste a real {title} job description into **Job Analyzer** to get an exact match score!"
        )
        return (
            reply,
            [
                f"Suggest a 4-week study plan for {title}",
                f"Common interview questions for {title}",
                "How can I improve my GitHub portfolio?",
            ],
        )

    # 3. Specific technology deep-dive questions
    for tech_key, tip in TECH_TIPS.items():
        if tech_key in q:
            return (
                f"{tip}\n\n*Your current GitHub languages:* {lang_str} · *Detected tech:* {tech_str}.",
                [
                    f"Suggest a project using {tech_key.title()}",
                    f"Interview questions about {tech_key.title()}",
                    "What should I learn this week?",
                ],
            )

    # 4. Profile / GitHub repos / summary requests
    if any(w in q for w in ["my profile", "my github", "my repo", "summary", "overview", "status", "how am i doing"]):
        return (
            f"### Your DevScope Profile Snapshot (`@{ctx.username}`)\n\n"
            f"- **Target Role:** {ctx.target_role}\n"
            f"- **GitHub Repos:** {ctx.github_repos} synced · Languages: {lang_str}\n"
            f"- **Detected Stack:** {tech_str}\n"
            f"- **Coding Platforms:** {ctx.problems_solved} solved problem(s)"
            + (f" · Peak rating **{ctx.highest_rating}**" if ctx.highest_rating else "")
            + "\n"
            f"- **Demonstrated Skills:** {demo_str}\n"
            f"- **Skill Gaps / Uncorroborated:** {gaps_str}\n"
            f"- **Saved Job Analyses:** {ctx.saved_jobs_count}",
            [
                "What are my weakest technical skills?",
                "Which projects should I build next?",
                "How can I improve my developer profile?",
            ],
        )

    # 5. Weak skills / gaps
    if any(w in q for w in ["weak", "gap", "missing", "lack"]):
        job_gap_str = ", ".join(ctx.top_missing_job_skills[:5])
        return (
            f"### Skill Gaps for {ctx.target_role}\n\n"
            f"- **Gap / uncorroborated skills:** {gaps_str}\n"
            f"- **Demonstrated with evidence:** {demo_str}\n"
            + (f"- **Missing from saved JDs:** {job_gap_str}\n" if job_gap_str else "")
            + "\nRemember: missing GitHub evidence does **not** automatically mean lack of skill. Confirm skills you already know in **Profile**, or ship a small project to verify them.",
            [
                "Which projects should I build next?",
                "What should I learn this week?",
                "Skills needed for Backend Developer",
            ],
        )

    # 6. Project ideas
    if "project" in q or "build" in q or "portfolio" in q:
        focus = ctx.skill_gaps[:3] or ["REST APIs", "Automated Testing", "Docker"]
        return (
            f"### Next High-Impact Projects for {ctx.target_role}\n\n"
            f"Combine **{', '.join(focus)}** into one cohesive, interview-ready build:\n\n"
            "1. **Architecture:** Clean layered service (Controller → Service → Repository) with validation & error handling.\n"
            "2. **Database:** Normalized schema with versioned migrations (Flyway / Alembic).\n"
            "3. **Quality:** Unit + API integration tests + `Dockerfile` / `docker-compose.yml`.\n"
            "4. **Polish:** Clear README with architecture diagram, screenshots, and key trade-offs.\n\n"
            f"Build on top of what you already show on GitHub ({lang_str}).",
            ["How do I write a great GitHub README?", "What should I learn this week?"],
        )

    # 7. DSA / Competitive Programming
    if any(w in q for w in ["dsa", "leetcode", "codeforces", "algorithm", "dp", "dynamic programming", "graph", "tree"]):
        if ctx.problems_solved == 0:
            return (
                "You currently have **0 synced coding platform problems**, so your DSA evidence simply reads as *not connected* — not low ability.\n\n"
                "Connect **Codeforces**, **LeetCode**, **HackerRank**, or **GeeksforGeeks** under **Coding Platforms** to pull real solved counts and topic breakdowns!",
                ["Create a 30-day DSA plan", "What skills do I need for a Software Engineer?"],
            )
        rating_note = f" and peak rating **{ctx.highest_rating}**" if ctx.highest_rating else ""
        return (
            f"You have **{ctx.problems_solved} solved problem(s)** tracked{rating_note}.\n\n"
            "To sharpen interview readiness:\n"
            "- Prioritize **patterns** over problem count (Sliding Window, Binary Search on Answer, Trees/Graphs, DP).\n"
            "- Aim for 3–5 timed Mediums per week and write short complexity notes after each solve.",
            ["How to improve Dynamic Programming?", "Prepare me for a product-company interview"],
        )

    # 8. This week / study plan
    if any(w in q for w in ["this week", "study plan", "schedule", "7-day", "today", "next step"]):
        focus = ctx.skill_gaps[:2] or ctx.top_missing_job_skills[:2] or ["SQL", "System Design"]
        return (
            f"### Focused 7-Day Study Plan ({ctx.target_role})\n\n"
            f"- **Days 1–2:** Fundamentals & real-world patterns for **{focus[0]}**.\n"
            f"- **Days 3–4:** Build a small working feature applying **{focus[0]}**"
            + (f" + **{focus[1]}**" if len(focus) > 1 else "")
            + " and push it to GitHub.\n"
            "- **Days 5–6:** Solve 6 targeted DSA/SQL problems (2 easy warm-ups, 3 medium, 1 stretch).\n"
            "- **Day 7:** Explain your project decisions aloud + update your **AI Roadmap**.",
            ["Suggest a project to build next", "Common backend interview questions"],
        )

    # 9. Interview prep
    if any(w in q for w in ["interview", "mock", "hr question", "behavioral"]):
        return (
            f"### Interview Prep Blueprint ({ctx.target_role})\n\n"
            "1. **Coding / Problem Solving:** Clarify constraints first, state brute force → optimal approach, analyze Big-O.\n"
            "2. **Core Stack & CS:** Databases/SQL indexing, API design, auth (JWT/OAuth2), concurrency, testing.\n"
            "3. **System Design:** Requirements → data model → API → bottlenecks → caching/queues trade-offs.\n"
            "4. **Project Deep Dive:** Use the **STAR** format for 2 flagship repos from your GitHub "
            f"({ctx.github_repos} synced).",
            ["Mock interview questions for me", "Skills needed for Data Analyst"],
        )

    # 10. Friendly open-ended fallback (concise, no config wall of text!)
    return (
        f"I'm focused on developer growth & career coaching right now, so I don't have a live open-web model attached for *\"{raw}\"* just yet — "
        "once a **Gemini**, **OpenAI**, or **Groq** key is added in `ai-service/.env`, I'll answer literally anything just like ChatGPT.\n\n"
        "In the meantime, I'm great at:\n"
        "- Role requirements (*\"Skills needed for Data Analyst\"*, *\"Java Developer\"*, *\"ML Engineer\"*)\n"
        "- Tech concepts (*\"Explain Docker / Spring Boot / SQL / Redis / AWS\"*)\n"
        "- Your live workspace (*\"Review my GitHub profile\"*, *\"Weak skills\"*, *\"7-day plan\"*)",
        [
            "Skills needed for Data Analyst",
            "Review my GitHub profile",
            "Explain Docker",
            "What should I learn this week?",
        ],
    )


async def generate_chat_reply(req: ChatRequest) -> ChatResponse:
    # 1. Try live LLM first if configured via env vars (Gemini / OpenAI / Groq / OpenRouter)
    if llm_client.is_live_configured:
        history_dicts = [{"role": t.role, "content": t.content} for t in req.history]
        live_reply = await llm_client.chat(
            system_prompt=_build_system_prompt(req),
            history=history_dicts,
            user_message=req.message,
        )
        if live_reply:
            return ChatResponse(
                reply=live_reply,
                provider_used=f"{llm_client.provider}:{llm_client.model or 'default'}",
                suggested_followups=[
                    "Go deeper on the most important point",
                    "Turn this into a 7-day action plan",
                    "How does this compare to my DevScope profile?",
                ],
            )

    # 2. Fall back cleanly to our upgraded smart local engine
    reply, followups = _smart_local_reply(req)
    return ChatResponse(
        reply=reply,
        provider_used="devscope-local-assistant",
        suggested_followups=followups,
    )
