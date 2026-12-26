from datetime import datetime, timezone
from typing import Any
from pydantic import BaseModel, Field


class HealthResponse(BaseModel):
    status: str = "UP"
    service: str
    version: str
    phase: str
    llm_provider: str
    llm_configured: bool
    timestamp: str = Field(default_factory=lambda: datetime.now(timezone.utc).isoformat())


class CapabilityStatus(BaseModel):
    module: str
    endpoint: str
    phase: str
    ready: bool
    notes: str


class ServiceStatusResponse(BaseModel):
    service: str
    llm_provider: str
    capabilities: list[CapabilityStatus]


class SkillAssessmentRequest(BaseModel):
    target_role: str = Field(..., min_length=2, max_length=80)
    self_reported_skills: list[str] = Field(default_factory=list)
    evidence_summary: dict[str, Any] = Field(default_factory=dict)


class PhasePlannedResponse(BaseModel):
    status: str = "PLANNED"
    phase: str
    module: str
    message: str
    llm_provider: str
    is_mock_data: bool = True
