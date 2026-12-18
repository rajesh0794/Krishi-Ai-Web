<div align="center">

<h1>🌾 KRISHI-AI</h1>

<h3><i>Empowering Agriculture!</i></h3>

<p>
A unified smart-agriculture web platform that puts crop, soil, disease, market and irrigation intelligence<br/>
into every farmer's browser — backed by 40+ AI-driven REST endpoints.
</p>

<p>
  <img src="https://img.shields.io/badge/React-18-61DAFB?style=for-the-badge&logo=react&logoColor=white" alt="React"/>
  <img src="https://img.shields.io/badge/Vite-5-646CFF?style=for-the-badge&logo=vite&logoColor=white" alt="Vite"/>
  <img src="https://img.shields.io/badge/Node.js-Express-339933?style=for-the-badge&logo=nodedotjs&logoColor=white" alt="Node"/>
  <img src="https://img.shields.io/badge/FastAPI-AI%20Service-009688?style=for-the-badge&logo=fastapi&logoColor=white" alt="FastAPI"/>
  <img src="https://img.shields.io/badge/PostgreSQL-14-4169E1?style=for-the-badge&logo=postgresql&logoColor=white" alt="PostgreSQL"/>
  <img src="https://img.shields.io/badge/Firebase-Firestore-FFCA28?style=for-the-badge&logo=firebase&logoColor=black" alt="Firebase"/>
  <img src="https://img.shields.io/badge/License-MIT-2E7D32?style=for-the-badge" alt="MIT"/>
</p>

<p>
  <b>40+</b> REST Endpoints &nbsp;·&nbsp; <b>7</b> Trained Models &nbsp;·&nbsp; <b>4</b> LLM Providers &nbsp;·&nbsp; <b>RAG</b> Chatbot
</p>

</div>

---

## 📑 Table of Contents

