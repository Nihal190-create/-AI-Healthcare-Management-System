import logging

from fastapi import FastAPI

from app.config import get_api_key
from app.routes import health, screen

logging.basicConfig(level=logging.INFO)

app = FastAPI(
    title="Healthcare AI Screening Service",
    version="0.3.0",
    description=(
        "Standalone screening service. "
        "AI-based screening results are provided for decision support only "
        "and are not a definitive medical diagnosis. Final interpretation and "
        "clinical decisions must be made by a qualified medical professional."
    ),
)

app.include_router(health.router, tags=["health"])
app.include_router(screen.router, tags=["screening"])


@app.on_event("startup")
def _log_key_state():
    # Triggers the dev-fallback WARNING at boot so it is impossible to miss
    get_api_key()