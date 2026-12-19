# Krishi-AI

**Intelligent Precision Agriculture, Crop Intelligence & Marketplace Platform**

Krishi-AI is a full-stack agricultural decision-support platform powered by a unified **Java 21 + Spring Boot 3.5.4** REST backend (`springboot_backend/`) and a **React 18 + Vite** web application (`frontend/`). It runs in-JVM machine learning models, 23-commodity CART price forecasting, PDFBox soil OCR/reports, TF-IDF RAG assistance, geospatial nursery search, live mandi pricing, and Firebase-backed workflows behind a single REST service on port `8080`.

---

## Architecture Overview

```mermaid
flowchart LR
    Browser["Farmer / Admin Browser"] --> FE["React 18 + Vite SPA (Port 5173)"]
    FE -->|"/api/* (Vite Proxy / VITE_BACKEND_URL)"| SEC["Spring Security + AuthFilter + AiRateLimitFilter"]
    SEC --> API["Spring Boot 3.5.4 REST API (Port 8080)"]
    API --> ML["Pure-Java ML & RAG Engine\n(Random Forest · RBF-SVM · CART · TF-IDF · PDFBox)"]
    API --> DB["PostgreSQL (Prod) / H2 (Dev Fallback)"]
    API --> FB["Firebase Auth & Firestore"]
    API --> EXT["AI Models · Data.gov.in · ET RSS"]
```

---

## Key Capabilities & Pure-Java Algorithms

| Module | Endpoints | Pure-Java Algorithms & External APIs |
|---|---|---|
| **Crop Recommendation** | `/api/croprecommendation/predict`, `/api/croprecommendation/accuracy`, `/api/crop/predict` | `StandardScaler` + Random Forest (`field_crops`, 27 crops) & RBF-kernel SVM with Platt scaling + Wu–Lin–Weng coupling (`vegetables` & `flowers`), loaded from `models/*.json.gz` |
| **Crop Rotation & Planning** | `/api/croprotation/recommend`, `/api/croprotationplan/generate`, `/api/croprecommendation/recommend` | Gini-impurity CART `RandomForestTextClassifier` (`crop_rotation_dataset.csv`) + 3-year agronomic rotation chains |
| **Crop & Disease Vision** | `/api/cropidentification/identify`, `/api/plant-identification`, `/api/disease-detection`, `/api/disease-severity`, `/api/disease-report/pdf` | Java2D image normalization (with WebP passthrough), multi-provider AI Vision Model fallback, and Apache PDFBox PDF report generation |
| **Soil & Fertilizer Intelligence** | `/api/soil-test`, `/api/soil-test/ocr`, `/api/soil-health`, `/api/soil-image-analysis`, `/api/fertilizer-recommendation`, `/api/fertilizer-recommendation/scan` | Apache PDFBox soil report OCR, 60-tree `RandomForestRegressor` health scoring, `224×224` RGB `RandomForestTextClassifier` soil analysis, and NPK dosage prediction |
| **Commodity Prices & Mandi** | `/api/prices/overview`, `/api/prices/commodity`, `/api/priceprediction/*`, `/api/prices/mandi` | 23 CART MSE `DecisionTreeRegressor` models across `data/crops/*.csv` + live Data.gov.in Mandi API integration |
| **RAG Agricultural Assistant** | `/api/chatbot`, `/api/chatbot/chat`, `/api/disease-chatbot` | Unigram/bigram `(1,2)` TF-IDF cosine-similarity retrieval over `knowledge_base/*.md` with AI Language Model completion and local KB fallback |
| **Farm Twin, Irrigation & Tools** | `/api/irrigation/predict`, `/api/mushroom/predict`, `/api/soil-labs`, `/api/ee-shops`, `/api/farmer-news` | Leaflet & Three.js farm visualization, rule-based irrigation & mushroom safety, AI Model lab lookup, and Economic Times RSS proxy |
| **Marketplace, Nursery & Auth** | `/api/auth/*`, `/api/user/*`, `/api/admin/*`, `/api/market/*`, `/api/nursery/*`, `/api/shop/*`, `/api/rent/*`, `/api/discussions/*`, `/api/feedback`, `/api/contactus` | Stateless Firebase ID token + HMAC JWT auth, `@PreAuthorize` RBAC, Haversine geospatial nursery search, stock-safe ordering, and Firestore feedback |

---

## Repository Layout

