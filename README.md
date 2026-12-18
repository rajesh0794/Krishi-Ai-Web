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

</div>

## 0 · Problem Statement

> Over **60%** of India's population depends on agriculture, yet farmers lack access to modern tools and real-time advisory.

| 🚨 Challenge | 💥 Impact |
|---|---|
| **Wild animal intrusions** | Destroy crops worth crores every year with no automated deterrent. |
| **Inefficient water usage** | Leads to crop failure and resource wastage. |
| **Undetected disease outbreaks** | Detected only when it is too late, causing massive yield loss. |
| **No real-time data** | Farmers have no real-time data on soil health, weather, or market prices. |
| **Knowledge gap** | A large gap between agricultural research and the farmer at the field level. |

**Existing system** — traditional agricultural advice relies on:
- Manual field visits and extension officers.
- Printed government advisories and printed soil test reports.
- Generic fertilizer/harvest calendars that do not account for local soil and climate conditions.
- Unstructured market price information.
- Manual detection of plant diseases, which is slow and error-prone.

These approaches are slow, not personalized, not data-driven, and often unavailable to small and marginal farmers in remote areas.

---

## 1 · Our Solution

The proposed **Krishi-AI** system provides:

- A centralized, web-based platform accessible from any browser.
- AI-powered crop, fertilizer, soil, and disease recommendations.
- Image-based automatic disease detection using CNN models.
- Machine learning-based crop recommendation using Random Forest and SVC.
- Rule-based fallback engines when ML models are unavailable, ensuring the system is always functional.
- AI insight generation using Gemini/Groq/OpenRouter for enhanced recommendations.
- Market price overview and commodity forecasting.
- Irrigation prediction based on soil, crop, and climate parameters.
- Nursery management with plant search, order, and inventory.
- A RAG-powered chatbot assistant with a curated knowledge base.

### 🎯 Objectives

1. To build a full-stack web application for smart agriculture.
2. To implement AI/ML models for crop, soil, disease, fertilizer, and price prediction.
3. To provide an image-based plant disease detection system.
4. To build a RAG-powered AI assistant for farmers.
5. To implement market price forecasting for agricultural commodities.
6. To support nursery management and plant ordering.
7. To provide secure authentication and role-based access.
8. To design a modular, scalable, and maintainable architecture.
9. To ensure graceful fallback when ML models are unavailable.
10. To deliver a responsive, farmer-friendly user interface.

### ✨ Benefits

- End-to-end ecosystem for farmers in a single platform.
- Data-driven decision making improves crop yield and reduces waste.
- Automated disease detection enables early intervention.
- Personalized recommendations based on actual soil data.
- Low-cost and accessible from any browser.
- Open-source and community-driven architecture.
- Modular design allows easy extension.
- Graceful fallback ensures the platform always works, even without models.

---

## 2 · Key Features

### 🌱 Crop Recommendation & Rotation
- Crop recommendation and crop rotation planning
- 3-year rotation plan generation
- Crop identification from an image, with crop farming chat
- Crop history management

### 🍃 Disease Detection
- Disease detection, severity assessment, treatment, prevention, and reports
- Paddy and sugarcane disease detection
- Seed quality prediction

### 🧪 Soil & Fertilizer
- Soil health analysis, soil test input, and fertilizer recommendations
- OCR of soil report PDFs, soil image analysis, and Soil Vision chat
- Location-based services (soil testing centers, EE shops)

### 💧 Water & Market
- Irrigation management and water management
- Market price overview and commodity forecasting

### 🤖 AI Chatbots
- Platform assistant, plant doctor, crop chat, and soil vision
- Mushroom edibility classification

### 🏪 Nursery Management
- Search, orders, inventory, and dashboard

### 🔐 Accounts
- User authentication, profile, and crop history management
- Web-based farmer portal with dashboard and AI tools

### 📊 Model Accuracy

| Model | Accuracy | Dataset Size |
|---|:---:|---|
| Crop Recommendation | **99.1%** | 2,200 samples |
| Plant Disease Detection | **96.4%** | 87,000 images |
| Paddy Disease Detection | **94.8%** | 15,000 images |
| Fertilizer Recommendation | **97.2%** | 1,500 samples |
| Soil Quality Prediction | **93.5%** | 3,000 samples |
| Seed Quality Prediction | **95.1%** | 5,000 images |
| Irrigation Prediction | **94.0%** | 2,000 samples |

