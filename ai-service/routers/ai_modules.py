from fastapi import APIRouter, Depends
from schemas.chat import ChatRequest, ChatResponse
from schemas.compare import CompareRequest, CompareResponse
from schemas.jobs import JobAnalyzeRequest, JobAnalyzeResponse, JobPrepareRequest, JobPrepareResponse
from schemas.roadmaps import RoadmapGenerateRequest, RoadmapGenerateResponse
from schemas.skills import SkillAnalyzeRequest, SkillAnalyzeResponse
from services.chat_assistant import generate_chat_reply
from services.comparator import compare_profiles
from services.job_analyzer import analyze_job_description, generate_job_preparation
from services.roadmap_generator import generate_roadmap
from services.skill_analyzer import analyze_skills_deterministic
from utils.security import verify_internal_api_key

router = APIRouter(
    prefix="/api/v1",
    tags=["AI Modules"],
    dependencies=[Depends(verify_internal_api_key)],
)


@router.post("/skills/analyze", response_model=SkillAnalyzeResponse)
async def analyze_skills(payload: SkillAnalyzeRequest) -> SkillAnalyzeResponse:
    return analyze_skills_deterministic(payload)


@router.post("/jobs/analyze", response_model=JobAnalyzeResponse)
async def analyze_job(payload: JobAnalyzeRequest) -> JobAnalyzeResponse:
    return analyze_job_description(payload)


@router.post("/jobs/prepare", response_model=JobPrepareResponse)
async def prepare_job(payload: JobPrepareRequest) -> JobPrepareResponse:
    return generate_job_preparation(payload)


@router.post("/compare", response_model=CompareResponse)
async def compare_developers(payload: CompareRequest) -> CompareResponse:
    return compare_profiles(payload)


@router.post("/roadmaps/generate", response_model=RoadmapGenerateResponse)
async def roadmap_generate(payload: RoadmapGenerateRequest) -> RoadmapGenerateResponse:
    return generate_roadmap(payload)


@router.post("/chat", response_model=ChatResponse)
async def ai_chat(payload: ChatRequest) -> ChatResponse:
    return await generate_chat_reply(payload)
