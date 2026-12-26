from fastapi import APIRouter
from schemas.common import CapabilityStatus, HealthResponse, ServiceStatusResponse
from services.llm_client import llm_client
from utils.config import settings

router = APIRouter(tags=["Health & Status"])


@router.get("/health", response_model=HealthResponse)
async def health_check() -> HealthResponse:
    return HealthResponse(
        status="UP",
        service=settings.service_name,
        version=settings.version,
        phase=settings.phase,
        llm_provider=settings.llm_provider,
        llm_configured=llm_client.is_live_configured,
    )


@router.get("/api/v1/status", response_model=ServiceStatusResponse)
async def service_status() -> ServiceStatusResponse:
    capabilities = [
        CapabilityStatus(
            module="Skill Gap Analyzer",
            endpoint="/api/v1/skills/analyze",
            phase="Phase 4",
            ready=True,
            notes="Evidence-based deterministic scoring active (differentiates DEMONSTRATED, PARTIALLY_DEMONSTRATED, SELF_REPORTED, INSUFFICIENT_EVIDENCE).",
        ),
        CapabilityStatus(
            module="Developer Comparison",
            endpoint="/api/v1/compare",
            phase="Phase 5",
            ready=True,
            notes="Balanced multi-dimension comparison active (GitHub public lookup & opted-in DevScope peers).",
        ),
        CapabilityStatus(
            module="Job Description Analyzer",
            endpoint="/api/v1/jobs/analyze",
            phase="Phase 6",
            ready=True,
            notes="JD extraction, evidence-based skill matching, and 'Prepare Me For This Job' plan active.",
        ),
        CapabilityStatus(
            module="Roadmap Generator & AI Chat",
            endpoint="/api/v1/roadmaps/generate",
            phase="Phase 7",
            ready=True,
            notes="Personalized learning roadmaps and profile-aware AI assistant active.",
        ),
    ]
    return ServiceStatusResponse(
        service=settings.service_name,
        llm_provider=settings.llm_provider,
        capabilities=capabilities,
    )