| # | Section |
|---|---------|
| 0 | [Problem Statement](#0--problem-statement) |
| 1 | [Our Solution](#1--our-solution) |
| 2 | [Key Features](#2--key-features) |
| 3 | [Technology Stack](#3--technology-stack) |
| 4 | [System Architecture](#4--system-architecture) |
| 5 | [How It Works](#5--how-it-works) |
| 6 | [Security & Governance](#6--security--governance) |
| 7 | [Project Structure](#7--project-structure) |

---

## 0 · Problem Statement

> Over **60%** of India's population depends on agriculture — yet the tools to farm *smartly* haven't reached the field.

| 🚨 Challenge | 💥 Impact on the Farmer |
|---|---|
| **Late disease detection** | Outbreaks go unnoticed until yield is already lost; rare or early-stage diseases need an expert. |
| **Generic advice** | Fertilizer and harvest calendars ignore local soil and climate conditions. |
| **Inefficient water use** | Poor irrigation planning leads to crop failure and wasted resources. |
| **Price blindness** | No timely, structured view of fluctuating Mandi rates. |
| **Information gap** | Research rarely reaches the field; schemes and subsidies are hard to understand. |
| **Fragmented tools** | One app for weather, another for news, a field visit for diagnosis — slow and costly. |
| **Wildlife intrusion** | Birds, monkeys and wild boar destroy crops worth crores every year, with no low-cost automated deterrent. |

Traditional advisory — extension-officer visits, printed soil reports, manual disease inspection — is **slow, non-personalised, and largely unavailable to small and marginal farmers in remote areas.**

---

## 1 · Our Solution

**Krishi-AI** is a single, browser-based platform that turns raw farm data — soil values, leaf photos, crop choices — into **actionable, personalised recommendations in seconds.**

```text
   Soil values / Leaf photo / Question
                  │
                  ▼
   ┌────────────────────────────────────┐
   │  ML models  +  CNNs  +  LLM + RAG  │
   └────────────────────────────────────┘
                  │
                  ▼
   Crop · Disease · Fertilizer · Irrigation · Price · Advice
```

| Pillar | What it delivers |
|---|---|
| 🧠 **Hybrid AI** | Random Forest / SVC / XGBoost for tabular data, CNNs for images, LLMs + RAG for conversation. |
| 🛡️ **Graceful degradation** | Rule-based fallback engines keep every feature working even when a model, database or network is unavailable. |
| 🧩 **Modular by design** | Independent frontend, API gateway and AI service — easy to extend with new crops, languages or sensors. |
| 🌐 **Zero-install access** | Works from any browser; no special hardware required. |
| 🔓 **Open & extensible** | MIT-licensed, community-friendly architecture. |

---

## 2 · Key Features

### 🌱 Crop & Farm Management
- **Crop Recommendation** — ML prediction from N, P, K, pH and climate inputs, with confidence score and alternatives
- **Crop Rotation** — rotation advice plus a generated **3-year rotation plan**
- **Crop Identification** — identify a crop from an image and chat for farming advice
- **Crop History** — save, view and delete past predictions

### 🍃 Disease & Plant Health
- **CNN Disease Detection** with severity, treatment and prevention guidance
- **Downloadable PDF disease reports** and per-user disease history
- **Specialised detectors** for paddy and sugarcane, plus seed-quality prediction
- **Plant Doctor chatbot** for follow-up questions

### 🧪 Soil & Fertilizer
- **Soil quality & health analysis** (N, P, K, pH, EC, OC)
- **OCR of soil-test report PDFs**, soil image analysis and *Soil Vision* chat
- **ML + rule-engine fertilizer recommendation**
- **Soil-testing lab finder** using location services

### 💧 Water & Market
- **Irrigation prediction** from soil, crop and climate parameters
- **Market price overview and commodity forecasting**

### 🤖 AI Assistant
- **RAG-powered chatbot** grounded in a curated agricultural knowledge base
- **Multi-provider LLM insights** — Gemini, Groq, OpenRouter and OpenAI
- Rate-limited for fair use (20 requests/min)

### 🏪 Nursery & Marketplace
- Nursery registration, plant search, orders, inventory and dashboard
- Equipment rental and shop modules

### 🔐 Platform
- Email/password, OTP verification and **Google OAuth** sign-in
- **Role-based access** for Farmer, Nursery Owner and Admin, with an admin analytics dashboard
- Responsive UI with charts, maps, notifications and a translate widget
- Extras: mushroom edibility classifier, EE-shop finder

### 📊 Reported Model Performance

| Model | Accuracy | Dataset |
|---|:---:|---|
| Crop Recommendation | **99.1%** | 2,200 samples |
| Plant Disease Detection | **96.4%** | 87,000 images |
| Paddy Disease Detection | **94.8%** | 15,000 images |
| Fertilizer Recommendation | **97.2%** | 1,500 samples |
| Soil Quality Prediction | **93.5%** | 3,000 samples |
| Seed Quality Prediction | **95.1%** | 5,000 images |
| Irrigation Prediction | **94.0%** | 2,000 samples |

> Figures are the project's reported results on its own train/test splits; independent evaluation on field data is part of future work.

---

## 3 · Technology Stack

### 🎨 Frontend
![React](https://img.shields.io/badge/React_18-61DAFB?style=flat-square&logo=react&logoColor=black)
![Vite](https://img.shields.io/badge/Vite_5-646CFF?style=flat-square&logo=vite&logoColor=white)
![Tailwind](https://img.shields.io/badge/Tailwind_CSS_3-06B6D4?style=flat-square&logo=tailwindcss&logoColor=white)
![MUI](https://img.shields.io/badge/MUI_6-007FFF?style=flat-square&logo=mui&logoColor=white)
![Chart.js](https://img.shields.io/badge/Chart.js-FF6384?style=flat-square&logo=chartdotjs&logoColor=white)
![Leaflet](https://img.shields.io/badge/Leaflet-199900?style=flat-square&logo=leaflet&logoColor=white)
![Axios](https://img.shields.io/badge/Axios-5A29E4?style=flat-square&logo=axios&logoColor=white)

React Router 6 · Framer Motion · GSAP · Three.js · Mapbox GL · jsPDF · Firebase Auth

### ⚙️ Backend (API Gateway)
![Node.js](https://img.shields.io/badge/Node.js-339933?style=flat-square&logo=nodedotjs&logoColor=white)
![Express](https://img.shields.io/badge/Express_4-000000?style=flat-square&logo=express&logoColor=white)
![JWT](https://img.shields.io/badge/JWT-000000?style=flat-square&logo=jsonwebtokens&logoColor=white)
![Passport](https://img.shields.io/badge/Passport.js-34E27A?style=flat-square&logo=passport&logoColor=black)
![Sequelize](https://img.shields.io/badge/Sequelize-52B0E7?style=flat-square&logo=sequelize&logoColor=white)

bcryptjs · Firebase Admin SDK · node-cron · nodemailer

### 🧠 AI / ML Service
![FastAPI](https://img.shields.io/badge/FastAPI-009688?style=flat-square&logo=fastapi&logoColor=white)
![scikit-learn](https://img.shields.io/badge/scikit--learn-F7931E?style=flat-square&logo=scikitlearn&logoColor=white)
![TensorFlow](https://img.shields.io/badge/TensorFlow-FF6F00?style=flat-square&logo=tensorflow&logoColor=white)
![XGBoost](https://img.shields.io/badge/XGBoost-189FDD?style=flat-square)
![Pandas](https://img.shields.io/badge/Pandas-150458?style=flat-square&logo=pandas&logoColor=white)

NumPy · joblib · imbalanced-learn (SMOTE) · Pydantic · Uvicorn

### 🗄️ Data
| Store | Used for |
|---|---|
| **PostgreSQL 14** (Sequelize) | Users, auth, admin, crop history |
| **Firebase Firestore** | Nursery and task data |
| **File / in-memory fallback** | ML services when no database is reachable |

### 🔌 External APIs & AI Providers
![Gemini](https://img.shields.io/badge/Google_Gemini-4285F4?style=flat-square&logo=googlegemini&logoColor=white)
![Groq](https://img.shields.io/badge/Groq-F55036?style=flat-square)
![OpenRouter](https://img.shields.io/badge/OpenRouter-6467F2?style=flat-square)
![OpenAI](https://img.shields.io/badge/OpenAI-412991?style=flat-square&logo=openai&logoColor=white)
![OpenWeather](https://img.shields.io/badge/OpenWeather-EB6E4B?style=flat-square)

### ☁️ Deployment & Tooling
![Docker](https://img.shields.io/badge/Docker-2496ED?style=flat-square&logo=docker&logoColor=white)
![Vercel](https://img.shields.io/badge/Vercel-000000?style=flat-square&logo=vercel&logoColor=white)
![Render](https://img.shields.io/badge/Render-46E3B7?style=flat-square&logo=render&logoColor=black)
![Railway](https://img.shields.io/badge/Railway-0B0D0E?style=flat-square&logo=railway&logoColor=white)
![Git](https://img.shields.io/badge/Git-F05032?style=flat-square&logo=git&logoColor=white)
![Postman](https://img.shields.io/badge/Postman-FF6C37?style=flat-square&logo=postman&logoColor=white)

---

## 4 · System Architecture

Krishi-AI follows a **three-tier client–server architecture** with a dedicated AI service.

```mermaid
flowchart TD
    U["👨‍🌾 Farmer · Nursery Owner · Admin"] --> FE

    subgraph FE_LAYER["Presentation Tier"]
      FE["⚛️ React 18 + Vite<br/>Tailwind · MUI · Chart.js"]
    end

    subgraph BE_LAYER["Application Tier"]
      BE["🟢 Node.js + Express<br/>JWT · Passport · Sequelize<br/>Auth · User · Admin · Crop · Nursery · Rent · Shop"]
    end

    subgraph AI_LAYER["AI Tier"]
      AI["🐍 FastAPI AI Service<br/>Crop · Rotation · Price · Disease<br/>Soil · Chatbot · Irrigation · Mushroom"]
      ML["🧠 Models<br/>.pkl (sklearn / XGBoost) · .h5 (Keras CNN)"]
      RAG["📚 RAG Knowledge Base"]
    end

    subgraph DATA["Data & External Services"]
      PG[("🐘 PostgreSQL")]
      FS[("🔥 Firestore")]
      LLM["✨ Gemini · Groq<br/>OpenRouter · OpenAI"]
    end

    FE -- "REST / Axios" --> BE
    FE -- "REST / Axios" --> AI
    BE --> PG
    BE --> FS
    AI --> ML
    AI --> RAG
    AI --> LLM
```

### Design Principles

| Principle | Implementation |
|---|---|
| **Loose coupling** | Frontend, API gateway and AI service are independently deployable. |
| **Consistent modules** | FastAPI: `router` → `schemas` → `service`. Express: `routes` → `controller` → `service` (MVC). |
| **Lazy model loading** | Models load on first use via `services/ml_models.py`, cutting startup latency. |
| **Fail-safe by default** | The backend starts even without PostgreSQL; rule engines replace missing models. |

### Deployment Topology

```text
 Frontend (Vercel) ──► Backend (Render / Railway) ──► AI Service (Uvicorn)
        │                        │                          │
        └────────────────────────┴──────────────────────────┘
                 PostgreSQL (managed)  +  Firebase
                 Docker Compose for the full stack
```

---

## 5 · How It Works

### 🔬 Disease Detection Pipeline

```text
 Upload Image ─► Validate (type, ≤10 MB) ─► Load CNN ─► Resize 224/256 & normalise
      ─► Predict ─► Classify ─► Symptoms · Severity · Treatment · Prevention · PDF report
```

### 🌾 Crop Recommendation Pipeline

```text
 Enter soil & climate values ─► Validate ─► Select model (RF / SVC) ─► Predict
      ─► Confidence + alternatives ─► AI insight (optional) ─► Result + saved history
```

### 💬 RAG Chatbot Pipeline

```text
 Farmer question ─► Retrieve from knowledge base ─► LLM (Gemini / Groq / OpenRouter / OpenAI)
      ─► Grounded answer  (rate-limited: 20 req/min)
```

### 🔑 Authentication Flow

```mermaid
sequenceDiagram
    participant U as User
    participant F as Frontend
    participant B as Backend
    participant D as Database
    U->>F: Sign up
    F->>B: POST /api/auth/signup
    B->>D: Create user (bcrypt hash)
    B-->>U: Verification email / OTP
    U->>F: Sign in
    F->>B: POST /api/auth/signin
    B-->>F: JWT token
    F->>B: Protected request + JWT
    B-->>F: Authorised response
```

### 🚀 Quick Start

**Prerequisites:** Node.js ≥ 18 · Python ≥ 3.10 · PostgreSQL ≥ 14

```bash
# 1 — Backend
cd backend
npm install
cp .env-sample .env          # fill in your environment variables
node server.js

# 2 — Frontend
cd frontend
npm install
cp .env.sample .env
npm run dev

# 3 — AI Service
cd krishi-ai-api
python -m venv venv
venv\Scripts\activate         # Windows  (Linux/macOS: source venv/bin/activate)
pip install -r requirements.txt
uvicorn main:app --reload
```

**Or run everything with Docker:**

```bash
docker-compose up --build
```

📖 Interactive AI API docs: `/docs` (Swagger) · `/redoc`

### 🔗 API Highlights

| Area | Endpoint | Purpose |
|---|---|---|
| Auth | `POST /api/auth/signup` · `/signin` | Register and log in |
| Crop | `POST /api/croprecommendation/predict` | Recommend a crop |
| Crop | `POST /api/croprotationplan/generate` | 3-year rotation plan |
| Disease | `POST /api/disease-detection` | Detect disease from an image |
| Disease | `GET /api/disease-report/pdf` | Download a disease report |
| Soil | `POST /api/soil/quality` · `/api/soil-test/ocr` | Soil grade and report OCR |
| Fertilizer | `POST /api/fertilizer-recommendation` | Fertilizer advice |
| Water | `POST /api/irrigation/predict` | Irrigation prediction |
| Market | `POST /api/priceprediction/overview` | Price overview |
| Assistant | `POST /api/chatbot` | RAG chatbot |
| Nursery | `GET /api/nursery/plants/search` | Search plants |

### 🧪 Verified Behaviour

| ID | Scenario | Expected |
|---|---|---|
| TC01 | Valid crop-recommendation input | Predicted crop returned |
| TC02 | Missing input | `422` validation error |
| TC04 | Invalid disease-detection file | `400` error |
| TC08 | Chatbot rate limit exceeded | `429` error |
| TC12 | Protected route without token | `401` error |

---

## 6 · Security & Governance

| Layer | Safeguard |
|---|---|
| 🔐 **Authentication** | bcrypt password hashing · JWT issuance and verification · Google OAuth 2.0 via Passport.js · OTP/email verification |
| 🛂 **Authorization** | Role-based access control (**farmer**, **nursery**, **admin**) on the backend; protected routes on the frontend |
| 🧾 **Input validation** | Pydantic schemas on the AI service · Express validation on the backend |
| 📁 **Upload safety** | File-type checks and a 10 MB image-size limit |
| 🚦 **Abuse control** | Chatbot rate limiting (20 requests/min) |
| 🌍 **Network policy** | CORS restricted to allowed origins |
| 🗝️ **Secrets** | Environment variables only — never hard-coded; Firebase Admin via service-account credentials |
| 🧹 **Account hygiene** | Scheduled cleanup job removes unverified users |
| 📜 **Privacy** | Privacy policy, terms & conditions and cookie policy pages |
| ♻️ **Resilience & recovery** | Git for source · PostgreSQL and Firestore for persistent data · Docker for reproducible environments |

### Governance
- 📄 **License:** MIT
- 🧭 **Advisory use:** AI outputs are decision-support recommendations, not a substitute for a qualified agronomist or a certified lab test.
- 🔁 **Transparency:** Model accuracy is exposed through the API (`GET /api/croprecommendation/accuracy`), and every AI feature has a documented rule-based fallback.

---

<div align="center">

**🌾 Built for the farmers of India — the ultimate beneficiaries of this work. 🌾**

<sub>MIT License · Contact: krishiai.project@gmail.com</sub>

</div>
