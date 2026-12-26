from schemas.roadmaps import RoadmapGenerateRequest, RoadmapGenerateResponse, RoadmapTaskOutput


def generate_roadmap(req: RoadmapGenerateRequest) -> RoadmapGenerateResponse:
    prompt = req.goal_prompt.strip()
    lower = prompt.lower()
    weeks = max(2, min(8, round(req.duration_days / 7)))
    focus_gaps = req.skill_gaps[:5] if req.skill_gaps else []

    if "dynamic programming" in lower or " dp " in f" {lower} ":
        title = "Dynamic Programming Mastery Roadmap"
        core_topics = [
            "Recursion, Memoization & 1D DP State Transitions",
            "Knapsack Variants (0/1, Unbounded, Subset Sum)",
            "Grid, Path & String DP (LCS, Edit Distance)",
            "DP on Trees, Intervals & Bitmask Optimization",
        ]
    elif "dsa" in lower:
        title = f"{req.duration_days}-Day DSA Improvement Roadmap"
        core_topics = [
            "Arrays, Two Pointers, Sliding Window & Hashing",
            "Binary Search, Sorting & Linked Lists",
            "Trees, Graphs (BFS/DFS/Shortest Paths) & Heaps",
            "Dynamic Programming, Greedy & Mock Contests",
        ]
    elif "docker" in lower or "aws" in lower or "cloud" in lower:
        title = "Docker & Cloud (AWS) Hands-On Roadmap"
        core_topics = [
            "Dockerfiles, Multi-Stage Builds & Container Networking",
            "Docker Compose for Multi-Service Local Stacks",
            "AWS Core Services (IAM, EC2, S3, RDS, CloudWatch)",
            "CI/CD Deployment Pipelines, Secrets & Monitoring",
        ]
    elif "spring boot" in lower or "java backend" in lower:
        title = "Java & Spring Boot Backend Roadmap"
        core_topics = [
            "Java 21 Core, Collections, Concurrency & SOLID",
            "Spring Boot REST APIs, Validation & Exception Handling",
            "JPA/Hibernate, MySQL Schema Design & Flyway Migrations",
            "Spring Security (JWT/OAuth2), JUnit/Mockito & Docker",
        ]
    elif "product-based" in lower or "interview" in lower:
        title = f"{req.target_role} Interview Prep Roadmap"
        core_topics = [
            "Core Language & CS Fundamentals (OS, DBMS, Networks)",
            "Targeted DSA Patterns & Timed Coding Practice",
            "System Design (APIs, Caching, Queues, Scaling)",
            "Portfolio Walkthroughs & Behavioral Mock Interviews",
        ]
    else:
        title = f"Personalized {req.target_role} Growth Roadmap"
        if focus_gaps:
            core_topics = [f"Close Priority Gap: {g}" for g in focus_gaps[:4]]
        else:
            core_topics = [
                f"Core Foundations for {req.target_role}",
                "Applied Project Architecture & API Design",
                "Testing, Databases & Deployment Automation",
                "Interview Readiness & Code Reviews",
            ]

    while len(core_topics) < weeks:
        core_topics.append(f"Deepening Practice & Milestone Review (Week {len(core_topics) + 1})")

    tasks: list[RoadmapTaskOutput] = []
    day = 1
    for w in range(1, weeks + 1):
        topic = core_topics[w - 1]
        gap_note = f" (targeting your gap: {focus_gaps[w - 1]})" if w - 1 < len(focus_gaps) else ""

        tasks.append(
            RoadmapTaskOutput(
                week_number=w,
                day_number=day,
                title=f"Study: {topic}",
                description=f"Build crisp notes covering fundamentals, edge cases, and trade-offs for {topic}{gap_note}.",
                task_type="TOPIC",
                completion_criteria="Write a concise 1-page summary with 3 real-world trade-offs.",
            )
        )
        day += 2
        tasks.append(
            RoadmapTaskOutput(
                week_number=w,
                day_number=day,
                title=f"Practice: Hands-on exercises for Week {w}",
                description=f"Solve 5–8 targeted problems or lab tasks reinforcing {topic}.",
                task_type="CODING",
                completion_criteria="Complete exercises without hints and review time/space complexity.",
            )
        )
        day += 2
        tasks.append(
            RoadmapTaskOutput(
                week_number=w,
                day_number=day,
                title=f"Build: Mini-deliverable applying {topic[:45]}",
                description="Commit working code with automated tests and clear README notes to GitHub for verifiable evidence.",
                task_type="PROJECT",
                completion_criteria="Working repository feature pushed with at least 2 passing tests.",
            )
        )
        day += 2
        tasks.append(
            RoadmapTaskOutput(
                week_number=w,
                day_number=min(req.duration_days, day),
                title=f"Review: Week {w} interview questions & milestone",
                description=f"Answer 5 common interview questions on {topic} and verify your progress.",
                task_type="MILESTONE" if w == weeks else "INTERVIEW",
                completion_criteria="Articulate answers aloud in under 2 minutes each with concrete examples.",
            )
        )
        day += 1

    return RoadmapGenerateResponse(
        title=title,
        target_role=req.target_role,
        duration_days=req.duration_days,
        tasks=tasks,
    )
