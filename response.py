from typing import Literal, Optional

from pydantic import BaseModel, Field


ScreenStatus = Literal["SUCCESS", "FAILED", "UNSUPPORTED_FORMAT"]


class ScreenResponse(BaseModel):
    prediction: Optional[str] = Field(
        default=None,
        description="Predicted class label. Null if screening did not complete."
    )
    confidence: Optional[float] = Field(
        default=None,
        ge=0.0,
        le=1.0,
        description="Model confidence in [0, 1]. Null if screening did not complete."
    )
    status: ScreenStatus = Field(
        description="One of SUCCESS, FAILED, UNSUPPORTED_FORMAT."
    )
    modelVersion: str = Field(
        description="Version identifier of the screening logic."
    )
    screeningType: str = Field(
        description="Which screening task was performed (e.g. chest_xray_pneumonia)."
    )
    errorMessage: Optional[str] = Field(
        default=None,
        description="Human-readable reason when status is FAILED or UNSUPPORTED_FORMAT."
    )
    disclaimer: str = Field(
        default=(
            "AI-based screening results are provided for decision support only "
            "and are not a definitive medical diagnosis. Final interpretation "
            "and clinical decisions must be made by a qualified medical professional."
        ),
        description="Mandatory disclaimer; must be displayed with the result."
    )


class ErrorResponse(BaseModel):
    status: Literal["FAILED"] = "FAILED"
    errorMessage: str