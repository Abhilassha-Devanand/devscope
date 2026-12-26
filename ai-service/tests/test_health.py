from fastapi.testclient import TestClient
from main import app

client = TestClient(app)


def test_health_endpoint() -> None:
    resp = client.get("/health")
    assert resp.status_code == 200
    data = resp.json()
    assert data["status"] == "UP"
    assert data["service"] == "devscope-ai-service"
    assert "llm_provider" in data


def test_status_endpoint() -> None:
    resp = client.get("/api/v1/status")
    assert resp.status_code == 200
    data = resp.json()
    assert len(data["capabilities"]) == 4
    assert data["capabilities"][0]["ready"] is True


def test_skill_analysis_differentiates_evidence_statuses() -> None:
    resp = client.post(
        "/api/v1/skills/analyze",
        json={
            "target_role": "Java Developer",
            "catalog_skills": [
                {"skill_id": 1, "name": "Java", "slug": "java", "category": "PROGRAMMING_LANGUAGES"},
                {"skill_id": 2, "name": "Spring Boot", "slug": "spring-boot", "category": "BACKEND_DEVELOPMENT"},
                {"skill_id": 3, "name": "Docker", "slug": "docker", "category": "CLOUD_DEVOPS"},
                {"skill_id": 4, "name": "Dynamic Programming", "slug": "dynamic-programming", "category": "DSA"},
            ],
            "self_reported_skills": [
                {"skill_id": 3, "name": "Docker", "slug": "docker", "category": "CLOUD_DEVOPS", "proficiency_level": "INTERMEDIATE"}
            ],
            "github_repos": [
                {
                    "name": "order-service",
                    "primary_language": "Java",
                    "languages": ["Java"],
                    "frameworks": ["Spring Boot"],
                    "documentation_quality": "STRONG",
                    "has_pull_requests": True,
                }
            ],
            "coding_platforms": [
                {
                    "platform": "LEETCODE",
                    "total_solved": 120,
                    "topic_breakdown": {"Dynamic Programming": 25},
                    "data_availability": "LIVE_GRAPHQL",
                }
            ],
        },
    )
    assert resp.status_code == 200
    data = resp.json()
    by_slug = {a["slug"]: a for a in data["assessments"]}
    assert by_slug["java"]["evidence_status"] in {"DEMONSTRATED", "PARTIALLY_DEMONSTRATED"}
    assert by_slug["spring-boot"]["evidence_status"] in {"DEMONSTRATED", "PARTIALLY_DEMONSTRATED"}
    assert by_slug["docker"]["evidence_status"] == "SELF_REPORTED"
    assert by_slug["docker"]["estimated_score"] is None
    assert by_slug["dynamic-programming"]["evidence_status"] == "DEMONSTRATED"


def test_compare_developers_endpoint() -> None:
    resp = client.post(
        "/api/v1/compare",
        json={
            "current_user": {
                "label": "@me",
                "source": "DEVSCOPE",
                "repo_count": 5,
                "non_fork_repos": 4,
                "stars_total": 10,
                "languages": ["Java", "JavaScript"],
                "technologies": ["Spring Boot", "React"],
                "coding_available": True,
                "problems_solved": 120,
                "highest_rating": 1450,
            },
            "peer": {
                "label": "@peer",
                "source": "GITHUB_PUBLIC",
                "repo_count": 12,
                "non_fork_repos": 9,
                "stars_total": 40,
                "languages": ["Java", "Python", "Go"],
                "technologies": ["Docker", "FastAPI"],
                "coding_available": False,
            },
        },
    )
    assert resp.status_code == 200
    data = resp.json()
    assert len(data["radar_dimensions"]) == 6
    assert "Java" in data["shared_languages"]
    assert "Python" in data["peer_unique_languages"]


def test_job_analyze_and_prepare() -> None:
    jd = """
    Senior Java Backend Engineer
    Requirements:
    - 2+ years of experience with Java, Spring Boot, MySQL, REST API, and Docker.
    - Strong knowledge of Data Structures & Algorithms.
    Preferred Qualifications:
    - Experience with Kubernetes and Kafka is a plus.
    """
    resp = client.post(
        "/api/v1/jobs/analyze",
        json={
            "company_name": "Acme Corp",
            "raw_description": jd,
            "developer_evidence": {
                "github_languages": ["Java"],
                "github_technologies": ["Spring Boot", "MySQL"],
                "confirmed_skills": ["REST API"],
            },
        },
    )
    assert resp.status_code == 200
    data = resp.json()
    assert data["job_title"] == "Senior Java Backend Engineer"
    matched_names = {m["skill"] for m in data["matched_skills"]}
    partial_names = {m["skill"] for m in data["partially_matched_skills"]}
    missing_names = {m["skill"] for m in data["missing_skills"]}
    assert "Java" in matched_names
    assert "Spring Boot" in matched_names
    assert "REST API" in partial_names
    assert "Docker" in missing_names

    prep = client.post(
        "/api/v1/jobs/prepare",
        json={
            "job_title": data["job_title"],
            "missing_skills": list(missing_names),
            "partial_skills": list(partial_names),
            "matched_skills": list(matched_names),
        },
    )
    assert prep.status_code == 200
    assert len(prep.json()["weekly_schedule"]) == 3


def test_roadmap_and_chat_endpoints() -> None:
    rm = client.post(
        "/api/v1/roadmaps/generate",
        json={
            "goal_prompt": "Create a 30-day DSA improvement roadmap",
            "target_role": "Software Engineer",
            "duration_days": 28,
            "skill_gaps": ["Dynamic Programming", "Trees & Graphs"],
        },
    )
    assert rm.status_code == 200
    assert len(rm.json()["tasks"]) >= 12

    chat = client.post(
        "/api/v1/chat",
        json={
            "message": "What are my weakest technical skills?",
            "context": {
                "username": "tester",
                "target_role": "Backend Developer",
                "skill_gaps": ["Docker", "Kubernetes"],
            },
        },
    )
    assert chat.status_code == 200
    assert "Docker" in chat.json()["reply"]

    hi = client.post("/api/v1/chat", json={"message": "hi", "context": {"username": "abhi"}})
    da = client.post(
        "/api/v1/chat",
        json={"message": "skills needed for data analyst", "context": {"username": "abhi", "github_languages": ["Python", "SQL"]}},
    )
    assert hi.status_code == 200 and da.status_code == 200
    assert hi.json()["reply"] != da.json()["reply"]
    assert "Data Analyst" in da.json()["reply"]
    assert "SQL" in da.json()["reply"]
