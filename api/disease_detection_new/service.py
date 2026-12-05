"""Image-based disease assessment for flowers and vegetables."""
from plant_identification.service import identify_plant


async def detect_disease(image_bytes: bytes, plant: str, filename: str = "image.jpg") -> dict:
    assessment = await identify_plant(image_bytes, filename, plant_hint=plant)
    status = assessment.get("health_status")
    if status not in {"Healthy", "Diseased"}:
        status = "Unknown"
    disease = assessment.get("disease") if status == "Diseased" else None
    if status == "Diseased" and not disease:
        status = "Unknown"
    return {
        "plant": assessment.get("plant"),
        "disease": disease or ("No visible disease identified" if status == "Healthy" else "Unable to determine"),
        "status": status,
        "confidence": None,
        "description": assessment.get("symptoms") or "The image alone may not be enough for a definitive diagnosis.",
        "remedy": assessment.get("remedy") or "",
        "prevention": assessment.get("prevention") or "",
        "protection": assessment.get("protection") or "",
    }
