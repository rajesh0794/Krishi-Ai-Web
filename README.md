<div align="center">

<!-- Animated Wave Header -->
<img src="https://capsule-render.vercel.app/api?type=waving&color=0:1B4332,50:2D6A4F,100:52B788&height=180&section=header&text=Krishi-AI&fontSize=55&fontColor=ffffff&animation=fadeIn&fontAlignY=35&desc=Empowering%20Agriculture%20with%20Unified%20Intelligence&descAlignY=58&descSize=18" width="100%"/>

<br/>

<!-- Custom Logo -->
<img src="assets/logo.svg" alt="Krishi-AI Logo" width="320"/>

<p align="center">
  <b>Turning raw farm data into actionable harvests in seconds.</b><br/>
  A full-stack, three-tier agricultural intelligence platform putting crop, soil, disease, market, and irrigation insights into every farmer's browser.
</p>

<!-- Live Status & Tech Badges -->
<p align="center">
  <img src="https://img.shields.io/badge/REST_Endpoints-40%2B-2D6A4F?style=for-the-badge&logo=fastapi&logoColor=white" alt="Endpoints"/>
  <img src="https://img.shields.io/badge/Trained_Models-7-1B4332?style=for-the-badge&logo=tensorflow&logoColor=white" alt="Models"/>
  <img src="https://img.shields.io/badge/Crop_Accuracy-99.1%25-40916C?style=for-the-badge&logo=scikit-learn&logoColor=white" alt="Accuracy"/>
  <img src="https://img.shields.io/badge/Disease_Dataset-87k_Images-52B788?style=for-the-badge&logo=python&logoColor=white" alt="Dataset"/>
  <img src="https://img.shields.io/badge/License-MIT-blue?style=for-the-badge" alt="License"/>
</p>

<!-- Quick Navigation -->
<p align="center">
  <a href="#-the-problem--our-solution">Problem & Solution</a> •
  <a href="#-platform-capabilities">Capabilities</a> •
  <a href="#-ai-engine--benchmarks">AI Benchmarks</a> •
  <a href="#-system-architecture">Architecture</a> •
  <a href="#-tech-stack">Tech Stack</a> •
  <a href="#-quick-start">Quick Start</a>
</p>

</div>

---

## 🌍 The Problem & Our Solution

> **Over 60% of India's workforce relies on agriculture, yet critical field decisions still depend on delayed lab reports, generic calendars, and fragmented tools.**

<table>
  <thead>
    <tr>
      <th width="25%" align="left">🚨 Field Challenge</th>
      <th width="35%" align="left">💥 Real-World Impact</th>
      <th width="40%" align="left">💡 The Krishi-AI Solution</th>
    </tr>
  </thead>
  <tbody>
    <tr>
      <td><b>Late Disease Detection</b></td>
      <td>Infections are spotted only after severe spread, leading to devastating yield loss.</td>
      <td><b>Instant CNN Vision Diagnosis:</b> Upload a leaf photo for disease ID, severity score, treatment, and a downloadable PDF report.</td>
    </tr>
    <tr>
      <td><b>Generic Advisory</b></td>
      <td>Blanket fertilizer and water schedules ignore hyper-local soil health and weather.</td>
      <td><b>Precision Agronomy:</b> Tailored crop, NPK, and irrigation plans driven by actual soil metrics and PDF report OCR.</td>
    </tr>
    <tr>
      <td><b>Mandi Price Blindness</b></td>
      <td>Volatile market rates force small farmers into underpriced distress sales.</td>
      <td><b>Market Intelligence:</b> Real-time commodity price tracking and ML-driven price trend forecasting.</td>
    </tr>
    <tr>
      <td><b>Fragmented Ecosystem</b></td>
      <td>Farmers juggle separate apps for weather, news, nurseries, and expert advice.</td>
      <td><b>Unified Web Hub:</b> Crop planning, nursery marketplace, tool rentals, and a 24/7 RAG chatbot in one browser tab.</td>
    </tr>
    <tr>
      <td><b>Model / Network Fragility</b></td>
      <td>Standard AI apps crash or stall when heavy models fail or connections drop.</td>
      <td><b>Zero-Dead-End Architecture:</b> Every AI endpoint is backed by a deterministic rule-based fallback engine.</td>
    </tr>
  </tbody>
</table>

---

## ✨ Platform Capabilities

<div align="center">

| 🌱 **Crop & Soil Suite** | 🍃 **Plant Health & Vision** | 💧 **Water, Market & Chat** | 🏪 **Commerce & Governance** |
| :--- | :--- | :--- | :--- |
| • Multi-model Crop Recommendation | • 38+ Class Plant Disease CNN | • Smart Irrigation Scheduling | • Nursery Plant Marketplace |
| • 3-Year Crop Rotation Planner | • Dedicated Paddy & Sugarcane AI | • Mandi Price Overview & Forecast | • Peer-to-Peer Equipment Rental |
| • Soil Health & PDF Report OCR | • Seed Quality & Viability Vision | • 24/7 RAG Agronomy Chatbot | • Role-Based Access (Farmer/Admin) |
| • Soil Vision & Lab Locator | • Automated PDF Treatment Reports | • Specialized *Plant Doctor* Bot | • Personal Crop & Disease History |

