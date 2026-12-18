<div align="center">

<img src="assets/logo.svg" alt="Krishi-AI — modern agriculture" width="380"/>

<h3><i>Empowering Agriculture!</i></h3>

<p>
A unified smart-agriculture web platform that puts crop, soil, disease, market and irrigation intelligence<br/>
into every farmer's browser.
</p>

**40+** REST endpoints &nbsp;│&nbsp; **7** trained models &nbsp;│&nbsp; **99.1%** crop-recommendation accuracy &nbsp;│&nbsp; **87,000** disease images

</div>

---

## 0 · Problem Statement

> **60%+ of India depends on agriculture — yet the farmer at the field still farms without real-time advice.**

| 🚨 Challenge | 💥 Real Impact |
|---|---|
| **Undetected disease** | Spotted only when it is too late — massive yield loss. |
| **Wild animal intrusions** | Crops worth crores destroyed every year, with no automated deterrent. |
| **Inefficient water use** | Crop failure and resource wastage. |
| **Generic advice** | Fertilizer and irrigation guidance ignores local soil and climate. |
| **Price blindness** | Mandi rates fluctuate and are hard to track. |
| **Fragmented tools** | One app for weather, another for news, a visit to an expert for diagnosis. |
| **Knowledge gap** | Research rarely reaches the farmer at the field level. |

**Existing system** — traditional agricultural advice relies on manual field visits and extension officers, printed advisories and soil test reports, generic fertilizer/harvest calendars, unstructured market prices, and manual plant-disease detection.

Today's advice is **slow, not personalized, not data-driven, and often unavailable to small and marginal farmers in remote areas.**

---

## 1 · Our Solution

**Krishi-AI** is a centralized, web-based platform, accessible from any browser, that turns raw farm data into a decision in seconds.

| 📥 You give | 🧠 Krishi-AI runs | 📤 You get |
|---|---|---|
| Soil values (N, P, K, pH…) | Random Forest / SVC / XGBoost | Crop, fertilizer and irrigation advice |
| A leaf photo | CNN image models | Disease, severity, treatment, prevention, PDF report |
| A question | RAG + Gemini / Groq / OpenRouter / OpenAI | A grounded, 24/7 answer |

### 💡 The idea in theory

Farming decisions depend on three kinds of information, and each needs a different kind of intelligence:

| Kind of information | Example | Technique used |
|---|---|---|
| **Structured numbers** | Soil N, P, K, pH, rainfall | Classical machine learning — Random Forest, SVC, XGBoost |
| **Images** | A diseased leaf, a soil photo | Deep learning — Convolutional Neural Networks (CNN) |
| **Natural language** | "Why are my leaves yellow?" | Large language models with Retrieval-Augmented Generation (RAG) |

Krishi-AI combines all three in one **hybrid AI architecture**, and keeps a **rule-based fallback engine** behind every feature so the platform stays useful even when a model is missing.

### 🎯 Objectives

1. Build a full-stack web application for smart agriculture.
2. Implement AI/ML models for crop, soil, disease, fertilizer and price prediction.
3. Provide image-based plant disease detection.
4. Build a RAG-powered AI assistant for farmers.
5. Implement market price forecasting and nursery management.
6. Provide secure authentication and role-based access.
7. Design a modular, scalable architecture with graceful fallback.
8. Deliver a responsive, farmer-friendly interface.

### ✨ Benefits

End-to-end ecosystem in one platform · data-driven decisions that improve yield and reduce waste · early intervention through automated disease detection · personalized advice from actual soil data · low-cost, any-browser access · modular design that is easy to extend · a platform that always works, even without models.

---

## 2 · Key Features

| Module | What it does |
|---|---|
| 🌱 **Crop** | Recommendation · rotation · 3-year plan · identification from an image · history |
| 🍃 **Disease** | Detection · severity · treatment · prevention · reports · paddy & sugarcane · seed quality |
| 🧪 **Soil & Fertilizer** | Soil health · OCR of soil-report PDFs · Soil Vision chat · fertilizer advice · soil-lab finder |
| 💧 **Water & Market** | Irrigation prediction · price overview · commodity forecasting |
| 🤖 **AI Chatbots** | Platform assistant · plant doctor · crop chat · mushroom edibility |
| 🏪 **Nursery** | Plant search · orders · inventory · dashboard |
| 🔐 **Accounts** | Email + Google sign-in · role-based access · profile · crop history |

| Model | Accuracy | Data |
|---|:---:|---|
| Crop Recommendation | **99.1%** | 2,200 samples |
| Fertilizer Recommendation | **97.2%** | 1,500 samples |
| Plant Disease Detection | **96.4%** | 87,000 images |
| Seed Quality | **95.1%** | 5,000 images |
| Paddy Disease | **94.8%** | 15,000 images |
| Irrigation | **94.0%** | 2,000 samples |
| Soil Quality | **93.5%** | 3,000 samples |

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

