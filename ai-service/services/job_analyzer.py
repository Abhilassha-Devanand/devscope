import re
from schemas.jobs import (
    JobAnalyzeRequest,
    JobAnalyzeResponse,
    JobPrepareRequest,
    JobPrepareResponse,
    SkillMatchEntry,
    WeekPlan,
)

# Dictionary of canonical technical terms -> (display_name, category, aliases)
TECH_DICTIONARY: list[tuple[str, str, list[str]]] = [
    ("Java", "LANGUAGE", ["java"]),
    ("Python", "LANGUAGE", ["python"]),
    ("JavaScript", "LANGUAGE", ["javascript", "ecmascript"]),
    ("TypeScript", "LANGUAGE", ["typescript"]),
    ("C++", "LANGUAGE", ["c++", "cpp"]),
    ("Go", "LANGUAGE", ["golang"]),
    ("SQL", "LANGUAGE", ["sql"]),
    ("Kotlin", "LANGUAGE", ["kotlin"]),
    ("C#", "LANGUAGE", ["c#", ".net"]),
    ("Spring Boot", "FRAMEWORK", ["spring boot", "springboot", "spring-boot"]),
    ("Spring Security", "FRAMEWORK", ["spring security"]),
    ("React", "FRAMEWORK", ["react", "reactjs", "react.js"]),
    ("Next.js", "FRAMEWORK", ["next.js", "nextjs"]),
    ("Angular", "FRAMEWORK", ["angular"]),
    ("Vue.js", "FRAMEWORK", ["vue.js", "vuejs"]),
    ("Node.js", "FRAMEWORK", ["node.js", "nodejs"]),
    ("Express.js", "FRAMEWORK", ["express.js", "expressjs"]),
    ("FastAPI", "FRAMEWORK", ["fastapi"]),
    ("Django", "FRAMEWORK", ["django"]),
    ("Flask", "FRAMEWORK", ["flask"]),
    ("Tailwind CSS", "FRAMEWORK", ["tailwind", "tailwindcss"]),
    ("Hibernate / JPA", "TOOL", ["hibernate", "jpa"]),
    ("MySQL", "DATABASE", ["mysql"]),
    ("PostgreSQL", "DATABASE", ["postgresql", "postgres"]),
    ("MongoDB", "DATABASE", ["mongodb", "mongo"]),
    ("Redis", "DATABASE", ["redis"]),
    ("Kafka", "TOOL", ["kafka"]),
    ("RabbitMQ", "TOOL", ["rabbitmq"]),
    ("Docker", "DEVOPS", ["docker", "containerization"]),
    ("Kubernetes", "DEVOPS", ["kubernetes", "k8s"]),
    ("AWS", "DEVOPS", ["aws", "amazon web services", "ec2", "s3", "lambda"]),
    ("Azure", "DEVOPS", ["azure"]),
    ("GCP", "DEVOPS", ["gcp", "google cloud"]),
    ("CI/CD", "DEVOPS", ["ci/cd", "cicd", "github actions", "jenkins"]),
    ("Git", "TOOL", ["git", "github", "gitlab"]),
    ("REST API", "SKILL", ["rest api", "restful", "rest apis"]),
    ("GraphQL", "TOOL", ["graphql"]),
    ("Microservices", "SKILL", ["microservices", "microservice"]),
    ("System Design", "SKILL", ["system design", "scalability", "distributed systems"]),
    ("Data Structures & Algorithms", "SKILL", ["data structures", "algorithms", "dsa", "problem solving"]),
    ("JUnit", "TESTING", ["junit", "mockito"]),
    ("Pytest", "TESTING", ["pytest"]),
    ("Jest", "TESTING", ["jest", "vitest", "cypress"]),
    ("JWT / OAuth2", "SKILL", ["jwt", "oauth", "oauth2", "authentication"]),
    ("Linux", "DEVOPS", ["linux", "unix", "bash"]),
    ("Agile / Scrum", "SKILL", ["agile", "scrum"]),
]