```text
Krishi-Ai/
├── springboot_backend/                  # Unified Java 21 + Spring Boot 3.5.4 REST API (Port 8080)
│   ├── src/main/java/com/krishiai/backend/
│   ├── src/main/resources/              # application*.yml, db/schema.sql, models/, data/, knowledge_base/
│   ├── src/test/java/com/krishiai/backend/
│   ├── .env.example
│   ├── Dockerfile
│   ├── pom.xml
│   └── run.bat
├── frontend/                            # React 18 + Vite 5.4 Web Application (Port 5173)
│   ├── vite.config.js                   # Proxies /api -> http://localhost:8080
│   ├── .env.sample
│   └── src/
├── reference/                           # Project report draft, outline & technical notes
├── KRISHI-AI-SpringBoot-Documentation.md# Complete architecture, API, algorithm & security reference
└── README.md
```

---

## Quick Start (Local Development)

### Prerequisites
- **Java 21+** and **Maven 3.9+** (or `run.bat` / IntelliJ bundled Maven)
- **Node.js 18+** and **npm**

### 1. Configure Environment Files
```powershell
# Backend
cd springboot_backend
copy .env.example .env

# Frontend (optional locally — Vite already proxies /api to http://localhost:8080)
cd ..\frontend
copy .env.sample .env
```
> Place your local Firebase Admin service account JSON at `springboot_backend/config/service-account.json` (gitignored) if using `/api/feedback` or Firebase Firestore features.

### 2. Start the Spring Boot Backend (`http://localhost:8080`)
```powershell
cd springboot_backend
mvn spring-boot:run
# Or on Windows: .\run.bat
```
- Interactive Swagger / OpenAPI docs: `http://localhost:8080/docs` or `http://localhost:8080/swagger-ui.html`
- Health check: `GET http://localhost:8080/api/health`

### 3. Start the React Frontend (`http://localhost:5173`)
```powershell
cd frontend
npm install
npm run dev
```
- To expose Vite on your local network: `npm run dev -- --host 0.0.0.0`

---

## Security & Production Deployment

- **Persistent Database Required:** Embedded H2 (`jdbc:h2:mem:krishiai`) is only for local development and loses data on restart (`KrishiApplication` logs a warning on startup). For any deployment, configure PostgreSQL via `DATABASE_URL` or `DB_URL` / `DB_USER` / `DB_PASSWORD` and run with `--spring.profiles.active=prod`.
- **Restricted CORS (`CORS_ORIGINS`):** Defaults to `http://localhost:5173,http://127.0.0.1:5173` locally and must be set to your deployed frontend origin(s) in production (never `*`).
- **Rate Limiting on AI Endpoints:**
  - `CHAT_RATE_LIMIT` (default `20`/min per IP) protects `/api/chatbot` and `/api/chatbot/chat`.
  - `AI_RATE_LIMIT` (default `30`/min per IP via `AiRateLimitFilter`) protects public LLM and Vision endpoints (`/api/cropidentification/*`, `/api/disease-detection`, `/api/disease-severity`, `/api/plant-identification`, `/api/disease-chatbot`, `/api/soil-vision/*`, `/api/soil-quality/observe`, `/api/fertilizer-recommendation/scan`, `/api/soil-labs`, `/api/ee-shops`), returning HTTP `429 RATE_LIMITED` when exceeded.
- **Container Deployment (`springboot_backend/Dockerfile`):**
  ```bash
  cd springboot_backend
  docker build -t krishi-ai-backend .
  docker run -p 8080:8080 --env-file .env -e SPRING_PROFILES_ACTIVE=prod krishi-ai-backend
  ```
- **Frontend Deployment (`frontend/vercel.json`):** Set `VITE_BACKEND_URL`, `VITE_BACKEND_BASE_URL`, `VITE_CROP_API_URL`, and `VITE_CHATBOT_API_URL` to your deployed Spring Boot HTTPS URL.

---

## Testing & Verification

```powershell
# Backend (JUnit 5 + MockMvc + Embedded Tomcat)
cd springboot_backend
mvn test

# Frontend Unit Tests & Production Build
cd ..\frontend
node --test src/lib/authFlow.test.js src/mains/farm/geometry.test.js src/mains/irrigation/irrigation.test.js src/mains/soil/soilCropPlanner.test.js src/mains/tools/npkMath.test.js
npm run build
```

- **Backend (`springboot_backend`):** `13` tests passing (`ApiCompatibilityTest`, `SecurityAndMarketplaceTest`, `TomcatMultipartReproTest`).
- **Frontend (`frontend`):** `19` unit tests passing and Vite production bundle verified (`2553` modules).

---

## Additional Documentation

- Complete Technical Reference: [KRISHI-AI-SpringBoot-Documentation.md](KRISHI-AI-SpringBoot-Documentation.md)
- Backend Guide: [springboot_backend/README.md](springboot_backend/README.md)
- Project Report Draft: [reference/Krishi-AI-Project-Report-Draft.txt](reference/Krishi-AI-Project-Report-Draft.txt)
- Multilingual UI Setup: [LANGUAGE_CHANGING.md](LANGUAGE_CHANGING.md)