| Layer | Major technologies |
|---|---|
| **Frontend** | React, Vite, Tailwind CSS, Material UI |
| **Backend** | Node.js, Express, Python, FastAPI |
| **Database** | PostgreSQL, Firebase Firestore |
| **Authentication** | Firebase Authentication, JWT |
| **AI and ML** | TensorFlow, scikit-learn, Gemini API |
| **Maps and weather** | Leaflet, OpenWeather API |
| **Cache** | Redis |
| **Deployment** | Vercel, Render or Railway, Docker |

---

## 4 · System Architecture

### 🏛️ Theory: why three tiers?

A **three-tier client-server architecture** separates *what the farmer sees*, *what the business rules do* and *where the intelligence lives*. Each tier can be built, scaled and deployed on its own, so a heavy ML model never slows down the user interface, and a new AI feature never forces a change to the login system.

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

### 🧠 AI Architecture

Krishi-AI uses a hybrid AI architecture combining:

| Layer | Technique | Used for |
|---|---|---|
| **Traditional ML** | Random Forest, SVC, Decision Tree, XGBoost | Tabular predictions — crop, soil, fertilizer, irrigation, rotation |
| **Deep learning** | CNN models (TensorFlow/Keras) | Image classification — disease detection, paddy, sugarcane, seed quality |
| **LLM assistants** | Gemini, Groq, OpenRouter, OpenAI | Natural language chat and AI insight generation |
| **RAG** | Retrieval-Augmented Generation | Chatbot answers grounded in a curated knowledge base |

### 👥 Actors & Use Cases

| Actor | Can do |
|---|---|
| 👨‍🌾 **Farmer** | Register, login, crop recommendation, disease detection, soil analysis, fertilizer advice, price forecast, chat with assistant, save crop history, manage profile |
| 🏪 **Nursery Owner** | Register nursery, manage plants, manage orders, view dashboard |
| 🛠️ **Admin** | Manage users, view analytics, manage rentals |
| 👤 **Guest** | Browse, view market, view news, contact |

### 🗃️ Data Model

- User 1:N CropRecord
- User 1:N DiseaseReport
- User 1:N Order
- Nursery 1:N Plant
- Nursery 1:N Order
- User N:M Product (via marketplace)
- User N:M RentalEquipment (via rental)

### ☁️ Deployment Architecture

```text
Frontend (Vercel) ---> Backend (Render/Railway) ---> AI Service (Uvicorn)
       |                          |                         |
       +--------------------------+-------------------------+
                         PostgreSQL (managed) + Firebase
                         Docker Compose for full stack
```

---

## 5 · How It Works

### 🧭 Theory: from input to decision

Every feature follows the same shape: **validate the input → run the right model → add context → return a result the farmer can act on.** If any model is unavailable, a rule-based engine answers instead, so the flow never dead-ends.

### 🔬 Disease Detection Flow

A **CNN** learns visual patterns — spots, discoloration, texture — from thousands of labelled leaf images, then classifies a new photo into a disease class.

```text
Upload Image -> Validate (type, size) -> Load CNN Model ->
Preprocess (resize 224/256) -> Predict -> Classify Disease ->
Return Prediction + Details (symptoms, impact, action)
```

### 🌾 Crop Recommendation Flow

**Random Forest** and **SVC** classifiers learn which soil and climate conditions suit which crop, and return a prediction with a confidence score.

```text
Input Soil Params -> Choose ML Model (RF/SVC) ->
Predict -> Confidence -> Alternatives -> AI Insight (optional) ->
Return Recommendation
```

### 💬 Chatbot Flow (RAG)

**Retrieval-Augmented Generation** fetches relevant passages from a curated agricultural knowledge base first, then lets the LLM answer using them, which keeps answers grounded.

```text
User query -> Chatbot -> RAG retrieval -> LLM -> Response -> UI
```

### 🔑 Authentication Flow

```text
User -> Frontend -> Backend (POST /api/auth/signup)
Backend -> DB (create user, hash password)
Backend -> Email (send verification)
User -> Backend (POST /api/auth/signin)
Backend -> JWT (issue token)
Backend -> Frontend (return token)
Frontend -> Protected routes (validate token)
```

### 🔄 Data Flow

- User input -> Crop/Soil/Disease service -> ML model -> Result -> UI.
- User query -> Chatbot -> RAG retrieval -> LLM -> Response -> UI.
- User order -> Nursery service -> DB -> confirmation -> UI.

---

## 6 · Security & Governance

| | |
|---|---|
| 🔐 **Auth** | bcrypt hashing · JWT · Google OAuth (Passport.js) · role-based access (farmer, nursery, admin) |
| 🧾 **Validation** | Pydantic + Express validation · 10 MB image limit |
| 🚦 **Abuse control** | Chatbot rate limit (20 req/min) · CORS restricted to allowed origins |
| 🗝️ **Secrets** | Environment variables only · Firebase service-account credentials |
| 📜 **Privacy** | Privacy policy · terms and conditions · cookie policy |
| ♻️ **Recovery** | Git · PostgreSQL · Firestore · Docker |
| 📄 **License** | MIT |

---

<div align="center">

**🌾 Built for the farmers of India — the ultimate beneficiaries of this work. 🌾**

<sub>MIT License · Contact: krishiai.project@gmail.com</sub>

</div>
