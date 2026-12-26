from fastapi import FastAPI
from fastapi.middleware.cors import CORSMiddleware
from routers import ai_modules, health
from utils.config import settings

app = FastAPI(
    title="DevScope AI Service",
    description="Independent AI microservice powering skill analysis, job matching, roadmaps, and developer insights.",
    version=settings.version,
)

app.add_middleware(
    CORSMiddleware,
    allow_origins=list(settings.cors_allowed_origins),
    allow_credentials=True,
    allow_methods=["GET", "POST", "OPTIONS"],
    allow_headers=["Authorization", "Content-Type", "X-Internal-API-Key"],
)

app.include_router(health.router)
app.include_router(ai_modules.router)


@app.get("/")
async def root() -> dict[str, str]:
    return {
        "service": settings.service_name,
        "phase": settings.phase,
        "docs": "/docs",
        "health": "/health",
    }
