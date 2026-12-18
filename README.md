# Krishi-AI (Smart Agriculture Intelligence Platform)

> A governed, scalable, role-isolated and **hybrid AI-driven** smart agriculture platform that replaces fragmented advisory and delayed lab reports with a unified browser-based ecosystem—from soil diagnostics and disease vision to mandi price forecasting and nursery commerce. Built with a **three-tier decoupled architecture** backed by **deterministic rule-based fallbacks**, **Redis caching**, and a containerized dev stack.

![Endpoints](https://img.shields.io/badge/REST_Endpoints-40%2B-2D6A4F)
![Models](https://img.shields.io/badge/Trained_Models-7-1B4332)
![Accuracy](https://img.shields.io/badge/Crop_Accuracy-99.1%25-40916C)
![Dataset](https://img.shields.io/badge/Disease_Dataset-87k_Images-52B788)
![React](https://img.shields.io/badge/React-18-61DAFB)
![Node.js](https://img.shields.io/badge/Node.js-Express-339933)
![FastAPI](https://img.shields.io/badge/Python-FastAPI-009688)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-Firestore-336791)
![Redis](https://img.shields.io/badge/Redis-Cache-DC382D)
![Docker](https://img.shields.io/badge/Docker-Compose-2496ED)
![License](https://img.shields.io/badge/License-MIT-lightgrey)

## Table of Contents
0. [Problem Statement](#0-problem-statement)
1. [Our Solution](#1-our-solution)
2. [Key Features](#2-key-features)
3. [Technology Stack](#3-technology-stack)
4. [System Architecture](#4-system-architecture)
5. [How It Works](#5-how-it-works)
6. [Security & Governance](#6-security--governance)
7. [Project Structure](#7-project-structure)

---

## 0. Problem Statement

Over **60%+ of India depends on agriculture**, yet field-level farming still relies on manual visits, delayed lab reports, and disconnected tools. This causes:

- **Late disease detection:** infections are spotted only after severe spread, leading to massive yield loss.
- **Generic advisory:** blanket fertilizer and irrigation schedules ignore hyper-local soil health and climate.
- **Mandi price blindness:** fluctuating market rates are hard to track, forcing distress sales.
- **Inefficient water use:** guesswork irrigation leads to crop stress and groundwater wastage.
- **Fragmented ecosystem:** farmers juggle separate apps for weather, news, nurseries, and expert diagnosis.
- **Knowledge & reliability gap:** research rarely reaches the field, and standard AI apps fail when models or networks stall.

---

## 1. Our Solution

**Krishi-AI** is a unified, browser-accessible smart agriculture platform that turns raw farm data into actionable decisions in seconds:

| Problem | How Krishi-AI solves it |
|---|---|
| Late disease detection | **Instant CNN Vision Diagnosis** from a leaf photo with severity scoring, treatment, prevention, and downloadable PDF reports |
| Generic advisory | **Precision Agronomy** powered by Random Forest, SVC, and XGBoost using actual soil N, P, K, pH, and climate metrics |
| Delayed lab reports | **Automated Soil Report OCR** extracts metrics directly from PDF soil tests alongside a nearby soil-lab finder |
| Mandi price blindness | **Market Price Intelligence** providing real-time commodity overviews and ML-driven price forecasting |
| Fragmented tools | **All-in-One Hub** combining crop planning, nursery marketplace, equipment rentals, and a **24/7 RAG AI Assistant** |
| Model / network fragility | **Rule-Based Fallback Engine** behind every AI feature so the platform never hits a dead end |

---

## 2. Key Features

- **4 role-isolated workspaces:** `FARMER`, `NURSERY`, `ADMIN`, `GUEST`
- **7 trained AI/ML models** covering tabular predictions and computer vision:
  - **Crop Recommendation** (`99.1%` accuracy · 2,200 samples)
  - **Fertilizer Recommendation** (`97.2%` accuracy · 1,500 samples)
  - **Plant Disease Detection** (`96.4%` accuracy · 87,000 images)
  - **Seed Quality Classification** (`95.1%` accuracy · 5,000 images)
  - **Paddy Disease Detection** (`94.8%` accuracy · 15,000 images)
  - **Irrigation Prediction** (`94.0%` accuracy · 2,000 samples)
  - **Soil Quality Analysis** (`93.5%` accuracy · 3,000 samples)
- **Crop lifecycle suite:** recommendation, rotation planner, 3-year crop plan, image identification, and personal history
- **Soil & fertilizer suite:** soil health scoring, PDF soil-report OCR, Soil Vision chat, NPK advisory, and lab locator
- **Specialized vision diagnostics:** multi-crop disease, paddy & sugarcane classifiers, seed quality, and mushroom edibility
- **24/7 RAG-powered AI chatbots:** Platform Assistant, Plant Doctor, and Crop Chat grounded in a curated knowledge base via Gemini, Groq, OpenRouter, and OpenAI
- **Nursery & equipment ecosystem:** plant search, inventory management, order tracking, and peer-to-peer tool rentals
- **Redis caching** for fast market, catalog, and dashboard reads
- **Authentication & security:** Email/Password (`bcrypt`), Google OAuth 2.0, JWT sessions, and 20 req/min chatbot rate limiting
- **Docker Compose full stack:** containerized deployment alongside Vercel and Render/Railway support

---

## 3. Technology Stack

| Layer | Technology |
|---|---|
| **Frontend** | React 18, Vite, Tailwind CSS, Material UI (MUI), Chart.js |
| **Backend Gateway** | Node.js, Express, Sequelize ORM, Passport.js |
| **AI / ML Service** | Python, FastAPI, Uvicorn, Pydantic |
| **ML & Deep Learning** | TensorFlow / Keras (CNNs), scikit-learn, XGBoost |
| **LLMs & RAG** | Google Gemini, Groq, OpenRouter, OpenAI, Curated Agronomy Knowledge Base |
| **Database** | PostgreSQL (managed), Firebase Firestore |
| **Maps & Weather** | Leaflet, OpenWeather API |
| **Security** | Firebase Authentication, JWT, bcrypt, CORS allowlists, Rate Limiting |
| **Caching** | Redis |
| **Containers & Hosting** | Docker, Docker Compose, Vercel (Frontend), Render / Railway (Backend & AI) |

---

## 4. System Architecture

```mermaid
flowchart TB
    UI["React 18 + Vite (Vercel)
Tailwind CSS · Material UI · Chart.js · Leaflet"]
    API["Node.js + Express REST Gateway (Render / Railway)
Passport.js · JWT · RBAC"]
    AUTH["Auth & User Management
Firebase Auth · Google OAuth · bcrypt"]
    BIZ["Core Business Modules
Nursery · Marketplace · Rentals · Crop & Disease History"]
    AI["FastAPI AI Microservice (Python / Uvicorn)
Pydantic Validation · Lazy Model Loader"]
    TAB["Tabular ML Engine
Random Forest · SVC · XGBoost"]
    CNN["Computer Vision Engine
TensorFlow / Keras CNNs · PDF OCR"]
    RAG["RAG & Multi-LLM Router
Gemini · Groq · OpenRouter · OpenAI"]
    FALLBACK["Rule-Based Fallback Engine
Zero-Dead-End Deterministic Advisory"]
    REDIS[("Redis
Cache")]
    DB[("PostgreSQL & Firebase Firestore
Users · Crops · Reports · Orders")]

    UI -->|"HTTPS / JSON (Axios + JWT)"| API
    API --> AUTH
    API --> BIZ
    API -->|"Internal REST"| AI
    API --> REDIS
    AUTH --> DB
    BIZ --> DB
    AI --> TAB
    AI --> CNN
    AI --> RAG
    TAB -.->|"Fallback"| FALLBACK
    CNN -.->|"Fallback"| FALLBACK
    RAG -.->|"Fallback"| FALLBACK
```

**Components**

| Component | Responsibility |
|---|---|
| **Frontend Client** | Responsive React SPA delivering role-based dashboards, interactive charts, and maps |
| **Auth & RBAC** | Email/Google login, JWT token issuance, and role guards (`FARMER`, `NURSERY`, `ADMIN`) |
| **Core Business Modules** | Nursery inventory, orders, equipment rentals, marketplace, and farmer history |
| **FastAPI AI Service** | Consolidates 40+ ML endpoints using a modular `router.py` -> `schemas.py` -> `service.py` pattern |
| **Tabular & Vision Engines** | Lazy-loaded ML/CNN models (`services/ml_models.py`) for crop, soil, disease, and price inference |
| **RAG & LLM Router** | Retrieves relevant passages from the agronomy knowledge base before generating grounded answers |
| **Fallback Engine** | Ensures accurate rule-based recommendations even if a trained model file is unavailable |
| **Redis & Databases** | Redis caches hot reads; PostgreSQL and Firestore persist relational and document records |

---

## 5. How It Works

### 5.1 Authentication & Role Routing

1. **Sign-in:** Users authenticate via Email/Password or Google OAuth (`POST /api/auth/signup`, `POST /api/auth/signin`).
2. **Token issuance:** The Node.js gateway validates credentials (`bcrypt` / Firebase Auth) and issues a signed **JWT**.
3. **Portal routing:** The React client routes users to their role workspace (`FARMER`, `NURSERY`, `ADMIN`, or `GUEST`), while backend middleware enforces role permissions on protected routes.

### 5.2 Disease Detection & Crop Intelligence Flow

```mermaid
sequenceDiagram
    participant F as Farmer (UI)
    participant G as Node.js Gateway
    participant A as FastAPI AI Service
    participant M as CNN / ML Model
    participant R as Rule-Based Fallback

    F->>G: Upload leaf photo (≤10MB) or soil N,P,K,pH
    G->>A: Forward validated REST request
    A->>M: Lazy-load model & run inference
    alt Model Available
        M-->>A: Prediction + confidence score
    else Model Unavailable
        A->>R: Execute deterministic agronomy rules
        R-->>A: Fallback recommendation
    end
    A-->>G: Structured diagnosis, treatment & PDF report
    G-->>F: Render actionable result & save to history
```

| Pipeline | Execution Flow |
|---|---|
| **Disease Vision** | `Upload Image` -> `Validate (MIME, ≤10MB)` -> `Resize (224/256)` -> `CNN Inference` -> `Severity + Treatment + PDF` |
| **Crop & Soil** | `Soil Params / PDF OCR` -> `RF / SVC / XGBoost` -> `Primary Crop + Confidence + Alternatives + 3-Year Plan` |
| **RAG Chatbot** | `Farmer Query` -> `Rate Limit (20/min)` -> `Knowledge Base Retrieval` -> `LLM Generation` -> `Grounded Answer` |
| **Nursery Orders** | `Browse Plants` -> `Place Order` -> `Sequelize / PostgreSQL Persistence` -> `Nursery Dashboard Fulfillment` |

### 5.3 Running the Full Stack with Docker Compose

```bash
docker compose up -d   # Frontend, Node.js Gateway, FastAPI AI Service, PostgreSQL & Redis
```

---

## 6. Security & Governance

- **Authentication:** `bcrypt` password hashing, signed JWT tokens, and Google OAuth 2.0 via Passport.js / Firebase Auth.
- **RBAC:** Server-side role enforcement across `FARMER`, `NURSERY`, and `ADMIN` routes.
- **Input & Upload Validation:** Strict Pydantic schemas (FastAPI) and Express validation with a **10 MB ceiling** on uploaded images.
- **Abuse & Rate Control:** Chatbot endpoints protected by a **20 requests/minute** rate limiter and strict CORS origin allowlists.
- **Secret Hygiene:** All API keys (Gemini, Groq, OpenRouter, OpenAI, OpenWeather), database URIs, and Firebase service-account credentials are isolated in environment variables.
- **Governance & License:** Includes Privacy Policy, Terms & Conditions, Cookie Policy, and **MIT License**.
