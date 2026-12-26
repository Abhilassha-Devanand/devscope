from pydantic import BaseModel, Field


class RoadmapTaskOutput(BaseModel):
    week_number: int
    day_number: int | None = None
    title: str
    description: str
    task_type: str  # TOPIC | CODING | PROJECT | INTERVIEW | MILESTONE
    completion_criteria: str


class RoadmapGenerateRequest(BaseModel):
    goal_prompt: str = Field(..., min_length=5, max_length=1000)
    target_role: str = "Software Engineer"
    duration_days: int = Field(default=30, ge=7, le=120)
    skill_gaps: list[str] = Field(default_factory=list)
    strong_skills: list[str] = Field(default_factory=list)


class RoadmapGenerateResponse(BaseModel):
    title: str
    target_role: str
    duration_days: int
    tasks: list[RoadmapTaskOutput]
