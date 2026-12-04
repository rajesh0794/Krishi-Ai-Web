# Krishi-AI

Krishi-AI is an agriculture platform with a React frontend, an Express backend, and a Python API for agricultural predictions and assistance.

## Repository layout

```text
frontend/          React and Vite web application
backend/           Express API, authentication, marketplace and database access
krishi-ai-api/     FastAPI prediction and agricultural intelligence API
legacy/            Earlier standalone APIs and chatbot
DOCUMENTS/         Project notes and original project overview
```

The Express API and FastAPI serve different purposes and both are used by the web application. Earlier Flask services live in `legacy/`; see [its README](legacy/README.md) before using them. The earlier project overview is retained in [DOCUMENTS](DOCUMENTS/project-vision-original.md).



cd ~/OneDrive/Desktop/Krishi-Ai/krishi-ai-api
source .venv/Scripts/activate
python -m uvicorn main:app --reload --port 8000

## Run locally

Each application has its own dependencies and runs from its own directory. Configure the required database connections and API keys for the features you intend to use.

```bash
cd backend
npm install
npm run dev
```

The Express server defaults to port 8080. In a second terminal:

```bash
cd krishi-ai-api
python -m venv .venv
# Activate .venv for your shell, then:
pip install -r requirements.txt
```

FastAPI documentation is available at `http://localhost:8000/docs`. Some prediction endpoints require model files or datasets that are not included in Git; see [the API guide](krishi-ai-api/README.md).

In another terminal:

```bash
cd frontend
npm install
npm run dev
```

The frontend normally runs at `http://localhost:5173`. Its Express URL can be configured with `VITE_BACKEND_URL`; individual AI features may require additional configuration.
