from collections import defaultdict
from schemas.skills import (
    EvidenceItemOutput,
    SkillAnalyzeRequest,
    SkillAnalyzeResponse,
    SkillAssessmentOutput,
)

# Role-core skill slugs per target developer role
ROLE_CORE_SKILLS: dict[str, set[str]] = {
    "java developer": {
        "java", "spring-boot", "spring-security", "jpa-hibernate", "mysql",
        "sql", "rest-api-design", "junit-mockito", "git", "oop-design-patterns",
        "arrays-strings", "trees-graphs", "docker",
    },
    "backend developer": {
        "java", "python", "nodejs", "spring-boot", "fastapi", "rest-api-design",
        "mysql", "postgresql", "redis", "docker", "git", "api-integration-testing",
        "microservices", "caching", "scalability", "arrays-strings", "trees-graphs",
    },
    "full-stack developer": {
        "javascript", "typescript", "react", "html-css", "tailwind-css",
        "rest-api-design", "nodejs", "spring-boot", "mysql", "mongodb", "git",
        "docker", "api-integration-testing", "state-management",
    },
    "frontend developer": {
        "javascript", "typescript", "react", "nextjs", "tailwind-css", "html-css",
        "state-management", "react-testing-library", "git", "rest-api-design",
    },
    "software engineer": {
        "java", "python", "javascript", "sql", "git", "oop-design-patterns",
        "clean-code", "rest-api-design", "arrays-strings", "trees-graphs",
        "dynamic-programming", "sorting-searching", "greedy-backtracking",
        "api-integration-testing", "docker", "scalability",
    },
    "data analyst": {
        "python", "sql", "mysql", "postgresql", "git", "clean-code",
    },
    "data scientist": {
        "python", "sql", "postgresql", "git", "docker", "clean-code",
        "arrays-strings", "dynamic-programming",
    },
    "machine learning engineer": {
        "python", "fastapi", "sql", "docker", "kubernetes", "aws", "git",
        "pytest", "cicd", "rest-api-design", "scalability",
    },
}

# Synonyms mapping skill slug -> search keywords in GitHub metadata / coding topic tags
SKILL_SYNONYMS: dict[str, list[str]] = {
    "java": ["java"],
    "python": ["python"],
    "javascript": ["javascript", "js"],
    "typescript": ["typescript", "ts"],
    "cpp": ["c++", "cpp"],
    "go": ["go", "golang"],
    "sql": ["sql", "mysql", "postgresql", "postgres", "sqlite"],
    "react": ["react"],
    "nextjs": ["next.js", "nextjs"],
    "tailwind-css": ["tailwind"],
    "html-css": ["html", "css"],
    "state-management": ["redux", "zustand", "context api", "state management"],
    "spring-boot": ["spring boot", "spring-boot"],
    "spring-security": ["spring security", "jwt", "oauth"],
    "nodejs": ["node.js", "nodejs"],
    "expressjs": ["express"],
    "fastapi": ["fastapi"],
    "rest-api-design": ["rest api", "restful", "openapi", "swagger"],
    "graphql": ["graphql"],
    "mysql": ["mysql"],
    "postgresql": ["postgresql", "postgres"],
    "mongodb": ["mongodb", "mongoose"],
    "redis": ["redis"],
    "jpa-hibernate": ["jpa", "hibernate"],
    "database-indexing": ["index", "query tuning", "flyway", "migration"],
    "arrays-strings": ["array", "string", "two pointers", "sliding window", "hashing"],
    "trees-graphs": ["tree", "graph", "bfs", "dfs", "shortest path", "dsu", "union find"],
    "dynamic-programming": ["dynamic programming", "dp"],
    "greedy-backtracking": ["greedy", "backtracking", "recursion"],
    "sorting-searching": ["sorting", "binary search", "search"],
    "git": ["git", "github"],
    "oop-design-patterns": ["oop", "mvc", "layered", "design pattern", "solid"],
    "clean-code": ["clean code", "refactor", "layered"],
    "cicd": ["github actions", "ci/cd", "pipeline", "jenkins"],
    "docker": ["docker"],
    "kubernetes": ["kubernetes", "k8s", "helm"],
    "aws": ["aws", "s3", "ec2", "lambda"],
    "linux": ["linux", "shell", "bash"],
    "junit-mockito": ["junit", "mockito"],
    "pytest": ["pytest"],
    "react-testing-library": ["react testing", "jest", "vitest", "cypress"],
    "api-integration-testing": ["test", "pytest", "junit", "jest", "vitest", "integration test"],
    "microservices": ["microservice"],
    "caching": ["redis", "cache", "caching"],
    "message-queues": ["kafka", "rabbitmq", "queue", "event"],
    "scalability": ["load balanc", "scalab", "rate limit", "kubernetes", "redis"],
}

