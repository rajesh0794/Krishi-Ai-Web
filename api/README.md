# Agricultural intelligence API

`main.py` creates the FastAPI application and registers both feature routers and older compatibility routes. Run `python -m uvicorn main:app --reload --port 8000` from this directory; visit `/docs` for the registered endpoints.

- Feature directories such as `croprecommendation/`, `soil_health_analyzer/` and `disease_severity/` contain their own router, schemas and service.
- `routers/`, `schemas/` and `services/` contain shared and compatibility endpoints and their implementation.
- `config.py` loads configuration and defines data and model locations; `knowledge_base/` contains chatbot reference material.
- `tests/` contains automated tests. The `verify*.py` and other scripts at the API root are manual diagnostics.

Install dependencies from `requirements.txt`. Model artifacts, datasets and uploads are generally ignored by Git and must be supplied separately where required. API keys and other settings can be supplied through environment variables or an `.env` file; see `config.py` and the local example if available.
