# Agricultural intelligence API

`main.py` creates the FastAPI application and registers both feature routers and older compatibility routes. Run `python -m uvicorn main:app --reload --port 8000` from this directory; visit `/docs` for the registered endpoints.

- Feature directories such as `croprecommendation/`, `soil_health_analyzer/` and `disease_severity/` contain their own router, schemas and service.
- `routers/`, `schemas/` and `services/` contain shared and compatibility endpoints and their implementation.
- `config.py` loads configuration and defines data and model locations; `knowledge_base/` contains chatbot reference material.
- `tests/` contains automated tests. The `verify*.py` and other scripts at the API root are manual diagnostics.

Install dependencies from `requirements.txt`. Model artifacts, datasets and uploads are generally ignored by Git and must be supplied separately where required. API keys and other settings can be supplied through environment variables or an `.env` file; see `config.py` and the local example if available.

OpenRouter services read `OPENROUTER_API_KEY`, or `OPENROUTER_API_KEY_BACKUP` if the primary variable is empty. A duplicate key has the same account, balance and limits; it does not act as a separate account or fix a rejected key.

For crop recommendations, place the training dataset at `api/Crop_recommendation.csv` and run `python -m croprecommendation.trainer` from `api/` to create the category model files in `api/models/`. Model files are not committed to Git. Categories absent from the dataset cannot be trained; use a compatible dataset containing the crops needed. Restart the API after installing or replacing models.

Crop prediction uses the local category models and does not require an API key. The model score is not field-level accuracy or a probability of successful harvest. The accuracy endpoint currently evaluates against the full available dataset, including training rows, and reports in-sample agreement only; use independent, representative local field data to validate real-world performance. Soil nutrients must be in kg/ha, temperature in °C, humidity in percent, pH on the 0–14 scale, and rainfall in mm; match climate measurements to the training dataset's conditions and time period.

The three-year rotation endpoint (`POST /api/croprotationplan/generate`) provides an illustrative rule-based sequence for a limited set of previous crops. It does not use soil tests or local growing conditions and is not a validated field-specific recommendation. No API key is used. Unknown crops return an error instead of a default sequence.

Fertilizer label scanning uses `POST /api/fertilizer-recommendation/scan` with an image and optional `crop` and `soil` form fields. Configure `OPENROUTER_API_KEY` (or `OPENROUTER_API_KEY_BACKUP`) and restart the API. The scan is AI-assisted label reading, not a soil test or validated dose recommendation. The page's calculator scales an existing product rate supplied by the user; it does not connect to registered land records.
# Mandi price data

The crop prices page reads daily wholesale mandi records from the Open Government Data platform through `GET /api/prices/mandi`. Set `DATA_GOV_IN_API_KEY` in `api/.env` or the API server environment and restart the API. Obtain a key from https://data.gov.in/; keep it on the server, not in a `VITE_` variable. `DATA_GOV_IN_MANDI_RESOURCE_ID` can override the default resource ID `9ef84268-d588-465a-a308-a864a43d0070` if data.gov.in assigns access to a different compatible resource.

The source reports daily market records, not live exchange quotes. Availability depends on the government API and the account's access; its API details page may report that the resource API is unavailable. The application shows an unavailable state instead of invented prices when a key or feed is unavailable.

