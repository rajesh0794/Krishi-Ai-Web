"""Disease severity router."""
from fastapi import APIRouter, HTTPException, UploadFile, File, Form
from typing import Optional
from disease_severity.schemas import DiseaseSeverityResponse
from disease_severity.service import assess_severity
from soil_vision.service import MAX_IMAGE_BYTES

router = APIRouter(prefix="/api/disease-severity", tags=["Disease Severity"])


@router.post("", response_model=DiseaseSeverityResponse)
async def severity_assess(
    image: UploadFile = File(...),
    disease: Optional[str] = Form(None, max_length=100),
    plant: Optional[str] = Form(None, max_length=100),
):
    """Assess disease severity from an uploaded plant image."""
    if image.content_type not in {'image/jpeg', 'image/png', 'image/webp'}:
        raise HTTPException(status_code=400, detail='Use a JPG, PNG or WEBP image.')
    try:
        image_bytes = await image.read(MAX_IMAGE_BYTES + 1)
        result = await assess_severity(image_bytes, disease, plant)
        return DiseaseSeverityResponse(**result)
    except HTTPException:
        raise
    except Exception as e:
        raise HTTPException(status_code=503, detail='Image analysis is temporarily unavailable. Please try again.') from e

