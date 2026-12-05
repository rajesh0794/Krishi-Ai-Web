"""Plant identification service — uses OpenRouter/Groq vision to identify plants and detect diseases from images."""
import base64
import json
import logging
from pathlib import Path

from config import get_env_var

logger = logging.getLogger(__name__)


class VisionUnavailable(RuntimeError):
    """A safe, user-facing reason why image analysis could not run."""

# Sample plant database for taxonomy fallback
PLANT_DB = {
    "tomato": {"common_name": "Tomato", "scientific_name": "Solanum lycopersicum", "family": "Solanaceae", "description": "A widely cultivated garden vegetable, native to South America."},
    "potato": {"common_name": "Potato", "scientific_name": "Solanum tuberosum", "family": "Solanaceae", "description": "A starchy tuberous crop, one of the world's main food crops."},
    "rice": {"common_name": "Rice", "scientific_name": "Oryza sativa", "family": "Poaceae", "description": "A cereal grain, staple food for over half the world's population."},
    "cotton": {"common_name": "Cotton", "scientific_name": "Gossypium hirsutum", "family": "Malvaceae", "description": "A soft, fluffy fiber that grows in a boll, used for textiles."},
    "maize": {"common_name": "Maize/Corn", "scientific_name": "Zea mays", "family": "Poaceae", "description": "A cereal grain first domesticated by indigenous peoples in southern Mexico."},
    "wheat": {"common_name": "Wheat", "scientific_name": "Triticum aestivum", "family": "Poaceae", "description": "A grass widely cultivated for its seed, a staple food worldwide."},
    "apple": {"common_name": "Apple", "scientific_name": "Malus domestica", "family": "Rosaceae", "description": "A deciduous tree bearing pomaceous fruit, widely cultivated."},
    "grape": {"common_name": "Grape", "scientific_name": "Vitis vinifera", "family": "Vitaceae", "description": "A woody vine bearing fruits used for wine, juice, and fresh consumption."},
    "banana": {"common_name": "Banana", "scientific_name": "Musa acuminata", "family": "Musaceae", "description": "An elongated, edible fruit produced by large herbaceous flowering plants."},
    "mango": {"common_name": "Mango", "scientific_name": "Mangifera indica", "family": "Anacardiaceae", "description": "A tropical stone fruit, known as the king of fruits."},
}


def _encode_image(image_bytes: bytes) -> str:
    return base64.b64encode(image_bytes).decode("utf-8")


def _resolve_taxonomy(plant: str) -> dict:
    """Resolve taxonomy info from local DB using fuzzy matching on plant name."""
    if not plant:
        return {}
    key = plant.strip().lower()
    for name, info in PLANT_DB.items():
        if name in key or key in name:
            return info
    return {}


def _call_openai_vision(prompt: str, b64: str, mime: str) -> dict:
    """Call OpenRouter vision model (OpenAI-compatible) to identify plant & disease."""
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
        response = client.chat.completions.create(
            model="openai/gpt-4o-mini", messages=messages,
            response_format={"type": "json_object"}, max_tokens=600,
        )
    except Exception as exc:
        if getattr(exc, "status_code", None) != 402:
            raise
        logger.info("OpenRouter credits insufficient; trying free vision model")
        response = client.chat.completions.create(
            model=get_env_var("OPENROUTER_FREE_VISION_MODEL", "google/gemma-4-26b-a4b-it:free"),
            messages=messages, response_format={"type": "json_object"}, max_tokens=600,
        )
    return json.loads(response.choices[0].message.content)


def _call_groq_vision(prompt: str, b64: str, mime: str) -> dict:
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


def _to_float(value):
    """Safely coerce a value to float or None."""
    try:
        if value is None:
            return None
        return float(value)
    except (TypeError, ValueError):
        return None


async def identify_plant(image_bytes: bytes, filename: str = "image.jpg", plant_hint: str = "") -> dict:
    """Identify plant and detect disease from an image using AI vision."""
    b64 = _encode_image(image_bytes)
    ext = Path(filename).suffix.lower().lstrip(".")
    mime = f"image/{ext}" if ext in ("jpg", "jpeg", "png", "webp") else "image/jpeg"

    prompt = (
        "Analyze this image for a flower or vegetable plant and visible signs of disease. "
        "Do not assume the user's plant label is correct. If the image is unclear, not a flower or vegetable, or does not show enough evidence, set health_status to Unknown and explain why in symptoms. "
        "Do not invent a diagnosis or claim a plant is healthy when uncertain. Describe visible evidence and possible alternatives; suggest expert confirmation. "
        "Provide concise, practical care, prevention and protection advice appropriate to the observed symptoms. If uncertain, give only general low-risk care and recommend expert confirmation. Do not recommend specific pesticides, dosages, or unverified treatments. "
        f"User-provided plant hint: {plant_hint or 'none'}. "
        "Reply in JSON with exactly these fields: "
        "{\"plant\": \"<common name>\", \"scientific_name\": \"<scientific name>\", "
        "\"family\": \"<botanical family>\", \"confidence\": <0-100>, "
        "\"description\": \"<one sentence about the plant>\", "
        "\"health_status\": \"Healthy, Diseased, or Unknown\", "
        "\"disease\": \"<disease name if diseased, else empty string>\", "
        "\"disease_confidence\": <0-100 or null>, "
        "\"symptoms\": \"<brief visible symptoms, else empty string>\", "
        "\"remedy\": \"<immediate care steps>\", "
        "\"prevention\": \"<steps to prevent recurrence>\", "
        "\"protection\": \"<steps to protect nearby plants>\"}"
    )

    data = None
    source = None
    credit_error = False

    # Try OpenRouter first
    try:
        data = _call_openai_vision(prompt, b64, mime)
        source = "OpenAI"
    except Exception as e:
        credit_error = getattr(e, "status_code", None) == 402
        logger.warning("OpenRouter vision failed (status %s)", getattr(e, "status_code", "unknown"))

    # Fallback to Groq
    if data is None:
        try:
            data = _call_groq_vision(prompt, b64, mime)
            source = "Groq"
        except Exception as e:
            logger.warning(f"Groq vision failed: {e}")

    # Never substitute a fabricated diagnosis when the vision providers fail.
    if not data:
        if credit_error:
            raise VisionUnavailable("Image analysis needs more OpenRouter credits. Add credits to the configured account or configure another vision provider.")
        raise VisionUnavailable("Image analysis is unavailable. Check the server's vision API configuration and try again.")

    plant_name = data.get("plant") or "Unknown"
    taxonomy = _resolve_taxonomy(plant_name)

    return {
        "plant": plant_name,
        "confidence": None,
        "common_name": taxonomy.get("common_name") or plant_name,
        "scientific_name": data.get("scientific_name") or taxonomy.get("scientific_name"),
        "family": data.get("family") or taxonomy.get("family"),
        "description": data.get("description") or taxonomy.get("description") or "",
        "health_status": data.get("health_status") or "Unknown",
        "disease": data.get("disease") or "",
        "disease_confidence": None,
        "symptoms": data.get("symptoms") or "",
        "remedy": data.get("remedy") or "",
        "prevention": data.get("prevention") or "",
        "protection": data.get("protection") or "",
        "source": source or "AI",
    }

