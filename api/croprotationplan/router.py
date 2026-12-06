"""3-year crop rotation plan router."""
from fastapi import APIRouter, HTTPException
from croprotationplan.schemas import RotationPlanRequest, RotationPlanResponse
from croprotationplan.service import build_plan

router = APIRouter(prefix="/api/croprotationplan", tags=["Crop Rotation Plan"])


@router.post("/generate", response_model=RotationPlanResponse)
async def generate_plan(data: RotationPlanRequest):
    """Return an illustrative three-year rotation based on the previous crop."""
    try:
        result = build_plan(data.model_dump())
        return RotationPlanResponse(**result)
    except ValueError as e:
        raise HTTPException(status_code=422, detail=str(e)) from e
