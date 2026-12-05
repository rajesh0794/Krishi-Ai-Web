"""Plant health assistant with OpenRouter and optional Groq fallback."""
import logging
from fastapi.concurrency import run_in_threadpool
from services.openrouter_client import get_client as get_openrouter_client
from services.groq_client import get_client as get_groq_client

logger = logging.getLogger(__name__)


def _reply(message: str, context: dict) -> str:
    prompt = (
        "You are AI Plant Doctor. Help with plant diseases, prevention and care in clear, practical language. "
        "Treat any supplied diagnosis as tentative, ask for missing details, and do not invent certainty. "
        "For pesticides, recommend only locally approved products and following their labels; "
        "suggest consulting a local plant health expert when needed. "
        f"Plant: {context.get('plant') or 'unknown'}. Possible disease: {context.get('disease') or 'unknown'}."
    )
    messages = [{"role": "system", "content": prompt}, {"role": "user", "content": message}]
    providers = [
        (get_openrouter_client, ["google/gemma-4-26b-a4b-it:free", "nvidia/nemotron-3.5-super-vl:free"]),
        (get_groq_client, ["llama-3.1-8b-instant"]),
    ]
    for get_client, models in providers:
        try:
            client = get_client()
        except Exception:
            logger.warning("Plant doctor provider setup failed", exc_info=True)
            continue
        if client is None:
            continue
        for model in models:
            try:
                response = client.chat.completions.create(model=model, messages=messages, max_tokens=600, temperature=0.4)
                content = response.choices[0].message.content
                if content and content.strip():
                    return content.strip()
            except Exception as exc:
                logger.warning("Plant doctor model %s failed (status %s)", model, getattr(exc, "status_code", "unknown"))
    raise RuntimeError("Plant Doctor is temporarily unavailable. Please try again later.")


async def chat_with_plant_doctor(message: str, context: dict | None) -> str:
    return await run_in_threadpool(_reply, message, context or {})
