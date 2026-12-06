"""Visual symptom observations without unvalidated severity estimates."""
from fastapi import HTTPException
from fastapi.concurrency import run_in_threadpool
from soil_vision.service import normalise_image, _complete
from services.openrouter_client import get_client


def _assess(image_bytes: bytes, disease: str | None, plant: str | None) -> dict:
    image = normalise_image(image_bytes)
    client = get_client()
    if not client:
        raise HTTPException(status_code=503, detail='Image analysis is not configured on the server.')
    prompt = (
        'Describe only visible symptoms on the plant in this image, such as spotting, discoloration or damaged areas. '
        'If no plant is visible or the image is unclear, say so. The supplied plant and disease names are unverified hints. '
        'Do not claim a diagnosis, assign a severity or risk level, estimate a percentage, prescribe pesticides or invent details. '
        'Suggest a clear close-up, inspection of other leaves and local plant health expertise when appropriate. '
        f'Plant hint: {plant or "none"}; possible disease hint: {disease or "none"}.'
    )
    result = _complete(client, [{'role': 'user', 'content': [
        {'type': 'text', 'text': prompt},
        {'type': 'image_url', 'image_url': {'url': f'data:image/jpeg;base64,{image}'}},
    ]}], 600)
    return {
        'severity': 'Unknown',
        'affected_area_percent': None,
        'risk_level': 'Unknown',
        'observation': result,
        'recommendation': 'Inspect more leaves and consult a local plant health expert for diagnosis and severity assessment.',
        'annotated_image_base64': None,
    }


async def assess_severity(image_bytes: bytes, disease: str | None = None, plant: str | None = None) -> dict:
    return await run_in_threadpool(_assess, image_bytes, disease, plant)
