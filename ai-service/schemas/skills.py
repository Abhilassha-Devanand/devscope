from pydantic import BaseModel, Field


class GitHubRepoEvidence(BaseModel):
    name: str
    primary_language: str | None = None
    languages: list[str] = Field(default_factory=list)
    technologies: list[str] = Field(default_factory=list)
    frameworks: list[str] = Field(default_factory=list)
    databases: list[str] = Field(default_factory=list)
    testing: list[str] = Field(default_factory=list)
    deployment: list[str] = Field(default_factory=list)
    architecture_patterns: list[str] = Field(default_factory=list)
    documentation_quality: str = "MISSING"
    has_pull_requests: bool = False
    is_fork: bool = False


class CodingPlatformEvidence(BaseModel):
    platform: str
    total_solved: int = 0
    easy_solved: int | None = None
    medium_solved: int | None = None
    hard_solved: int | None = None
    current_rating: int | None = None
    contests_participated: int | None = None
    data_availability: str = "UNKNOWN"
    topic_breakdown: dict[str, int] = Field(default_factory=dict)


class SelfReportedSkillInput(BaseModel):
    skill_id: int
    name: str
    slug: str
    category: str
    proficiency_level: str = "INTERMEDIATE"
    years_used: float | None = None


class CatalogSkillInput(BaseModel):
    skill_id: int
    name: str
    slug: str
    category: str


class SkillAnalyzeRequest(BaseModel):
    target_role: str = Field(..., min_length=2, max_length=80)
    catalog_skills: list[CatalogSkillInput] = Field(default_factory=list)
    self_reported_skills: list[SelfReportedSkillInput] = Field(default_factory=list)
    github_repos: list[GitHubRepoEvidence] = Field(default_factory=list)
    coding_platforms: list[CodingPlatformEvidence] = Field(default_factory=list)


class EvidenceItemOutput(BaseModel):
    source_type: str
    source_reference: str
    summary: str
    weight: float = 1.0


class SkillAssessmentOutput(BaseModel):
    skill_id: int
    skill_name: str
    slug: str
    category: str
    is_role_core: bool
    estimated_score: float | None = None
    confidence_level: str  # HIGH | MEDIUM | LOW
    evidence_status: str   # DEMONSTRATED | PARTIALLY_DEMONSTRATED | INSUFFICIENT_EVIDENCE | SELF_REPORTED
    rationale: str
    missing_evidence: str
    recommendations: str
    evidence: list[EvidenceItemOutput] = Field(default_factory=list)


class SkillAnalyzeResponse(BaseModel):
    target_role: str
    overall_readiness_score: float
    provider_used: str
    is_llm_generated: bool
    summary: str
    assessments: list[SkillAssessmentOutput]
    methodology_notes: list[str]
