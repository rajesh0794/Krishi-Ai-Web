"""Conservative visual observations for the soil quality page."""
import logging
from fastapi import APIRouter, File, HTTPException, UploadFile
from fastapi.concurrency import run_in_threadpool
from config import get_env_var
from services.openrouter_client import get_client
from soil_vision.service import MAX_IMAGE_BYTES, normalise_image

logger = logging.getLogger(__name__)
router = APIRouter(prefix='/api/soil-quality', tags=['Soil Quality'])


def observe_image(image_bytes: bytes) -> dict:
    image = normalise_image(image_bytes)
    client = get_client()
    if not client:
        raise HTTPException(status_code=503, detail='Soil image analysis is not configured on the server.')
    prompt = (
        'Examine this photo for visible soil. Describe visible color, surface and any obvious features, '
        'then cautiously list possible soil categories only if there is evidence, with uncertainty. '
        'If it is not soil or is unclear, say so. Do not infer nutrient levels, pH, salinity, organic carbon, '
        'moisture, fertility score, contaminants, crop suitability, fertilizer doses or a definitive soil type '
        'from the photo. Suggest a soil laboratory test and a local agricultural expert for classification '
        'and land suitability. Clearly distinguish observation from speculation.'
    )
    messages = [{'role': 'user', 'content': [{'type': 'text', 'text': prompt},
                {'type': 'image_url', 'image_url': {'url': f'data:image/jpeg;base64,{image}'}}]}]
    models = [get_env_var('OPENROUTER_FREE_VISION_MODEL', 'google/gemma-4-26b-a4b-it:free'), 'openai/gpt-4o-mini']
    for model in dict.fromkeys(models):
        try:
            response = client.chat.completions.create(model=model, messages=messages, max_tokens=600)
            text = response.choices[0].message.content
            if text and text.strip():
                return {'observation': text.strip()}
        except Exception as exc:
            logger.warning('Soil vision model %s unavailable (status %s)', model, getattr(exc, 'status_code', 'unknown'))
    raise HTTPException(status_code=503, detail='Soil image analysis is temporarily unavailable. Please try again later.')


@router.post('/observe')
async def observe_soil(image: UploadFile = File(...)):
    if image.content_type not in {'image/jpeg', 'image/png', 'image/webp'}:
        raise HTTPException(status_code=400, detail='Upload a JPG, PNG or WEBP image.')
    data = await image.read(MAX_IMAGE_BYTES + 1)
    return await run_in_threadpool(observe_image, data)