</div>

<details>
<summary><b>🔍 Click to explore deep-dive module workflows & user roles</b></summary>
<br/>

* **👨‍🌾 Farmer Workspace:** End-to-end lifecycle management—run soil diagnostics, generate 3-year rotation plans, diagnose leaf diseases with PDF exports, forecast mandi rates, and track historical records.
* **🏪 Nursery Owner Portal:** Register local nurseries, manage live sapling/seed inventory, fulfill farmer orders, and monitor sales via dedicated analytics dashboards.
* **🛠️ Platform Admin:** Oversee user verification, monitor system telemetry, manage equipment rental listings, and curate knowledge base documents.
* **👤 Guest Access:** Frictionless access to live market prices, agricultural news, and contact channels without mandatory sign-up.

</details>

---

## 🧠 AI Engine & Benchmarks

Krishi-AI orchestrates **three distinct AI paradigms** inside a single hybrid pipeline, ensuring every data type—numbers, images, or natural language—is processed by the optimal architecture.

```text
  [ Soil & Weather Metrics ] ──▶ Classical ML (RF / SVC / XGBoost) ──▶ Crop, NPK & Irrigation Plans
  [ Leaf / Seed / Soil Photo ] ──▶ Deep Learning (TensorFlow CNNs)  ──▶ Disease ID, Severity & PDF
  [ Farmer Natural Query    ] ──▶ RAG + Multi-LLM Router           ──▶ Grounded 24/7 Advisory
```

### 📊 Model Performance Matrix

| Model / Task | Core Architecture | Validation Accuracy | Training Corpus | Fallback Strategy |
| :--- | :--- | :---: | :--- | :--- |
| **Crop Recommendation** | Random Forest / SVC / XGBoost | **`99.1%`** | 2,200 soil & climate records | NPK threshold rule-engine |
| **Fertilizer Advisory** | Decision Tree / Random Forest | **`97.2%`** | 1,500 soil-crop combinations | Deficiency lookup matrix |
| **Plant Disease Vision** | Convolutional Neural Network (CNN) | **`96.4%`** | 87,000 multi-crop leaf images | Symptom checklist guide |
| **Seed Quality Vision** | Custom TensorFlow / Keras CNN | **`95.1%`** | 5,000 high-res seed images | Visual inspection heuristics |
| **Paddy Disease Vision** | Specialized ResNet / CNN | **`94.8%`** | 15,000 paddy leaf samples | Regional paddy advisory |
| **Irrigation Predictor** | Gradient Boosting / RF | **`94.0%`** | 2,000 moisture & weather logs | Evapotranspiration formula |
| **Soil Quality Scorer** | Ensemble Classifier | **`93.5%`** | 3,000 lab-tested soil profiles | Standard ICAR pH/NPK bands |

---

## 🏛️ System Architecture

Krishi-AI implements a **decoupled three-tier client-server architecture**. Separating the React client, Node.js business gateway, and FastAPI inference engine ensures heavy neural network workloads never block authentication, marketplace transactions, or UI responsiveness.

```mermaid
flowchart TB
    subgraph Client["🖥️ Tier 1: Presentation Layer (Vercel)"]
        UI["React 18 + Vite + Tailwind CSS + Material UI"]
        Viz["Chart.js Analytics & Leaflet Interactive Maps"]
    end

    subgraph Gateway["⚙️ Tier 2: Application & Business Gateway (Render / Railway)"]
        Node["Node.js + Express REST API"]
        Auth["Passport.js + JWT + Google OAuth 2.0"]
        Modules["Auth • Nursery • Marketplace • Rentals • History"]
    end

    subgraph AIService["🧠 Tier 3: Hybrid AI Microservice (Python / Uvicorn)"]
        FastAPI["FastAPI Async Inference Router"]
        Tabular["Tabular ML Engine\n(scikit-learn / XGBoost)"]
        Vision["Computer Vision Engine\n(TensorFlow / Keras CNNs)"]
        RAG["RAG Pipeline\n(Gemini • Groq • OpenRouter • OpenAI)"]
        Fallback["Deterministic Rule-Based Fallback Engine"]
    end

    subgraph Data["🗄️ Persistence & Caching Layer"]
        PG[("PostgreSQL\n(Sequelize ORM)")]
        Fire[("Firebase Firestore\n& Auth")]
        Redis[("Redis\nResponse Cache")]
    end

    UI <-->|"HTTPS / JSON (Axios)"| Node
    Node <-->|"Internal REST"| FastAPI
    Node <--> PG
    Node <--> Fire
    FastAPI <--> Redis
    FastAPI --> Tabular & Vision & RAG
    Tabular & Vision & RAG -.->|"On Missing Model / Timeout"| Fallback
```

<details>
<summary><b>⚙️ View Request Pipelines (Disease Detection, RAG Chat & Auth)</b></summary>
<br/>

