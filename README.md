<div align="center">
  <img src="frontend/src/assets/Krishi-logo.svg" alt="Krishi-AI — Modern Agriculture" width="340"/>
  <h3><i>Empowering Agriculture with Unified Intelligence</i></h3>
</div>

# Krishi-AI (Smart Agriculture Intelligence Platform)

> Krishi-AI is an intelligent precision agriculture platform integrating a unified **Java 21 + Spring Boot 3.5.4** REST backend and a **React 18 + Vite** web application—combining Pure-Java ML crop recommendation, 23-commodity CART price forecasting, multimodal AI Vision crop & disease diagnosis, soil health analysis, PDFBox soil OCR & PDF reporting, TF-IDF RAG assistance, Digital Farm Twins, irrigation planning, nursery & mandi marketplaces, and role-based governance.

![Endpoints](https://img.shields.io/badge/REST_Endpoints-70%2B-2D6A4F)
![Java](https://img.shields.io/badge/Java-21-1B4332)
![SpringBoot](https://img.shields.io/badge/Spring_Boot-3.5.4-40916C)
![ML](https://img.shields.io/badge/Pure--Java_ML-RF%20%C2%B7%20SVM%20%C2%B7%20CART-52B788)
![React](https://img.shields.io/badge/React-18-61DAFB)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-Firestore%20%2F%20H2-336791)
![Docker](https://img.shields.io/badge/Docker-JRE_21-2496ED)
![Tests](https://img.shields.io/badge/Tests-13_Backend_%C2%B7_19_Frontend-2E8B57)
![License](https://img.shields.io/badge/License-MIT-lightgrey)

## Table of Contents
0. [Problem Statement](#0-problem-statement)
1. [Our Solution](#1-our-solution)
2. [Key Features](#2-key-features)
3. [Technology Stack](#3-technology-stack)
4. [System Architecture](#4-system-architecture)
5. [How It Works](#5-how-it-works)
6. [Security & Governance](#6-security--governance)
7. [Project Structure & Quick Start](#7-project-structure--quick-start)

---

## 0. Problem Statement

Over **60%+ of India depends on agriculture**, yet field-level farming still relies on manual visits, delayed lab reports, and disconnected tools. This causes:

- **Late disease detection:** infections are spotted only after severe spread, causing avoidable crop loss.
- **Generic advisory:** blanket fertilizer and irrigation schedules ignore hyper-local soil health and climate.
- **Mandi price blindness:** fluctuating market rates and seasonal trends are difficult to track, forcing distress sales.
- **Inefficient water use:** guesswork irrigation leads to crop stress and groundwater wastage.
- **Fragmented ecosystem:** farmers juggle separate apps for weather, news, nurseries, equipment rental, and expert diagnosis.
- **Reliability & fallback gap:** standard AI tools break when external vision or language model providers stall or keys are absent.

---

## 1. Our Solution

**Krishi-AI** unifies farm diagnostics, agronomic ML, market intelligence, and community commerce into one responsive web platform powered by a single Spring Boot REST backend:

| Problem | How Krishi-AI solves it |
|---|---|
| Late disease & crop identification | **Multimodal AI Vision Diagnosis** from leaf/crop photos with symptom observations, treatments, prevention, and downloadable **Apache PDFBox** reports (`/api/disease-report/pdf`) |
| Generic advisory | **Pure-Java Precision Agronomy** using Random Forest (`field_crops`), RBF-SVM with Platt scaling & Wu–Lin–Weng coupling (`vegetables`, `flowers`), and CART crop-rotation models on actual N, P, K, pH, moisture, and climate inputs |
| Delayed lab reports | **Automated PDFBox Soil Report OCR** (`/api/soil-test/ocr`) extracts N, P, K, pH, OC, and EC directly from uploaded lab PDFs alongside AI-assisted lab & store locators |
| Mandi price blindness | **23-Commodity CART Decision Tree Price Forecaster** (`data/crops/*.csv`) for 12-month price curves & gainers/losers plus live **Data.gov.in** mandi rates |
| Fragmented tools | **Unified Portal** combining Digital Farm Twin (Three.js + Leaflet), irrigation sketches, nursery geospatial search (Haversine), mandi contracts, rentals, and a **24/7 TF-IDF RAG AI Assistant** |
| External AI downtime | **Multi-Provider AI Model Fallback & Local KB Engine** seamlessly falls back across configured AI Models and local TF-IDF knowledge base / agronomic rule engines |

---

## 2. Key Features

- **Role-Based Access Control:** Supports authenticated `FARMER`, `CUSTOMER`, `NURSERY`, `AGENT`, and `ADMIN` roles (`@PreAuthorize` + Spring Security) alongside public intelligence tools.
- **Pure-Java In-JVM Machine Learning & Analytics:**
  - **Crop Recommendation (`CropMlService`):** Evaluates `RandomForestClassifierModel` (27 field crops) and `RbfSvmClassifierModel` (20 vegetables, 20 flowers) exported from `models/*.json.gz`, plus `/api/croprecommendation/accuracy` evaluation over `Crop_recommendation.csv`.
  - **Commodity Price Forecasting (`PriceForecastEngine`):** Trains 23 CART MSE `DecisionTreeRegressor` models across `data/crops/*.csv` to generate 12-month commodity forecasts and 6-month high/low matrices.
  - **Soil Health & RGB Image Analysis (`SoilAnalysisService`):** 60-tree `RandomForestRegressor` for composite soil health scoring (`soil_health_dataset.csv`) and 4 Gini `RandomForestTextClassifier` models over `224×224` RGB statistics (`soil_image_dataset.csv`).
  - **Fertilizer Intelligence (`FertilizerService`):** Gini `RandomForestTextClassifier` + MSE `RandomForestRegressor` (`fertilizer_dataset.csv`) for fertilizer selection, dosage estimation, and split schedules.
  - **Crop Rotation & 3-Year Plan (`CropRotationService`):** Gini CART `RandomForestTextClassifier` (`crop_rotation_dataset.csv`) and structured 3-year legume/cereal rotation chains.
- **Specialized Vision & Tools:** Crop identification (`/api/cropidentification/identify` with confidence & top alternatives), plant identification, disease detection/severity, soil quality vision, fertilizer label scanner, irrigation predictor, mushroom safety checker, and Economic Times RSS news (`/api/farmer-news`).
- **24/7 RAG-Powered AI Chatbots (`RagKnowledgeBaseService`, `ChatbotService`):** Platform Assistant (`/api/chatbot`), Plant Doctor (`/api/disease-chatbot`), and Crop Chat (`/api/cropidentification/chat`) using unigram/bigram `(1,2)` TF-IDF cosine-similarity retrieval over `knowledge_base/*.md`, AI Language Model completion, and grounded local fallback.
- **Nursery, Mandi & Store Ecosystem:** Haversine geospatial nursery search, stock-safe seedling ordering, live mandi trading & forward contracts, agri-shop catalog, machinery rentals, community discussions, and Firestore-backed feedback.
- **Hardened Security & Verification:** `BCrypt` passwords, Firebase ID token + HMAC-SHA256 JWT authentication (`AuthFilter`), per-IP rate limiting (`AiRateLimitFilter` at `AI_RATE_LIMIT=30/min` + `ChatbotService` at `CHAT_RATE_LIMIT=20/min`), restricted `CORS_ORIGINS`, **13** Spring Boot tests, and **19** frontend unit tests.

---

## 3. Technology Stack

| Layer | Technology |
|---|---|
| **Frontend** | React 18, Vite 5.4, React Router 6, Tailwind CSS, Bootstrap, Framer Motion, Chart.js |
| **Maps & 3D** | Leaflet (`react-leaflet`), Mapbox GL, Three.js (`@react-three/fiber`) |
| **Unified Backend API** | Java 21, Spring Boot 3.5.4, Spring Web MVC, Bean Validation, Actuator, springdoc-openapi (`/docs`) |
| **Pure-Java ML & NLP** | In-JVM `RandomForestClassifierModel`, `RbfSvmClassifierModel`, `DecisionTreeRegressor`, `RandomForestRegressor`, `RandomForestTextClassifier`, `RagKnowledgeBaseService` (TF-IDF) |
| **PDF & Image Processing** | Apache PDFBox 3.0.4 (Soil OCR & Disease PDF Reports), Java2D `ImageIO` (JPEG/WebP normalization & RGB extraction) |
| **AI Vision & Language** | Multi-provider AI Model REST Client (`LlmVisionClient`) + Curated Agronomy Knowledge Base (`knowledge_base/*.md`) |
| **Data & Market APIs** | Data.gov.in Mandi API (`MandiPriceService`), Economic Times Agriculture RSS, OpenWeatherMap / Open-Meteo / Nominatim |
| **Database & Storage** | PostgreSQL (Production via `DATABASE_URL`/`DB_URL`), H2 PostgreSQL-mode (Local Dev/Test), Spring Data JPA, Firebase Firestore |
| **Security & Auth** | Spring Security, Firebase Admin SDK 9.4.3, JJWT 0.12.6, BCrypt, Restricted CORS, Per-IP AI/Chat Rate Limiting |
| **Containers & Hosting** | Multi-stage Docker (`Dockerfile`: JDK 21 → JRE 21), Vercel (`frontend/vercel.json`) |

---

## 4. System Architecture

Krishi-AI consolidates all application logic, security, database persistence, and Pure-Java ML/RAG execution inside one modular **Spring Boot 3.5.4** REST backend paired with the **React 18 + Vite** SPA.

```mermaid
flowchart LR
    UI["React 18 + Vite SPA
(Port 5173)"] <-->|"HTTPS / Bearer JWT or Firebase Token"| SEC["Spring Security Chain
AuthFilter · AiRateLimitFilter · CORS"]
    SEC --> API["Spring Boot 3.5.4 REST API
(Port 8080 · /docs)"]

    subgraph Core["In-JVM Services & Pure-Java Engines"]
        API --> ML["Pure-Java ML & RAG
RF · RBF-SVM · CART · TF-IDF"]
        API --> DOC["Apache PDFBox & Java2D
OCR · PDF Reports · RGB Stats"]
        API --> BIZ["Marketplace · Nursery · Auth
Haversine · RBAC · Stock Control"]
    end

    API --> DB[("PostgreSQL (Prod)
H2 (Dev Fallback)")]
    API --> FB[("Firebase Auth &
Firestore")]
    API -.->|"Vision / Chat / Mandi / RSS"| EXT["AI Models · Data.gov.in
ET RSS"]
```

| Tier | Core Responsibility |
|---|---|
| **Frontend (React + Vite)** | Role-aware portals, crop/soil/disease forms, Chart.js price trends, Leaflet farm boundaries, 3D Farm Twin, and `/api` dev proxy |
| **Security Layer (Spring Security)** | Dual Firebase/JWT verification (`AuthFilter`), `@PreAuthorize` RBAC, strict `CORS_ORIGINS`, and `429` sliding-window rate limiting (`AiRateLimitFilter`) |
| **Application & ML Services** | 13 REST controllers serving in-JVM Random Forest / RBF-SVM / CART / TF-IDF models, PDFBox OCR/reports, and multi-provider AI Model fallback |
| **Persistence** | 9 Spring Data JPA tables (PostgreSQL in production; H2 locally with startup persistence warning) plus Firestore for feedback & marketplace sync |

---

## 5. How It Works

### 5.1 Authentication & Role Routing

1. **Sign-in:** Users authenticate via Email/Password (`/api/auth/signup`, `/api/auth/signin`), Google OAuth, or Firebase Authentication (`firebase.js`).
2. **Dual Token Verification:** `AuthFilter` validates incoming `Authorization: Bearer <token>` headers against `FirebaseTokenVerifier` first and falls back to HMAC-SHA256 `JwtService`.
3. **RBAC Enforcement:** Spring Security binds `ROLE_<ROLE>` authorities and enforces `@PreAuthorize` checks across user profile, feedback, nursery owner, and `/api/admin/**` routes.

### 5.2 Crop Intelligence & AI Vision Request Flow

```mermaid
sequenceDiagram
    participant F as Farmer (React UI)
    participant S as Spring Security + AiRateLimitFilter
    participant C as REST Controller & Service
    participant M as Pure-Java ML / AI Model
    participant FB as Local KB / Rule Fallback

    F->>S: POST /api/croprecommendation/predict or /api/cropidentification/identify
    S->>S: Verify CORS, Auth & Per-IP Rate Limit (429 if exceeded)
    S->>C: Dispatch validated JSON or Multipart upload
    alt Tabular ML (Crop / Price / Soil / Rotation)
        C->>M: Evaluate In-JVM RF, RBF-SVM or CART Model
        M-->>C: Prediction, confidence & alternatives
    else Vision / Chatbot Request
        C->>M: Normalize image (Java2D) & query configured AI Model
        alt AI Model Available
            M-->>C: Structured JSON diagnosis, confidence & advice
        else Provider Unavailable
            C->>FB: Serve TF-IDF KB fallback or clear HTTP 503 error
        end
    end
    C-->>F: Structured JSON response / downloadable PDF report
```

| Pipeline | Execution Flow |
|---|---|
| **Crop & Disease Vision** | `Upload Image` → `AiRateLimitFilter (30/min)` → `MIME & Size Check` → `Java2D Normalize / WebP` → `AI Vision Model` → `Diagnosis + PDF Report` |
| **Crop & Soil ML** | `Soil Params / PDFBox OCR` → `StandardScaler + RF / RBF-SVM` → `Primary Crop + Confidence + Top 3 + 3-Year Plan` |
| **Price Intelligence** | `Commodity Request` → `23 CART DecisionTreeRegressors (WPI + Rainfall)` → `12-Month Forecast + Gainers/Losers + Data.gov.in Mandi` |
| **RAG Chatbot** | `Farmer Query` → `Rate Limit (20/min)` → `TF-IDF (1,2)-gram KB Retrieval` → `AI Language Model / Local KB Fallback` |
| **Nursery & Market** | `Haversine Search / Quick-Login` → `Stock Check & Order / Forward Contract` → `PostgreSQL / Firestore Persistence` |

---

## 6. Security & Governance

- **Authentication & Hashing:** `BCrypt` password hashing, signed HMAC-SHA256 JWTs (`jjwt`), Firebase Admin ID token verification (`FirebaseTokenVerifier`), and Google OAuth redirects.
- **Role-Based Access Control:** Server-side `@PreAuthorize` guards across `/api/admin/**`, `/api/nursery/admin/**`, `/api/feedback/**`, `/api/user/**`, `/api/crop/history/**`, and `/api/rent/order`.
- **Upload & Input Validation:** Jakarta Bean Validation (`@Valid`) across DTOs plus a `20MB`/`25MB` servlet multipart bound and `10MB` image validation ceiling.
- **Rate Limiting & CORS Hardening:**
  - `ChatbotService` limits `/api/chatbot*` to `CHAT_RATE_LIMIT` (default **20 req/min/IP**).
  - `AiRateLimitFilter` limits all public AI Vision & LLM endpoints to `AI_RATE_LIMIT` (default **30 req/min/IP**, HTTP `429 RATE_LIMITED`).
  - `CORS_ORIGINS` defaults to `http://localhost:5173,http://127.0.0.1:5173` locally and must be locked to your production domain via `application-prod.yml`.
- **Persistence Hygiene:** Embedded H2 logs a startup `WARN` when active outside tests; configure PostgreSQL (`DATABASE_URL` / `DB_URL`) for persistent deployments.
- **Secret Hygiene & Governance:** All AI Model keys, database credentials, and `springboot_backend/config/service-account.json` remain strictly server-side and gitignored. Includes Privacy Policy, Terms & Conditions, Cookie Policy, and **MIT License**.

---

## 7. Project Structure & Quick Start

```text
Krishi-Ai/
├── springboot_backend/                      # Unified Java 21 + Spring Boot 3.5.4 REST API (Port 8080)
│   ├── src/main/java/com/krishiai/backend/  # Controllers, Services, Security, JPA & Pure-Java ML/RAG
│   ├── src/main/resources/                  # application*.yml, db/schema.sql, models/, data/, knowledge_base/
│   ├── src/test/java/com/krishiai/backend/  # ApiCompatibilityTest, SecurityAndMarketplaceTest, TomcatMultipartReproTest
│   ├── .env.example                         # Environment template
│   ├── Dockerfile                           # Multi-stage JDK 21 -> JRE 21 image
│   └── run.bat                              # Windows launcher
├── frontend/                                # React 18 + Vite 5.4 Web Application (Port 5173)
│   ├── vite.config.js                       # Proxies /api -> http://localhost:8080
│   ├── .env.sample                          # Frontend environment template
│   └── src/                                 # Pages, Mains, Components, Context & Lib
├── reference/                               # Project report draft & outline
├── KRISHI-AI-SpringBoot-Documentation.md    # Detailed API, Algorithm & Deployment Reference
└── README.md
```

### Run Locally

```powershell
# 1. Configure & start Spring Boot Backend (port 8080 · Swagger UI at /docs)
cd springboot_backend
copy .env.example .env
mvn spring-boot:run        # or .\run.bat on Windows

# 2. Configure & start React Frontend (port 5173 · proxies /api -> http://localhost:8080)
cd ..\frontend
copy .env.sample .env
npm install
npm run dev
```

### Run Production Container (Docker)

```bash
cd springboot_backend
docker build -t krishi-ai-backend .
docker run -p 8080:8080 --env-file .env -e SPRING_PROFILES_ACTIVE=prod krishi-ai-backend
```

### Run Automated Tests

```powershell
# Backend (13 tests: JUnit 5 + MockMvc + Embedded Tomcat)
cd springboot_backend
mvn test

# Frontend (19 unit tests + Vite production build)
cd ..\frontend
node --test src/lib/authFlow.test.js src/mains/farm/geometry.test.js src/mains/irrigation/irrigation.test.js src/mains/soil/soilCropPlanner.test.js src/mains/tools/npkMath.test.js
npm run build
```

---

For complete REST endpoint schemas, environment variables, and algorithm mechanics, see [KRISHI-AI-SpringBoot-Documentation.md](KRISHI-AI-SpringBoot-Documentation.md), [springboot_backend/README.md](springboot_backend/README.md), and [reference/Krishi-AI-Project-Report-Draft.txt](reference/Krishi-AI-Project-Report-Draft.txt).