def _word_match(text: str, alias: str) -> bool:
    escaped = re.escape(alias)
    pattern = rf"(?<![a-z0-9]){escaped}(?![a-z0-9])"
    return re.search(pattern, text) is not None


def _extract_title(req: JobAnalyzeRequest) -> str:
    if req.job_title and req.job_title.strip():
        return req.job_title.strip()
    lines = [ln.strip() for ln in req.raw_description.splitlines() if ln.strip()]
    for ln in lines[:5]:
        if 4 <= len(ln) <= 80 and not ln.lower().startswith(("about ", "we are ", "location:", "company:")):
            return ln
    return "Software Engineering Role"


def _extract_experience(text: str) -> tuple[str, float | None]:
    m = re.search(r"(\d+)\s*(?:\+|\-|to\s*\d+)?\s*(?:years?|yrs?)\s+(?:of\s+)?experience", text, re.I)
    if m:
        return m.group(0).strip(), float(m.group(1))
    m2 = re.search(r"experience[:\s]+(\d+)\+?\s*(?:years?|yrs?)", text, re.I)
    if m2:
        return f"{m2.group(1)}+ years experience", float(m2.group(1))
    if re.search(r"\b(fresher|entry[- ]level|new grad|intern)\b", text, re.I):
        return "Entry-level / Fresher (0–1 years)", 0.0
    return "Not explicitly specified", None


def _extract_education(text: str) -> str:
    matches = re.findall(r"(b\.?\s*tech|b\.?\s*e\.?|bachelor'?s?|master'?s?|m\.?\s*tech|computer science|bs/ms|b\.sc|m\.sc)", text, re.I)
    if matches:
        unique = list(dict.fromkeys(m.strip() for m in matches[:3]))
        return ", ".join(unique) + " (or equivalent experience)"
    return "Not explicitly specified"


def _extract_responsibilities(raw: str) -> list[str]:
    bullets = []
    for ln in raw.splitlines():
        s = ln.strip()
        if re.match(r"^[-•*]\s+.{15,}", s):
            cleaned = re.sub(r"^[-•*]\s+", "", s)
            bullets.append(cleaned[:180])
    if bullets:
        return bullets[:6]
    sentences = [s.strip() for s in re.split(r"[.!?]", raw) if len(s.strip()) > 35]
    return sentences[:4]


