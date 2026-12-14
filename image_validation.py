import io
from typing import Tuple

from PIL import Image, UnidentifiedImageError

MAX_BYTES = 5 * 1024 * 1024  # 5 MB
ALLOWED_CONTENT_TYPES = {"image/jpeg", "image/png"}
ALLOWED_EXTENSIONS = {".jpg", ".jpeg", ".png"}


class ImageValidationError(Exception):
    """Raised when an uploaded image fails validation."""


def validate_and_open(
    filename: str,
    content_type: str,
    data: bytes,
) -> Tuple[Image.Image, str]:
    """
    Validate an uploaded image and return (PIL.Image, detected_format).

    Rules:
      - size <= MAX_BYTES
      - content_type in {image/jpeg, image/png}
      - filename ends with .jpg/.jpeg/.png
      - Pillow can actually open and decode the bytes (catches mislabeled files)

    Raises ImageValidationError with a safe, user-facing message on failure.
    """
    if not data:
        raise ImageValidationError("Uploaded file is empty.")

    if len(data) > MAX_BYTES:
        mb = MAX_BYTES // (1024 * 1024)
        raise ImageValidationError(f"Image exceeds maximum allowed size of {mb} MB.")

    if content_type not in ALLOWED_CONTENT_TYPES:
        raise ImageValidationError(
            "Unsupported content type. Allowed: image/jpeg, image/png."
        )

    lower = (filename or "").lower()
    if not any(lower.endswith(ext) for ext in ALLOWED_EXTENSIONS):
        raise ImageValidationError(
            "Unsupported file extension. Allowed: .jpg, .jpeg, .png."
        )

    # Real byte-level check: Pillow either decodes it or it does not.
    try:
        image = Image.open(io.BytesIO(data))
        image.load()  # force full decode, not just header parse
    except UnidentifiedImageError:
        raise ImageValidationError(
            "File could not be decoded as an image. It may be corrupted or not an image."
        )
    except Exception:
        raise ImageValidationError(
            "File could not be read as an image. Please upload a valid JPEG or PNG."
        )

    detected = (image.format or "").upper()
    if detected not in {"JPEG", "PNG"}:
        raise ImageValidationError(
            f"Detected image format {detected or 'UNKNOWN'} is not supported."
        )

    return image, detected.lower()