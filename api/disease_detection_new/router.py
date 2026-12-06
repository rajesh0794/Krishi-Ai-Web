"""Disease detection router."""
from fastapi import APIRouter, HTTPException, UploadFile, File, Form
from disease_detection_new.schemas import DiseaseDetectionResponse
from disease_detection_new.service import detect_disease
from plant_identification.router import ALLOWED_TYPES, MAX_SIZE_MB
from plant_identification.service import VisionUnavailable

router = APIRouter(prefix="/api/disease-detection", tags=["Disease Detection"])


@router.post("", response_model=DiseaseDetectionResponse)
async def disease_detection(
    image: UploadFile = File(...),
    plant: str = Form(default='', max_length=100),
):
    """Detect disease from an uploaded plant image."""
    if image.content_type not in ALLOWED_TYPES:
        raise HTTPException(status_code=400, detail="Use a JPG, PNG, or WEBP image.")
    image_bytes = await image.read(MAX_SIZE_MB * 1024 * 1024 + 1)
    if not image_bytes or len(image_bytes) > MAX_SIZE_MB * 1024 * 1024:
        raise HTTPException(status_code=400, detail="Image must be non-empty and no larger than 10 MB.")
    try:
        result = await detect_disease(image_bytes, plant, image.filename or "image.jpg")
        return DiseaseDetectionResponse(**result)
    except VisionUnavailable as e:
        raise HTTPException(status_code=503, detail=str(e)) from e
    except Exception:
        raise HTTPException(status_code=503, detail="Image analysis is unavailable. Check the server's vision API configuration and try again.")
