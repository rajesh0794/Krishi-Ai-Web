"""Read fertilizer labels from images using the configured vision provider."""
import base64
import io
import json
import logging

from fastapi import HTTPException
from PIL import Image, UnidentifiedImageError
from services.openrouter_client import get_client

logger = logging.getLogger(__name__)
MAX_BYTES = 10 * 1024 * 1024
FIELDS = ('name', 'category', 'npk', 'manufacturer', 'expiry', 'label_instructions',
          'suitable_crops', 'soil_conditions', 'benefits', 'application_methods',
          'safety', 'overuse_risks', 'uncertainties')


def scan_label(image_bytes: bytes, crop: str = '', soil: str = '') -> dict:
    if not image_bytes or len(image_bytes) > MAX_BYTES:
        raise HTTPException(status_code=400, detail='Choose an image no larger than 10 MB.')
    try:
        with Image.open(io.BytesIO(image_bytes)) as img:
            img.verify()
        with Image.open(io.BytesIO(image_bytes)) as img:
            img.thumbnail((2048, 2048))
            output = io.BytesIO()
            img.convert('RGB').save(output, format='JPEG', quality=90)
    except (UnidentifiedImageError, OSError, ValueError, Image.DecompressionBombError) as exc:
        raise HTTPException(status_code=400, detail='The file is not a valid image.') from exc

    client = get_client()
    if client is None:
        raise HTTPException(status_code=503, detail='Fertilizer scanning is not configured on the server.')
    prompt = (
        'Read this fertilizer package photo. Return a JSON object with string fields: '
        + ', '.join(FIELDS) + '. '
        'For name, category, npk, manufacturer, expiry and label_instructions transcribe only text visible '
        'on the package; write "Not visible" for anything unreadable or absent. Do not guess composition or expiry. '
        'For suitable_crops, soil_conditions, benefits, application_methods, safety and overuse_risks, '
        'give brief cautious general guidance only when the product is identifiable, distinguish guidance from '
        'label text, and say when local soil testing or expert advice is needed. If not a fertilizer package '
        'or image is unclear, say so in uncertainties and leave unidentified fields Not visible. '
        'Do not calculate application rates or assert a product suits this land from the image alone. '
        f'Optional user-supplied crop: {crop or "not provided"}; soil: {soil or "not provided"}.'
    )
    payload = base64.b64encode(output.getvalue()).decode('ascii')
    messages = [{'role': 'user', 'content': [{'type': 'text', 'text': prompt},
                 {'type': 'image_url', 'image_url': {'url': f'data:image/jpeg;base64,{payload}'}}]}]
    from config import get_env_var
    models = [get_env_var('OPENROUTER_FREE_VISION_MODEL', 'google/gemma-4-26b-a4b-it:free'), 'openai/gpt-4o-mini']
    for model in dict.fromkeys(models):
        try:
            response = client.chat.completions.create(model=model, messages=messages,
                response_format={'type': 'json_object'}, max_tokens=1000)
            data = json.loads(response.choices[0].message.content)
            if not isinstance(data, dict):
                raise ValueError('Invalid response')
            return {key: str(data.get(key) or 'Not visible') if isinstance(data.get(key), (str, int, float, type(None))) else 'Not visible' for key in FIELDS}
        except Exception as exc:
            logger.warning('Fertilizer vision model %s failed (status %s)', model, getattr(exc, 'status_code', 'unknown'))
    raise HTTPException(status_code=503, detail='Fertilizer image analysis is temporarily unavailable. Check the vision provider and try again.')
