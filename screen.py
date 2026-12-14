from fastapi import APIRouter, Depends, File, Header, HTTPException, UploadFile, status
from fastapi.responses import JSONResponse

from app.config import get_api_key
from app.schemas.response import ScreenResponse
from app.services import inference
from app.utils.image_validation import ImageValidationError, validate_and_open

router = APIRouter()


def require_api_key(x_api_key: str | None = Header(default=None, alias="X-API-Key")):
    """
    FastAPI dependency: requires a matching X-API-Key header.
    Raises 401 with no body detail beyond 'Invalid API key' to avoid
    leaking whether the header was missing or wrong.
    """
    expected = get_api_key()
    if x_api_key is None or x_api_key != expected:
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail="Invalid API key",
        )


@router.post(
    "/api/ai/screen",
    response_model=ScreenResponse,
    responses={
        400: {"description": "Invalid or unsupported image"},
        401: {"description": "Missing or invalid X-API-Key"},
    },
    dependencies=[Depends(require_api_key)],
)
def screen_image(file: UploadFile = File(...)):
    try:
        image, _detected_format = validate_and_open(
            filename=file.filename or "",
            content_type=file.content_type or "",
            data=file.file.read(),
        )
    except ImageValidationError as e:
        return JSONResponse(
            status_code=status.HTTP_400_BAD_REQUEST,
            content=ScreenResponse(
                prediction=None,
                confidence=None,
                status="UNSUPPORTED_FORMAT",
                modelVersion=inference.MODEL_VERSION,
                screeningType=inference.SCREENING_TYPE,
                errorMessage=str(e),
            ).model_dump(),
        )

    try:
        result = inference.screen(image, filename=file.filename or "")
    except Exception:
        return JSONResponse(
            status_code=status.HTTP_500_INTERNAL_SERVER_ERROR,
            content=ScreenResponse(
                prediction=None,
                confidence=None,
                status="FAILED",
                modelVersion=inference.MODEL_VERSION,
                screeningType=inference.SCREENING_TYPE,
                errorMessage="Screening could not be completed.",
            ).model_dump(),
        )

    # Defensive: a real model must never ship SUCCESS with missing fields.
    if not result.get("prediction") or result.get("confidence") is None:
        return JSONResponse(
            status_code=status.HTTP_500_INTERNAL_SERVER_ERROR,
            content=ScreenResponse(
                prediction=None,
                confidence=None,
                status="FAILED",
                modelVersion=inference.MODEL_VERSION,
                screeningType=inference.SCREENING_TYPE,
                errorMessage="Screening returned an incomplete result.",
            ).model_dump(),
        )

    return ScreenResponse(
        prediction=result["prediction"],
        confidence=result["confidence"],
        status="SUCCESS",
        modelVersion=result["modelVersion"],
        screeningType=result["screeningType"],
    )