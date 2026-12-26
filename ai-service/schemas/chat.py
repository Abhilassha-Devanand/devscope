from pydantic import BaseModel, Field


class ChatHistoryTurn(BaseModel):
    role: str  # user | assistant
    content: str


class DeveloperChatContext(BaseModel):
    username: str = "developer"
    target_role: str = "Software Engineer"
    github_repos: int = 0
    github_languages: list[str] = Field(default_factory=list)
    github_technologies: list[str] = Field(default_factory=list)
    problems_solved: int = 0
    highest_rating: int | None = None
    self_reported_skills: list[str] = Field(default_factory=list)
    skill_gaps: list[str] = Field(default_factory=list)
    demonstrated_skills: list[str] = Field(default_factory=list)
    saved_jobs_count: int = 0
    top_missing_job_skills: list[str] = Field(default_factory=list)


class ChatRequest(BaseModel):
    message: str = Field(..., min_length=2, max_length=2000)
    context: DeveloperChatContext = Field(default_factory=DeveloperChatContext)
    history: list[ChatHistoryTurn] = Field(default_factory=list)


class ChatResponse(BaseModel):
    reply: str
    provider_used: str
    suggested_followups: list[str]