1. **🔬 Computer Vision Disease Pipeline:**
   `Image Upload` ➔ `MIME & Size Check (≤10MB)` ➔ `Lazy CNN Load` ➔ `Resize (224×224) & Normalize` ➔ `Inference` ➔ `Class + Confidence + Treatment + PDF Generation`
2. **💬 Grounded RAG Chatbot Pipeline:**
   `User Prompt` ➔ `Rate Limiter (20 req/min)` ➔ `Vector Knowledge Retrieval` ➔ `Context Injection` ➔ `LLM Generation (Gemini/Groq/OpenAI)` ➔ `Cited Response`
3. **🔐 Authentication & RBAC Flow:**
   `Credentials / Google OAuth` ➔ `Express Auth Controller` ➔ `bcrypt Verification / Firebase Token` ➔ `Signed JWT Issuance` ➔ `Role Guard (Farmer | Nursery | Admin)`

</details>

---

## 🛠️ Tech Stack

<table>
  <tr>
    <td width="50%" valign="top">

### 🎨 Frontend & Experience
* **Core:** React 18, Vite, JavaScript (ES6+)
* **Styling:** Tailwind CSS, Material UI (MUI)
* **Data & Geo:** Chart.js, Leaflet Maps, OpenWeather API
* **HTTP Client:** Axios with JWT interceptors

### ⚡ Backend & Persistence
* **API Gateway:** Node.js, Express.js, Sequelize ORM
* **AI Microservice:** Python 3.10+, FastAPI, Uvicorn, Pydantic
* **Databases:** PostgreSQL, Firebase Firestore
* **Caching:** Redis

</td>
    <td width="50%" valign="top">

### 🤖 AI, ML & LLM Ecosystem
* **Deep Learning:** TensorFlow, Keras (CNNs)
* **Classical ML:** scikit-learn, XGBoost, NumPy, Pandas
* **LLM Providers:** Google Gemini, Groq, OpenRouter, OpenAI
* **Document AI:** Tesseract / PDF OCR for soil reports

### 🔐 Security & DevOps
* **Auth:** JWT, Passport.js, Google OAuth 2.0, bcrypt
* **Protection:** CORS allowlists, Express/FastAPI rate limiting
* **Containers:** Docker & Docker Compose
* **Cloud:** Vercel (UI), Render / Railway (APIs)

</td>
  </tr>
</table>

---

## 🚀 Quick Start

### Option 1: One-Command Full Stack (Docker)

```bash
# 1. Clone the repository
git clone https://github.com/rajesh0794/KrishiNest-AI.git
cd KrishiNest-AI

# 2. Configure environment variables
cp .env.example .env

# 3. Build and launch Frontend, Node Gateway, FastAPI AI Service & Redis
docker-compose up --build
```

### Option 2: Local Manual Setup

<details>
<summary><b>Click to expand manual setup commands for all 3 tiers</b></summary>
<br/>

**1. Start the AI Microservice (FastAPI)**
```bash
cd ai-service
python -m venv .venv
source .venv/bin/activate  # On Windows: .venv\Scripts\activate
pip install -r requirements.txt
uvicorn main:app --host 0.0.0.0 --port 8000 --reload
```

**2. Start the Backend API Gateway (Node.js)**
```bash
cd backend
npm install
npm run dev
```

**3. Start the Frontend Client (React + Vite)**
```bash
cd frontend
npm install
npm run dev
```

</details>

### 🌐 Local Service Endpoints

| Service | Local URL | Description |
| :--- | :--- | :--- |
| **Web Application** | `http://localhost:5173` | Farmer, Nursery & Admin React UI |
| **Node.js Gateway** | `http://localhost:5000` | Core REST API & Auth Server |
| **FastAPI AI Engine** | `http://localhost:8000` | ML Inference & RAG Endpoints |
| **Interactive API Docs** | `http://localhost:8000/docs` | Auto-generated Swagger UI |

---

## 🛡️ Security & Governance

* **Zero-Trust Auth & RBAC:** Passwords hashed via `bcrypt`; stateless sessions secured with signed JWTs and Google OAuth 2.0 across `Farmer`, `Nursery`, and `Admin` roles.
* **Strict Payload Validation:** Dual-layer validation using Pydantic schemas (FastAPI) and Express middleware, enforcing a strict **10 MB ceiling** on image uploads.
* **Abuse & Rate Mitigation:** Chatbot endpoints protected by a **20 requests/minute** sliding-window rate limiter alongside strict CORS origin policies.
* **Secret Hygiene:** Zero hardcoded keys—all database URIs, LLM API keys, and Firebase service credentials are isolated via `.env` variables.

---

<div align="center">

**🌾 Built with purpose for the farmers of India — turning data into bountiful harvests. 🌾**

<p>
  <a href="LICENSE">MIT License</a> •
  <a href="mailto:krishiai.project@gmail.com">krishiai.project@gmail.com</a>
</p>

<!-- Animated Wave Footer -->
<img src="https://capsule-render.vercel.app/api?type=waving&color=0:52B788,50:2D6A4F,100:1B4332&height=110&section=footer" width="100%"/>

</div>
