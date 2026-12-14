"""
Runtime configuration, driven by environment variables.

Dev fallback: if AI_API_KEY is not set, a fixed dev-only key is used and a
WARNING is logged. In production, always set AI_API_KEY to a strong random
value (e.g. `python -c "import secrets; print(secrets.token_hex(32))"`).
"""
import logging
import os

logger = logging.getLogger("ai_screening.config")

_DEV_FALLBACK_KEY = "dev-only-key-change-me"


def get_api_key() -> str:
    key = os.getenv("AI_API_KEY")
    if key:
        return key
    logger.warning(
        "AI_API_KEY is not set. Using development fallback key. "
        "Set AI_API_KEY before any non-dev use."
    )
    return _DEV_FALLBACK_KEY