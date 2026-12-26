from pydantic import BaseModel, Field


class ComparableProfile(BaseModel):
    label: str
    source: str  # DEVSCOPE | GITHUB_PUBLIC
    target_role: str | None = None
    repo_count: int = 0
    non_fork_repos: int = 0
    stars_total: int = 0
    forks_total: int = 0
    languages: list[str] = Field(default_factory=list)
    technologies: list[str] = Field(default_factory=list)
    strong_docs_count: int = 0
    coding_available: bool = False
    problems_solved: int = 0
    highest_rating: int | None = None
    role_readiness_score: float | None = None
    declared_skills_count: int = 0


class CompareRequest(BaseModel):
    current_user: ComparableProfile
    peer: ComparableProfile


class RadarDimension(BaseModel):
    dimension: str
    you: float
    peer: float


class CompareResponse(BaseModel):
    summary: str
    radar_dimensions: list[RadarDimension]
    your_strengths: list[str]
    peer_strengths: list[str]
    shared_languages: list[str]
    peer_unique_languages: list[str]
    your_unique_languages: list[str]
    shared_technologies: list[str]
    peer_unique_technologies: list[str]
    recommended_learning_areas: list[str]
    fairness_notes: list[str]