### 🆚 Comparison with Existing System

| Aspect | Traditional System | Krishi-AI |
|---|---|---|
| Crop advice | Manual, generic | AI, personalized |
| Disease detection | Manual inspection | Automated CNN detection |
| Soil analysis | Lab reports only | Digital + OCR + analysis |
| Market price | Not timely | Real-time forecast |
| Assistant | None | 24/7 AI chatbot |
| Accessibility | Limited | Web-based, any browser |

---

## 3 · Technology Stack

### Programming Languages
- JavaScript (Node.js backend)
- JavaScript / JSX (React frontend)
- Python (FastAPI AI service, ML models)
- SQL (PostgreSQL queries)

### Frontend Technologies
- React 18
- Vite 5
- Tailwind CSS 3
- Material UI (MUI) 6
- Chart.js / react-chartjs-2
- Leaflet / react-leaflet / mapbox-gl
- Framer Motion, GSAP, Three.js
- React Router 6
- Axios
- Firebase (Auth)
- jsPDF (PDF generation)
- react-toastify, react-modal, tsparticles

### Backend Technologies
- Node.js
- Express 4
- JSON Web Token (JWT)
- Passport.js + Google OAuth2
- bcryptjs (password hashing)
- Sequelize (ORM for PostgreSQL)
- Firebase Admin SDK
- node-cron (scheduled jobs)
- nodemailer (email)

### Database
- PostgreSQL 14 (via Sequelize) — user, auth, admin, crop history.
- Firebase Firestore (via Firebase Admin SDK) — nursery, tasks.
- In-memory / file-based fallback for ML services.

### AI/ML Technologies
- scikit-learn (Random Forest, SVC, Decision Tree)
- XGBoost (gradient boosting)
- TensorFlow / Keras (CNN models)
- joblib (model serialization)
- imbalanced-learn (SMOTE)
- Pandas, NumPy (data processing)
- Optuna / custom training scripts

### Cloud Services
- Firebase (Authentication, Firestore, Admin SDK)
- Vercel (frontend hosting)
- Render / Railway (backend hosting)
- Docker (containerization)

### APIs & SDKs
- Google Generative AI (Gemini)
- Groq API
- OpenRouter API
- OpenAI API
- Firebase SDK
- OpenWeather API (weather feature)

---

## 4 · System Architecture

Krishi-AI follows a three-tier client-server architecture:

```text
    ┌──────────────────────────────────────────────┐
    │              FRONTEND (React)                │
    │  React 18 + Vite + Tailwind + MUI + Chart.js │
    └───────────────┬──────────────────────────────┘
                    │  HTTP / REST (Axios)
    ┌───────────────▼──────────────────────────────┐
    │              BACKEND (Node.js)               │
    │  Express + JWT + Passport + Sequelize        │
    │  Auth | User | Admin | Crop | Nursery |      │
    │  Rent | Shop | Tools                         │
    └───────────────┬──────────────────────────────┘
                    │  HTTP / REST
    ┌───────────────▼──────────────────────────────┐
    │            AI SERVICE (FastAPI)              │
    │  CropRecommendation | CropRotation | Prices  │
    │  Disease Platform | Soil Platform | Chatbot  │
    │  Irrigation | Mushroom | Location | Paddy    │
    └───────────────┬──────────────────────────────┘
                    │
    ┌───────────────▼──────────────────────────────┐
    │        DATABASES & EXTERNAL SERVICES         │
    │  PostgreSQL (Sequelize) | Firebase Firestore │
    │  Gemini | Groq | OpenRouter | OpenAI         │
    └──────────────────────────────────────────────┘
```

### High-Level Design (HLD)

The platform is split into independent, loosely coupled modules:

1. **Frontend Application** — React SPA with routing.
2. **Backend API Gateway** — Node.js/Express REST API.
3. **AI/ML Service** — FastAPI consolidating all ML endpoints.
4. **Database Layer** — PostgreSQL + Firebase.
5. **AI Assistants** — Gemini/Groq/OpenRouter/OpenAI clients.
6. **Knowledge Base** — RAG documents for the chatbot.

### Low-Level Design (LLD)