def analyze_job_description(req: JobAnalyzeRequest) -> JobAnalyzeResponse:
    raw = req.raw_description
    lower = raw.lower()
    title = _extract_title(req)

    # Split preferred / nice-to-have section if present
    pref_idx = -1
    for marker in ["preferred qualifications", "nice to have", "good to have", "bonus skills", "preferred skills", "plus:"]:
        idx = lower.find(marker)
        if idx != -1 and (pref_idx == -1 or idx < pref_idx):
            pref_idx = idx
    required_section = lower[:pref_idx] if pref_idx != -1 else lower
    preferred_section = lower[pref_idx:] if pref_idx != -1 else ""

    req_langs: list[str] = []
    req_frameworks: list[str] = []
    req_skills: list[str] = []
    pref_skills: list[str] = []
    tools: list[str] = []
    all_extracted: list[tuple[str, str, str]] = []  # (name, category, REQUIRED|PREFERRED)

    for name, cat, aliases in TECH_DICTIONARY:
        in_req = any(_word_match(required_section, a) for a in aliases)
        in_pref = bool(preferred_section) and any(_word_match(preferred_section, a) for a in aliases)
        if not in_req and not in_pref:
            continue

        req_type = "REQUIRED" if in_req else "PREFERRED"
        all_extracted.append((name, cat, req_type))

        if req_type == "PREFERRED":
            pref_skills.append(name)
        elif cat == "LANGUAGE":
            req_langs.append(name)
        elif cat == "FRAMEWORK":
            req_frameworks.append(name)
        elif cat in {"DATABASE", "DEVOPS", "TOOL", "TESTING"}:
            tools.append(name)
        else:
            req_skills.append(name)

    exp_text, exp_years_needed = _extract_experience(raw)
    edu_text = _extract_education(raw)
    responsibilities = _extract_responsibilities(raw)

    # Developer evidence pools
    ev = req.developer_evidence
    gh_pool = " ".join(ev.github_languages + ev.github_technologies).lower()
    confirmed_pool = {s.lower() for s in ev.confirmed_skills}
    coding_topic_keys = " ".join(ev.coding_topics.keys()).lower()
    total_topic_solved = sum(ev.coding_topics.values())

    matched: list[SkillMatchEntry] = []
    partial: list[SkillMatchEntry] = []
    missing: list[SkillMatchEntry] = []
    insufficient: list[SkillMatchEntry] = []

    weighted_score = 0.0
    total_weight = 0.0

    for name, cat, req_type in all_extracted:
        weight = 1.0 if req_type == "REQUIRED" else 0.5
        total_weight += weight

        aliases = next((a for n, _, a in TECH_DICTIONARY if n == name), [name.lower()])
        in_github = any(a in gh_pool for a in aliases)
        in_confirmed = any(a in c or c in name.lower() for c in confirmed_pool for a in aliases) or name.lower() in confirmed_pool
        in_coding = (name == "Data Structures & Algorithms" and total_topic_solved >= 20) or (
            any(a in coding_topic_keys for a in aliases)
        )

        sources: list[str] = []
        if in_github:
            sources.append("GitHub Repositories")
        if in_coding:
            sources.append("Coding Platforms")
        if in_confirmed:
            sources.append("Confirmed Profile Skill")

        if in_github or in_coding:
            weighted_score += weight * 1.0
            matched.append(
                SkillMatchEntry(
                    skill=name,
                    category=cat,
                    requirement_type=req_type,
                    status="MATCHED",
                    reason=f"Verified evidence found in {', '.join(sources)}.",
                    evidence_sources=sources,
                )
            )
        elif in_confirmed:
            weighted_score += weight * 0.65
            partial.append(
                SkillMatchEntry(
                    skill=name,
                    category=cat,
                    requirement_type=req_type,
                    status="PARTIAL",
                    reason="Confirmed in your DevScope profile, but no synced repository or coding-platform artifact corroborates it yet.",
                    evidence_sources=sources,
                )
            )
        elif req_type == "PREFERRED":
            insufficient.append(
                SkillMatchEntry(
                    skill=name,
                    category=cat,
                    requirement_type=req_type,
                    status="INSUFFICIENT_EVIDENCE",
                    reason=f"Preferred/nice-to-have skill with no synced evidence yet. Missing evidence does not imply lack of knowledge.",
                    evidence_sources=[],
                )
            )
        else:
            missing.append(
                SkillMatchEntry(
                    skill=name,
                    category=cat,
                    requirement_type=req_type,
                    status="MISSING",
                    reason="Required in the job description, with no matching repository evidence or profile confirmation found yet.",
                    evidence_sources=[],
                )
            )

    match_pct = round((weighted_score / total_weight) * 100.0, 1) if total_weight > 0 else 0.0

    # Experience gap assessment
    if exp_years_needed is None:
        exp_gap = "Job description does not state a strict years-of-experience requirement."
    elif ev.experience_years is None:
        exp_gap = f"Role requests {exp_text}. Add your years of experience in Profile for an accurate check."
    elif ev.experience_years >= exp_years_needed:
        exp_gap = f"Your experience ({ev.experience_years} yrs) meets or exceeds the listed requirement ({exp_text})."
    else:
        diff = round(exp_years_needed - ev.experience_years, 1)
        exp_gap = f"Listed experience exceeds yours by ~{diff} year(s) ({ev.experience_years} yrs vs {exp_text}). Strong project proof helps bridge this."

    recs: list[str] = []
    if missing:
        recs.append(f"Prioritize building or confirming evidence for: {', '.join(m.skill for m in missing[:4])}.")
    if partial:
        recs.append(f"Strengthen credibility for self-reported skills ({', '.join(p.skill for p in partial[:3])}) by linking a repository using them.")
    if not ev.github_repo_names:
        recs.append("Connect your GitHub account so repository tech stacks can automatically verify matches.")
    if not recs:
        recs.append("Strong baseline match! Focus on system design depth, behavioral stories, and role-specific mock interviews.")

    summary = (
        f"Analyzed '{title}'"
        + (f" at {req.company_name}" if req.company_name else "")
        + f". Extracted {len(all_extracted)} technical requirement(s): "
        f"{len(matched)} matched with evidence, {len(partial)} partially matched (self-reported), "
        f"{len(missing)} missing, and {len(insufficient)} preferred/insufficient-evidence."
    )

    keywords = [name for name, _, _ in all_extracted][:15]

    return JobAnalyzeResponse(
        job_title=title,
        required_languages=req_langs,
        required_frameworks=req_frameworks,
        required_skills=req_skills,
        preferred_skills=pref_skills,
        tools_and_technologies=tools,
        experience_requirements=exp_text,
        education_requirements=edu_text,
        responsibilities=responsibilities,
        important_keywords=keywords,
        match_percentage=match_pct,
        matched_skills=matched,
        partially_matched_skills=partial,
        missing_skills=missing,
        insufficient_evidence_skills=insufficient,
        experience_gaps=exp_gap,
        ai_summary=summary,
        recommended_improvements=recs,
    )


