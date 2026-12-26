from pydantic import BaseModel, Field


class DevEvidenceSnapshot(BaseModel):
    github_languages: list[str] = Field(default_factory=list)
    github_technologies: list[str] = Field(default_factory=list)
    github_repo_names: list[str] = Field(default_factory=list)
    confirmed_skills: list[str] = Field(default_factory=list)
    coding_topics: dict[str, int] = Field(default_factory=dict)
    experience_years: float | None = None


class JobAnalyzeRequest(BaseModel):
    company_name: str | None = None
    job_title: str | None = None
    raw_description: str = Field(..., min_length=20)
    developer_evidence: DevEvidenceSnapshot = Field(default_factory=DevEvidenceSnapshot)


class SkillMatchEntry(BaseModel):
    skill: str
    category: str
    requirement_type: str  # REQUIRED | PREFERRED
    status: str            # MATCHED | PARTIAL | MISSING | INSUFFICIENT_EVIDENCE
    reason: str
    evidence_sources: list[str] = Field(default_factory=list)


class JobAnalyzeResponse(BaseModel):
    job_title: str
    required_languages: list[str]
    required_frameworks: list[str]
    required_skills: list[str]
    preferred_skills: list[str]
    tools_and_technologies: list[str]
    experience_requirements: str
    education_requirements: str
    responsibilities: list[str]
    important_keywords: list[str]
    match_percentage: float
    matched_skills: list[SkillMatchEntry]
    partially_matched_skills: list[SkillMatchEntry]
    missing_skills: list[SkillMatchEntry]
    insufficient_evidence_skills: list[SkillMatchEntry]
    experience_gaps: str
    ai_summary: str
    recommended_improvements: list[str]


class JobPrepareRequest(BaseModel):
    job_title: str
    company_name: str | None = None
    missing_skills: list[str] = Field(default_factory=list)
    partial_skills: list[str] = Field(default_factory=list)
    matched_skills: list[str] = Field(default_factory=list)


class WeekPlan(BaseModel):
    week: int
    focus: str
    tasks: list[str]


class JobPrepareResponse(BaseModel):
    priority_skills: list[str]
    learning_topics: list[str]
    coding_exercises: list[str]
    technical_interview_questions: list[str]
    project_recommendations: list[str]
    weekly_schedule: list[WeekPlan]
    mock_interview_questions: list[str]