- Each FastAPI module follows a consistent pattern: `router.py` (endpoints) -> `schemas.py` (Pydantic) -> `service.py` (logic).
- Each Node.js module follows MVC: `*.routes.js` -> `*.controller.js` -> `*.service.js`.
- Models are loaded lazily via `services/ml_models.py` getter functions.
- Fallback engines ensure correctness when models are missing.

### AI Architecture

Krishi-AI uses a hybrid AI architecture combining:

- Traditional ML models (Random Forest, SVC, Decision Tree, XGBoost) for tabular predictions (crop, soil, fertilizer, irrigation, rotation).
- Deep learning CNN models (TensorFlow/Keras) for image classification (disease detection, paddy, sugarcane, seed quality).
- LLM-based AI assistants (Gemini, Groq, OpenRouter, OpenAI) for natural language chat and AI insight generation.
- RAG (Retrieval-Augmented Generation) with a curated knowledge base for the chatbot.

### Deployment Architecture

```text
Frontend (Vercel) ---> Backend (Render/Railway) ---> AI Service (Uvicorn)
       |                          |                         |
       +--------------------------+-------------------------+
                         PostgreSQL (managed) + Firebase
                         Docker Compose for full stack
```

---

## 5 · How It Works

### Disease Detection Pipeline

```text
Upload Image -> Validate (type, size) -> Load CNN Model ->
Preprocess (resize 224/256) -> Predict -> Classify Disease ->
Return Prediction + Details (symptoms, impact, action)
```

### Crop Recommendation Pipeline

```text
Input Soil Params -> Choose ML Model (RF/SVC) ->
Predict -> Confidence -> Alternatives -> AI Insight (optional) ->
Return Recommendation
```

### Authentication Flow

```text
User -> Frontend -> Backend (POST /api/auth/signup)
Backend -> DB (create user, hash password)
Backend -> Email (send verification)
User -> Backend (POST /api/auth/signin)
Backend -> JWT (issue token)
Backend -> Frontend (return token)
Frontend -> Protected routes (validate token)
```

### Data Flow

- User input -> Crop/Soil/Disease service -> ML model -> Result -> UI.
- User query -> Chatbot -> RAG retrieval -> LLM -> Response -> UI.
- User order -> Nursery service -> DB -> confirmation -> UI.

### User Manual

1. Visit the Krishi-AI website.
2. Click "Login" in the navigation bar.
3. Select "Don't have an account? Sign Up".
4. Fill in your name, email, and password.
5. Explore AI-powered tools and services: crop prediction, disease detection, soil analysis, fertilizer advice, market prices, chatbot, nursery.

### Installation Guide

**Prerequisites:** Node.js >= 18, Python >= 3.10, PostgreSQL >= 14.

```bash
# Backend
cd backend
npm install
cp .env-sample .env        # Fill in environment variables
node server.js

# Frontend
cd frontend
npm install
cp .env.sample .env
npm run dev

# AI Service
cd krishi-ai-api
python -m venv venv
venv\Scripts\activate       # Windows
pip install -r requirements.txt
uvicorn main:app --reload

# Docker
docker-compose up --build
```

Interactive docs: `/docs` (Swagger), `/redoc`.

---

## 6 · Security & Governance

### Authentication & Authorization
- Password hashing with bcrypt.
- JWT token issuance and verification.
- Role-based access control (farmer, nursery, admin).
- Google OAuth via Passport.js.
- Protected routes on the frontend.

### Data Security
- Environment variables for secrets (never hardcoded).
- CORS configured to restrict origins.
- Input validation via Pydantic and Express validation.
- Firebase Admin SDK with service-account credentials.

### Privacy
- Privacy policy.
- Terms and conditions.
- Cookie policy.
- User data stored securely.

### Backup & Recovery
- Git version control for source code.
- PostgreSQL/Sequelize for persistent data.
- Firebase Firestore for cloud data.
- Docker for reproducible environments.

### Security Testing
- JWT validation on protected routes.
- Password hashing with bcrypt.
- Role-based access control.
- CORS configuration.
- Input validation via Pydantic.

### Governance
- **License:** MIT License
- **Rate limiting:** chatbot endpoints (20 req/min); image size validation (10 MB).
- **Monitoring:** health check endpoint `GET /api/health`, global exception handler for consistent error responses, startup/shutdown lifecycle logs.
---

<div align="center">

**🌾 Built for the farmers of India — the ultimate beneficiaries of this work. 🌾**

<sub>MIT License · Contact: krishiai.project@gmail.com</sub>

</div>
