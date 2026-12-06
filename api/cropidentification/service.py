"""Crop identification service — uses OpenRouter/Groq/Gemini vision to identify crops from images and provide farming advice."""
import base64
import json
import logging
from pathlib import Path

from config import get_env_var

logger = logging.getLogger(__name__)

CROP_DESCRIPTIONS = {
    "rice": "Staple cereal crop grown in flooded paddies. Kharif season.",
    "wheat": "Rabi cereal crop. Grows in cool, dry climates.",
    "maize": "Kharif cereal. Tall stalks with cobs. High yield.",
    "cotton": "Kharif cash crop. White fluffy bolls at maturity.",
    "sugarcane": "Tall perennial grass. Kharif. Used for sugar production.",
    "tomato": "Warm-season vegetable. Red/yellow fruits on vines.",
    "potato": "Cool-season tuber crop. Underground starchy tubers.",
    "onion": "Bulb vegetable. Rabi season. Pungent smell.",
    "soybean": "Legume. Kharif. Nitrogen-fixing. High protein seeds.",
    "groundnut": "Legume. Kharif. Underground pods with oil-rich seeds.",
}


def _encode_image(image_bytes: bytes) -> str:
    return base64.b64encode(image_bytes).decode("utf-8")


async def _call_openai_vision(prompt: str, b64: str, mime: str) -> dict:
    """Call OpenAI/OpenRouter vision model to identify crop."""
    from services.openrouter_client import get_client as get_or_client
    client = get_or_client()
    if client is None:
        raise RuntimeError("OPENROUTER_API_KEY is not configured on the server.")
    
    messages = [{
            "role": "user",
            "content": [
                {"type": "text", "text": prompt},
                {"type": "image_url", "image_url": {"url": f"data:{mime};base64,{b64}"}},
            ],
        }]
    try:
        response = client.chat.completions.create(model="openai/gpt-4o-mini", messages=messages, response_format={"type": "json_object"}, max_tokens=500)
    except Exception as exc:
        if getattr(exc, "status_code", None) != 402:
            raise
        response = client.chat.completions.create(model=get_env_var("OPENROUTER_FREE_VISION_MODEL", "google/gemma-4-26b-a4b-it:free"), messages=messages, response_format={"type": "json_object"}, max_tokens=500)
    return json.loads(response.choices[0].message.content)


async def _call_groq_vision(prompt: str, b64: str, mime: str) -> dict:
    """Fallback: Call Groq vision model."""
    from groq import Groq
    api_key = get_env_var("GROQ_API_KEY")
    if not api_key:
        raise RuntimeError("GROQ_API_KEY is not configured.")
    client = Groq(api_key=api_key)
    response = client.chat.completions.create(
        model="llama-3.2-11b-vision-preview",
        messages=[{
            "role": "user",
            "content": [
                {"type": "text", "text": prompt},
                {"type": "image_url", "image_url": {"url": f"data:{mime};base64,{b64}"}},
            ],
        }],
        response_format={"type": "json_object"},
    )
    return json.loads(response.choices[0].message.content)


async def identify_from_image(image_bytes: bytes, filename: str) -> dict:
    """Identify crop from image using AI vision."""
    b64 = _encode_image(image_bytes)
    ext = Path(filename).suffix.lower().lstrip(".")
    mime = f"image/{ext}" if ext in ("jpg", "jpeg", "png", "webp") else "image/jpeg"

    prompt = (
        "Identify the crop visible in this image. If the subject is not a crop, is unclear, or cannot be identified reliably, return crop as Unknown and explain why. Do not guess. "
        "Reply in JSON: {\"crop\": \"<name>\", \"confidence\": <0-100>, "
        "\"description\": \"<one sentence>\", "
        "\"alternatives\": [{\"crop\": \"<name>\", \"confidence\": <0-100>}]}"
    )

    # Try OpenRouter first (OpenAI-compatible)
    try:
        data = await _call_openai_vision(prompt, b64, mime)
        return {
            "crop_name": data.get("crop", "Unknown"),
            "confidence": None,
            "description": data.get("description") or CROP_DESCRIPTIONS.get(data.get("crop", "").lower()),
            "alternatives": [],
            "source": "OpenRouter",
        }
    except Exception as e:
        logger.warning("OpenRouter vision failed (status %s)", getattr(e, "status_code", "unknown"))

    # Try Groq as fallback
    try:
        data = await _call_groq_vision(prompt, b64, mime)
        return {
            "crop_name": data.get("crop", "Unknown"),
            "confidence": None,
            "description": data.get("description") or CROP_DESCRIPTIONS.get(data.get("crop", "").lower()),
            "alternatives": [],
            "source": "Groq",
        }
    except Exception as e:
        logger.warning(f"Groq vision failed: {e}")

    raise RuntimeError("Crop identification failed: all AI providers are unavailable. Check your API keys.")


async def get_chat_response(message: str, crop_context: str) -> str:
    """Use the shared plant doctor provider fallback for crop questions."""
    from disease_chatbot.service import chat_with_plant_doctor
    return await chat_with_plant_doctor(message, {"plant": crop_context or "unknown"})
