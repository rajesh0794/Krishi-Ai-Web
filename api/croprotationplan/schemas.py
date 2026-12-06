"""Schemas for illustrative three-year rotation plans."""
from typing import List
from pydantic import BaseModel, Field


class RotationPlanRequest(BaseModel):
    previous_crop: str = Field(..., min_length=1, max_length=80)


class YearPlan(BaseModel):
    year: int
    crop: str


class RotationPlanResponse(BaseModel):
    previous_crop: str
    year_plans: List[YearPlan]
    method: str
    limitations: str