LEVEL_BASELINE = {
    "BEGINNER": 32.0,
    "INTERMEDIATE": 52.0,
    "ADVANCED": 68.0,
    "EXPERT": 78.0,
}


def analyze_skills_deterministic(req: SkillAnalyzeRequest) -> SkillAnalyzeResponse:
    role_key = req.target_role.strip().lower()
    core_slugs = ROLE_CORE_SKILLS.get(role_key, ROLE_CORE_SKILLS["software engineer"])
    self_map = {s.slug: s for s in req.self_reported_skills}

    non_fork_repos = [r for r in req.github_repos if not r.is_fork]
    live_coding = [p for p in req.coding_platforms if p.data_availability != "SELF_REPORTED"]
    total_coding_solved = sum(p.total_solved for p in req.coding_platforms)
    max_rating = max((p.current_rating or 0 for p in live_coding), default=0)

    # Build normalized repo token pools once
    repo_tokens: list[tuple[str, str, bool, bool]] = []
    for r in non_fork_repos:
        joined = " ".join(
            [
                r.name or "",
                r.primary_language or "",
                " ".join(r.languages),
                " ".join(r.technologies),
                " ".join(r.frameworks),
                " ".join(r.databases),
                " ".join(r.testing),
                " ".join(r.deployment),
                " ".join(r.architecture_patterns),
            ]
        ).lower()
        repo_tokens.append((r.name, joined, r.documentation_quality == "STRONG", r.has_pull_requests))

    # Build merged coding topic map
    topic_totals: dict[str, int] = defaultdict(int)
    for p in live_coding:
        for topic, cnt in p.topic_breakdown.items():
            topic_totals[topic.lower()] += cnt

    assessments: list[SkillAssessmentOutput] = []
    core_scores: list[float] = []

    # Assess all catalog skills that are role-core OR self-reported OR have evidence
    for skill in req.catalog_skills:
        slug = skill.slug
        is_core = slug in core_slugs
        keywords = SKILL_SYNONYMS.get(slug, [skill.name.lower()])
        evidence: list[EvidenceItemOutput] = []
        score = 0.0
        has_external = False

        # 1. GitHub repository evidence (never uses raw commit count!)
        matched_repos: list[str] = []
        strong_doc_bonus = False
        pr_bonus = False
        for repo_name, blob, strong_doc, has_pr in repo_tokens:
            if any(kw in blob for kw in keywords):
                matched_repos.append(repo_name)
                if strong_doc:
                    strong_doc_bonus = True
                if has_pr:
                    pr_bonus = True

        if matched_repos:
            has_external = True
            sample = ", ".join(matched_repos[:3])
            suffix = f" (+{len(matched_repos) - 3} more)" if len(matched_repos) > 3 else ""
            evidence.append(
                EvidenceItemOutput(
                    source_type="GITHUB_REPO",
                    source_reference=sample + suffix,
                    summary=f"Detected in {len(matched_repos)} non-fork repository/repositories: {sample}{suffix}.",
                    weight=min(1.0, 0.5 + 0.15 * len(matched_repos)),
                )
            )
            score += min(68.0, 38.0 + 12.0 * len(matched_repos))
            if strong_doc_bonus:
                score += 6.0
            if pr_bonus and slug == "git":
                score += 10.0

        # Git collaboration evidence from PRs
        if slug == "git" and any(r.has_pull_requests for r in non_fork_repos):
            has_external = True
            pr_repos = [r.name for r in non_fork_repos if r.has_pull_requests]
            evidence.append(
                EvidenceItemOutput(
                    source_type="GITHUB_PR",
                    source_reference=", ".join(pr_repos[:3]),
                    summary=f"Pull request workflow observed in {len(pr_repos)} repository/repositories.",
                    weight=0.9,
                )
            )
            score = max(score, 62.0)

        # 2. Coding platform topic evidence for DSA skills
        if skill.category == "DSA":
            matched_topics = [
                (t, c) for t, c in topic_totals.items() if any(kw in t for kw in keywords)
            ]
            topic_solved = sum(c for _, c in matched_topics)
            if topic_solved > 0:
                has_external = True
                topic_names = ", ".join(f"{t} ({c})" for t, c in sorted(matched_topics, key=lambda x: -x[1])[:3])
                evidence.append(
                    EvidenceItemOutput(
                        source_type="CODING_PLATFORM",
                        source_reference=topic_names,
                        summary=f"Solved {topic_solved} verified problem(s) tagged under {topic_names}.",
                        weight=min(1.0, 0.4 + topic_solved / 50.0),
                    )
                )
                score += min(78.0, 28.0 + topic_solved * 1.4)
                if max_rating >= 1800:
                    score += 8.0
                elif max_rating >= 1400:
                    score += 4.0

        # 3. User self-reported skill confirmation
        self_entry = self_map.get(slug)
        if self_entry:
            evidence.append(
                EvidenceItemOutput(
                    source_type="USER_PROFILE",
                    source_reference=f"Self-reported ({self_entry.proficiency_level})",
                    summary=f"Declared as {self_entry.proficiency_level}"
                    + (f" ({self_entry.years_used} yrs)" if self_entry.years_used else ""),
                    weight=0.5,
                )
            )

        # Decide final epistemic status & score honestly
        if has_external:
            final_score = round(min(94.0, score), 1)
            if self_entry:
                final_score = round(min(96.0, final_score + (6.0 if self_entry.proficiency_level in {"ADVANCED", "EXPERT"} else 2.0)), 1)
            if final_score >= 60.0:
                status = "DEMONSTRATED"
                confidence = "HIGH" if len(evidence) >= 2 or final_score >= 72.0 else "MEDIUM"
                rationale = f"Supported by direct evidence from {', '.join(sorted({e.source_type for e in evidence}))}."
                missing = "Add production metrics, benchmarks, or test coverage details to raise confidence further."
                recs = f"Deepen {skill.name} with system-level trade-offs and interview walkthroughs of your existing projects."
            else:
                status = "PARTIALLY_DEMONSTRATED"
                confidence = "MEDIUM"
                rationale = f"Initial evidence found ({len(evidence)} source(s)), but depth across multiple projects or harder problems is still limited."
                missing = f"More multi-file usage, tests, or harder problem sets demonstrating {skill.name}."
                recs = f"Ship one focused project or solve 15–20 targeted problems highlighting {skill.name}."
        elif self_entry:
            final_score = None  # Never inflate self-report into a fake verified score
            status = "SELF_REPORTED"
            confidence = "LOW"
            rationale = f"Declared in your DevScope profile as {self_entry.proficiency_level}, with no connected repository or coding-platform evidence yet."
            missing = f"No public GitHub or coding platform artifact currently confirms {skill.name}. Missing evidence does NOT mean lack of knowledge."
            recs = f"Link a repository or coding account demonstrating {skill.name}, or attach a small portfolio sample."
        else:
            if not is_core:
                continue  # Keep report focused on role-relevant, declared, or evidenced skills
            final_score = None
            status = "INSUFFICIENT_EVIDENCE"
            confidence = "LOW"
            rationale = f"Core skill for {req.target_role}, but no evidence was found in connected repositories, coding platforms, or your declared profile."
            missing = f"No synced evidence yet for {skill.name}. Missing evidence must not be interpreted as lack of skill."
            recs = f"Confirm {skill.name} in your Profile if you already know it, or build a targeted project to demonstrate it."

        if is_core:
            core_scores.append(final_score if final_score is not None else (LEVEL_BASELINE.get(self_entry.proficiency_level, 35.0) * 0.55 if self_entry else 0.0))

        assessments.append(
            SkillAssessmentOutput(
                skill_id=skill.skill_id,
                skill_name=skill.name,
                slug=slug,
                category=skill.category,
                is_role_core=is_core,
                estimated_score=final_score,
                confidence_level=confidence,
                evidence_status=status,
                rationale=rationale,
                missing_evidence=missing,
                recommendations=recs,
                evidence=evidence,
            )
        )

    readiness = round(sum(core_scores) / len(core_scores), 1) if core_scores else 0.0
    demo_count = sum(1 for a in assessments if a.evidence_status == "DEMONSTRATED")
    partial_count = sum(1 for a in assessments if a.evidence_status == "PARTIALLY_DEMONSTRATED")
    insuff_count = sum(1 for a in assessments if a.evidence_status == "INSUFFICIENT_EVIDENCE")
    self_count = sum(1 for a in assessments if a.evidence_status == "SELF_REPORTED")

    summary = (
        f"For {req.target_role}, DevScope found {demo_count} demonstrated, "
        f"{partial_count} partially demonstrated, {self_count} self-reported, and "
        f"{insuff_count} insufficient-evidence skills using {len(non_fork_repos)} non-fork GitHub repos "
        f"and {total_coding_solved} tracked coding problems."
    )

    notes = [
        "Missing repository evidence is never treated as lack of knowledge — add self-reported skills in Profile or connect OAuth/coding handles.",
        "Raw commit counts are intentionally excluded from proficiency scoring.",
        "Self-reported skills remain unscored until corroborated by external project or platform evidence.",
    ]

    return SkillAnalyzeResponse(
        target_role=req.target_role,
        overall_readiness_score=readiness,
        provider_used="deterministic-evidence-engine",
        is_llm_generated=False,
        summary=summary,
        assessments=assessments,
        methodology_notes=notes,
    )