def generate_job_preparation(req: JobPrepareRequest) -> JobPrepareResponse:
    priorities = list(dict.fromkeys(req.missing_skills + req.partial_skills))[:6]
    if not priorities:
        priorities = req.matched_skills[:4] or ["System Design", "Data Structures & Algorithms", "REST API Design"]

    learning_topics = [f"Core architecture, best practices, and production pitfalls in {skill}" for skill in priorities]
    exercises = [
        f"Solve 5 targeted coding or implementation exercises applying {skill}" for skill in priorities[:4]
    ] + ["Complete 2 timed medium DSA problems focusing on clean code and edge-case analysis."]

    tech_questions = [
        f"Explain a real scenario where you used (or would choose) {skill} over alternatives, including trade-offs."
        for skill in priorities[:4]
    ] + [
        f"How would you design, test, and monitor a service for the '{req.job_title}' role?"
    ]

    projects = [
        f"Build a focused mini-service integrating {', '.join(priorities[:3])} with unit tests, Docker setup, and a clear README."
    ]
    if req.matched_skills:
        projects.append(
            f"Extend one of your existing {req.matched_skills[0]} projects by adding {priorities[0]} and documenting the migration."
        )

    weekly = [
        WeekPlan(
            week=1,
            focus=f"Close highest-priority gaps ({', '.join(priorities[:2])})",
            tasks=[
                f"Review fundamentals and official docs for {priorities[0]}",
                f"Implement a small working prototype using {priorities[0]}" + (f" and {priorities[1]}" if len(priorities) > 1 else ""),
                "Practice 5 core DSA patterns (arrays, hashing, trees, graphs, DP)",
            ],
        ),
        WeekPlan(
            week=2,
            focus="Build demonstrable portfolio evidence",
            tasks=[
                "Build or upgrade a repository showcasing the target stack",
                "Add unit/integration tests and containerize with Dockerfile",
                "Write a strong architecture README explaining key trade-offs",
            ],
        ),
        WeekPlan(
            week=3,
            focus=f"Interview readiness for {req.job_title}",
            tasks=[
                "Run 3 timed mock coding & system design sessions",
                "Prepare STAR-format stories for your flagship projects",
                "Review company-specific domain patterns and role responsibilities",
            ],
        ),
    ]

    mock_questions = [
        f"Walk me through the hardest technical bug you solved relevant to {req.job_title}.",
        f"Design a scalable backend API supporting high read/write traffic using {priorities[0]}.",
        "How do you ensure security, input validation, and graceful failure in production APIs?",
        "Tell me about a time you balanced delivery speed against code quality or testing.",
    ]

    return JobPrepareResponse(
        priority_skills=priorities,
        learning_topics=learning_topics,
        coding_exercises=exercises,
        technical_interview_questions=tech_questions,
        project_recommendations=projects,
        weekly_schedule=weekly,
        mock_interview_questions=mock_questions,
    )
