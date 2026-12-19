# Krishi-AI — Complete Project Documentation (Java Spring Boot & React)

**Platform:** Krishi-AI Smart Agriculture Intelligence & Marketplace Platform  
**Backend:** Java 21 · Spring Boot 3.5.4 · Spring Security · Spring Data JPA · Pure-Java ML/RAG  
**Frontend:** React 18 · Vite 5.4.8 · Tailwind CSS · Three.js · Leaflet  

---

## 1. Executive Summary

Krishi-AI is an end-to-end digital agriculture platform that combines machine-learning crop intelligence, soil and fertilizer analytics, multimodal plant disease and crop identification, 23-commodity price forecasting, a local knowledge-base AI assistant, live mandi price lookup, nursery/marketplace workflows, and community tools behind a unified **Java 21 Spring Boot 3.5.4 REST API** and a **React 18 (Vite)** single-page web application.

All machine learning, regression, classification, OCR, PDF report generation, and retrieval-augmented generation (RAG) run natively inside the JVM using pure-Java algorithms and Java libraries bundled in `springboot_backend/`.

---

## 2. System Architecture

```mermaid
flowchart LR
    U[Farmer / Agronomist / Nursery / Admin Browser] --> FE["React 18 + Vite Frontend (Port 5173)"]
    FE -->|"/api/* (Vite Dev Proxy / VITE_BACKEND_URL)"| SEC["Spring Security Filter Chain + AuthFilter"]
    SEC --> CTRL["Spring Web MVC REST Controllers (Port 8080)"]

    subgraph Core["Spring Boot Services & Pure-Java AI/ML Engine"]
        CTRL --> CROP["CropMlService & CropRotationService\n(RF + RBF-SVM + CART Gini)"]
        CTRL --> PRICE["PriceForecastEngine & MandiPriceService\n(23 CART Regressors + Data.gov.in)"]
        CTRL --> SOIL["SoilAnalysisService, FertilizerService & SoilOcrService\n(RF Regression/RGB + PDFBox OCR)"]
        CTRL --> VISION["CropIdentificationService, DiseaseService & SoilVisionService\n(LlmVisionClient + PDFBox Reports)"]
        CTRL --> CHAT["ChatbotService & RagKnowledgeBaseService\n(TF-IDF 1,2-gram Cosine RAG)"]
        CTRL --> COMM["AuthService, NurseryService, MarketService,\nShopAndRentController, DiscussionController, FeedbackService"]
    end

    CROP & SOIL & PRICE & CHAT --> RES["Embedded Resources\n(models/*.json.gz, data/*.csv, knowledge_base/*.md)"]
    COMM & SOIL & CROP & VISION --> JPA["Spring Data JPA\n(PostgreSQL or Embedded H2)"]
    COMM --> FB["Firebase Admin SDK & Firestore\n(with Local Fallback Stores)"]
    VISION & CHAT --> LLM["External AI Providers\n(OpenRouter / Groq / OpenAI)"]
```

### Architectural Highlights
- **Single Unified REST Service:** All API endpoints are served on port `8080` under `/api/**` (plus `/`, `/api/health`, `/docs`, `/swagger-ui.html`, and `/actuator/**`).
- **Zero-Setup Local Execution & Cloud Readiness:** Automatically loads optional `.env` variables via `EnvDotenvLoader` (`EnvironmentPostProcessor`) and uses PostgreSQL when `DATABASE_URL` / `DB_URL` is configured, falling back seamlessly to embedded H2 in PostgreSQL compatibility mode.
- **Dual Authentication:** Supports both **Firebase ID tokens** (`FirebaseTokenVerifier`) and local **HMAC-SHA256 JWTs** (`JwtService`) inside one stateless `AuthFilter`.
- **Uniform Error Envelope:** `GlobalExceptionHandler` normalizes errors to `ApiError` (`timestamp`, `status`, `code`, `message`, `detail`, `path`, `details`) without leaking internal stack traces or secrets.

---

## 3. Technology Stack

### Backend (`springboot_backend/pom.xml`)
| Layer | Technology / Library | Version | Purpose |
|---|---|---|---|
| Language | Java | 21 | Core runtime |
| Framework | Spring Boot (`spring-boot-starter-parent`) | 3.5.4 | Web, Validation, Actuator, JPA, Security |
| REST Docs | `springdoc-openapi-starter-webmvc-ui` | 2.8.9 | OpenAPI 3 & Swagger UI (`/swagger-ui.html`, `/docs`) |
| Persistence | Spring Data JPA + Hibernate + PostgreSQL / H2 | Boot 3.5.4 managed / H2 2.3.232 | Relational storage |
| Auth & Tokens | Spring Security + `jjwt` (`jjwt-api`, `jjwt-impl`, `jjwt-jackson`) | 0.12.6 | Stateless JWT & RBAC (`@PreAuthorize`) |
| Cloud Auth/DB | `firebase-admin` | 9.4.3 | Firebase token verification & Firestore |
| PDF & OCR | Apache PDFBox (`org.apache.pdfbox:pdfbox`) | 3.0.4 | Soil report text extraction & PDF generation |
| Testing | `spring-boot-starter-test`, `spring-security-test`, JUnit 5, MockMvc | Boot 3.5.4 managed | Integration, security & Tomcat multipart tests |

### Frontend (`frontend/package.json`)
| Layer | Technology / Library | Version | Purpose |
|---|---|---|---|
| UI Framework | React + React DOM + React Router DOM | 18.3.1 / 6.24.1 | SPA & protected routes |
| Bundler | Vite + `@vitejs/plugin-react` | 5.4.8 / 4.3.1 | Dev server (`/api` proxy to `:8080`) & production bundle |
| Styling | Tailwind CSS + Bootstrap + Framer Motion + GSAP | 3.4.13 / 5.3.3 | Responsive UI & animations |
| Data Viz & Maps | Chart.js (`react-chartjs-2`), Leaflet (`react-leaflet`), Mapbox GL | 4.4.6 / 1.9.4 / 3.7.0 | Price charts & farm mapping |
| 3D & Media | Three.js (`@react-three/fiber`), Lottie, Lucide React | 0.169.0 / 8.17.10 | 3D farm twin visualization & icons |
| Client Auth & HTTP | Firebase Web SDK + Axios | 12.16.0 / 1.7.7 | User authentication & REST calls |

---

## 4. Repository & Module Structure

```text
Krishi-Ai/
├── frontend/                              # React 18 + Vite web application
│   ├── vite.config.js                     # Dev proxy (/api -> http://localhost:8080)
│   ├── .env.sample                        # Frontend environment template
│   └── src/
│       ├── MainContent.jsx                # Application routes & protected route wrapper
│       ├── context/AuthContext.jsx        # Firebase + JWT session state
│       ├── lib/                           # api.js, nurseryApi.js, firebase.js, cropHistory.js
│       ├── components/                    # Auth, Discussions, Disease, Nursery, Chatbot, Footer
│       ├── mains/                         # crop/, farm/, irrigation/, soil/, tools/
│       └── pages/                         # Home, Market, Products, Contact, About, etc.
│
└── springboot_backend/                    # Java 21 Spring Boot REST API
    ├── pom.xml                            # Maven build & dependencies
    ├── Dockerfile                         # Multi-stage JDK 21 -> JRE 21 container build
    ├── run.bat                            # Windows launcher
    ├── .env.example                       # Environment template
    ├── config/service-account.json        # Firebase Admin key (gitignored)
    └── src/
        ├── main/
        │   ├── java/com/krishiai/backend/
        │   │   ├── KrishiApplication.java
        │   │   ├── ai/                    # LlmVisionClient
        │   │   ├── auth/                  # AuthController, UserController, AdminController, AuthService, UserEntity
        │   │   ├── chatbot/               # ChatbotController, ChatbotService
        │   │   ├── common/error/          # ApiError, ApiException, ServiceUnavailableException, GlobalExceptionHandler
        │   │   ├── common/web/            # HealthController
        │   │   ├── config/                # AppProperties, EnvDotenvLoader, FirebaseConfig, RestClientConfig, SecurityConfig
        │   │   ├── crop/                  # CropController, CropMlService, CropRotationService, CropIdentificationService, CropHistoryEntity
        │   │   ├── discussions/           # DiscussionController, DiscussionPostEntity, DiscussionCommentEntity
        │   │   ├── disease/               # DiseaseController, DiseaseService, DiseaseHistoryEntity
        │   │   ├── feedback/              # FeedbackController, FeedbackService, ContactController, ContactMessageEntity
        │   │   ├── market/                # MarketController, MarketService
        │   │   ├── ml/                    # Pure-Java ML & RAG classes
        │   │   ├── nursery/               # NurseryController, NurseryService
        │   │   ├── prices/                # PriceController, PriceForecastEngine, MandiPriceService
        │   │   ├── security/              # AuthFilter, AiRateLimitFilter, AuthPrincipal, FirebaseTokenVerifier, JwtService
        │   │   ├── shop/                  # ShopAndRentController, ShopProductEntity, RentOrderEntity
        │   │   ├── soil/                  # SoilController, SoilAnalysisService, FertilizerService, SoilOcrService, SoilVisionService, SoilTestRecordEntity
        │   │   └── tools/                 # ToolsController
        │   └── resources/
        │       ├── application.yml        # Base configuration
        │       ├── application-dev.yml    # Dev profile (H2 console + DEBUG logs)
        │       ├── application-prod.yml   # Prod profile
        │       ├── db/schema.sql          # Relational DDL reference
        │       ├── models/*.json.gz       # Exported RF & RBF-SVM crop models
        │       ├── data/*.csv             # Training & reference CSV datasets
        │       ├── data/crops/*.csv       # 23 commodity WPI/rainfall CSV datasets
        │       └── knowledge_base/*.md    # 8 RAG markdown knowledge documents
        └── test/
            ├── java/com/krishiai/backend/ # ApiCompatibilityTest, SecurityAndMarketplaceTest, TomcatMultipartReproTest
            └── resources/application-test.yml
```

---

## 5. External APIs Used & Pure-Java Algorithms

### 5.1 External & Third-Party APIs Integrated
| API / Provider | Used By (Backend / Frontend) | Purpose & Endpoints | Key / Config Variable |
|---|---|---|---|
| **OpenRouter API** (`https://openrouter.ai/api/v1/chat/completions`) | `LlmVisionClient` → `CropIdentificationService`, `DiseaseService`, `SoilVisionService`, `FertilizerService`, `ChatbotService`, `ToolsController` | Multimodal crop/disease/soil/fertilizer vision + plant doctor/assistant completions; automatically retries without `response_format` if a free model rejects JSON mode, with fallback (`google/gemma-4-26b-a4b-it:free`, `google/gemma-3-27b-it:free`, `openai/gpt-4o-mini`) | `OPENROUTER_API_KEY`, `OPENROUTER_API_KEY_BACKUP`, `OPENROUTER_FREE_VISION_MODEL` |
| **Groq API** (`https://api.groq.com/openai/v1/chat/completions`) | `LlmVisionClient` | Secondary fallback provider for multimodal vision (`llama-3.2-11b-vision-preview`) and plant-doctor / chatbot (`llama-3.1-8b-instant`) | `GROQ_API_KEY` |
| **OpenAI API** (`https://api.openai.com/v1/chat/completions`) | `LlmVisionClient` → `ToolsController` | Soil testing labs (`/api/soil-labs`) and agricultural electrical/electronics shops (`/api/ee-shops`) lookup (`gpt-4o-mini`), falling back to OpenRouter | `OPENAI_API_KEY` |
| **Data.gov.in Open Government Data API** | `MandiPriceService` → `PriceController` | Live reported Indian agricultural mandi commodity prices (`/api/prices/mandi`, default resource `9ef84268-d588-465a-a308-a864a43d0070`) | `DATA_GOV_IN_API_KEY`, `DATA_GOV_IN_MANDI_RESOURCE_ID` |
| **Economic Times Agriculture RSS** | `ToolsController` | Live agricultural news aggregation across `latest`, `markets`, `policy`, `inputs`, and `technology` categories (`/api/farmer-news`) | None (server-side proxy) |
| **Firebase Auth & Cloud Firestore** | `FirebaseConfig`, `FirebaseTokenVerifier`, `FeedbackService`, `MarketService`, `NurseryService`, `frontend/src/lib/firebase.js` | User ID token verification, `platformFeedback` storage, and marketplace/nursery persistence | `FIREBASE_CREDENTIALS_PATH`, `FIREBASE_PROJECT_ID` |
| **Weather & Geocoding APIs (Frontend)** | `Climate.jsx`, `StateContextProvider.jsx`, `FarmMapSearch.jsx`, `FarmTwin.jsx`, `IrrigationPlanner.jsx` | Weather forecasts and farm boundary geocoding (OpenWeatherMap, Open-Meteo, Nominatim, RapidAPI) | `VITE_RAPIDAPI_KEY` |

### 5.2 Pure-Java ML, Analytics & AI Algorithms
| Domain | Java Implementation | Algorithm Mechanics & Data Source |
|---|---|---|
| **Crop Recommendation** | `CropMlService`, `RandomForestClassifierModel`, `RbfSvmClassifierModel` | `field_crops` (27 crops): `StandardScaler` (`(x - mean)/scale`) + Random Forest leaf probability averaging (`field_crops.rf.json.gz`). `vegetables` (20 crops) & `flowers` (20 crops): `StandardScaler` + RBF-kernel SVM (`exp(-gamma * ||x - sv||^2)`) with Platt sigmoid calibration and Wu–Lin–Weng pairwise multi-class probability coupling (`vegetables.svc.json.gz`, `flowers.svc.json.gz`). Accuracy endpoint `/api/croprecommendation/accuracy` evaluates all rows in `Crop_recommendation.csv`. |
| **Crop Rotation & 3-Year Plan** | `CropRotationService`, `RandomForestTextClassifier` | Gini-impurity CART Random Forest (`1 - sum(p_c^2)`) trained on `crop_rotation_dataset.csv` for `/api/croprecommendation/recommend`, paired with agronomic nitrogen-fixing rotation rules (`/api/croprotation/recommend`, `/api/croprotationplan/generate`). |
| **Commodity Price Forecast** | `PriceForecastEngine`, `DecisionTreeRegressor` | 23 CART variance-reduction (MSE) Decision Tree Regressors trained at startup on `data/crops/*.csv` (`month`, `year`, `rainfall` → WPI → scaled INR/quintal using base MSP rates) powering 12-month forecasts, 6-month high/low matrices, and top-5 gainers/losers. |
| **Soil Health Analyzer** | `SoilAnalysisService`, `RandomForestRegressor` | Bootstrap-aggregated CART regression ensemble (60 trees, `soil_health_dataset.csv`) predicting composite health score `0–100`, plus rule-based NPK/pH/EC/OC deficiency & fertility scoring. |
| **Soil Image Analysis** | `SoilAnalysisService`, `RandomForestTextClassifier` | Java2D bilinear resize to `224×224`, extraction of 7 color statistics (`meanR`, `meanG`, `meanB`, `stdR`, `stdG`, `stdB`, `brightness`), classified by 4 Gini CART Random Forests (`soil_image_dataset.csv`) for soil type, color, texture, and moisture condition. |
| **Soil Lab Report OCR** | `SoilOcrService` | Apache PDFBox `PDFTextStripper` text extraction + bounded regex matchers for Nitrogen (`0–500`), Phosphorus (`0–300`), Potassium (`0–500`), pH (`0–14`), Organic Carbon (`0–10`), and EC (`0–10`). |
| **Fertilizer Engine** | `FertilizerService` | Gini `RandomForestTextClassifier` + MSE `RandomForestRegressor` (`fertilizer_dataset.csv`) with encoded NPK levels (`Low=0`, `Optimal=1`, `High=2`) to predict fertilizer name, kg/acre dosage, and split schedules. |
| **RAG AI Chatbot** | `RagKnowledgeBaseService`, `ChatbotService` | Unigram/bigram `(1,2)` TF-IDF (`(1 + ln(tf)) * ln((1+N)/(1+df)) + 1`) with L2-normalized cosine similarity across chunked `knowledge_base/*.md` files, supplying top-3 grounded snippets to OpenRouter/Groq or returning local KB fallback text. |
| **Crop & Disease Vision** | `CropIdentificationService`, `DiseaseService`, `SoilVisionService`, `LlmVisionClient` | Java2D JPEG normalization (with RIFF/WEBP signature passthrough), multi-model OpenRouter/Groq vision fallback, and Apache PDFBox formatted report export (`/api/disease-report/pdf`). |
| **Nursery Geospatial Search** | `NurseryService` | Haversine great-circle distance (`6371 * 2 * asin(...)`), weighted search suggestions, and stock-safe order decrement. |

---

## 6. Persistence & Data Model

### JPA Entities (PostgreSQL / H2)
| Entity Class | Table Name | Key Purpose |
|---|---|---|
| `UserEntity` | `users` | Accounts (`firstName`, `lastName`, `email`, `username`, BCrypt `password`, `role`, `verified`, `firebaseUid`) |
| `CropHistoryEntity` | `crop_histories` | Saved crop recommendation runs (`userId`, `inputsJson`, `prediction`, `confidence`, `alternativesJson`, `aiInsight`) |
| `DiseaseHistoryEntity` | `disease_histories` | Disease detection audit log (`plant`, `disease`, `severity`, `treatment`, `status`) |
| `SoilTestRecordEntity` | `soil_tests` | Lab/manual soil metrics (`nitrogen`, `phosphorus`, `potassium`, `ph`, `organicCarbon`, `ec`) |
| `ShopProductEntity` | `shop_products` | Agri-store catalog (`name`, `description`, `price`, `category`, `brand`, `available`) |
| `RentOrderEntity` | `rent_orders` | Machinery rental bookings (`userId`, `productId`, `productName`, `days`, `totalCost`, `status`) |
| `DiscussionPostEntity` | `discussion_posts` | Community forum posts (`content`, `author`, `createdAt`, one-to-many comments) |
| `DiscussionCommentEntity` | `discussion_comments` | Forum post replies (`content`, `author`, `post_id`) |
| `ContactMessageEntity` | `contact_messages` | Contact form submissions (`name`, `email`, `subject`, `message`) |

### Firestore Collections (with Local Fallback Stores)
- `platformFeedback`: Strictly requires Firestore (`POST /api/feedback` returns HTTP `503` if Firestore is unavailable).
- Marketplace (`market_users`, `market_prices`, `market_history`, `market_contracts`) & Nursery (`nurseries`, `crops`, `cropCategories`, `orders`, `reviews`, `wishlists`, `chats`): Persist to Firestore when configured, and fall back to thread-safe `ConcurrentHashMap` stores locally.

---

## 7. Security, Rate Limiting & Production Hardening

Configured in `SecurityConfig.java`, `AuthFilter.java`, `AiRateLimitFilter.java`, and `KrishiApplication.java` with stateless sessions (`SessionCreationPolicy.STATELESS`):
1. **Token Resolution Order:**
   - Checks `Authorization: Bearer <token>` against `FirebaseTokenVerifier` first.
   - Falls back to `JwtService` (HMAC-SHA256 via `JWT_SECRET`), assigning authority `ROLE_<ROLE>` (default `ROLE_FARMER`).
2. **Route Protection:**
   - **Authenticated (`401` if anonymous):** `/api/feedback/**`, `/api/user/**`, `/api/crop/save`, `/api/crop/history/**`, `/api/rent/order`, and protected `/api/nursery/**` endpoints (`POST /orders`, `/reviews`, `/wishlist`, `/recommendations`, `/chat/**`, `/register`, `/profile`, `/plants`, `/crops`, `/dashboard-summary`).
   - **Admin Only (`403` without `ROLE_ADMIN`):** `/api/admin/**` (`AdminController`) and `/api/nursery/admin/**`.
   - **Public:** Health/Swagger docs, auth/oauth endpoints, AI/ML/soil/disease/price prediction endpoints, chatbot, tools, shop/rent catalog, discussions, contact form, and public nursery catalog/seed endpoints.
3. **Global AI & Chatbot Rate Limiting (`429 RATE_LIMITED`):**
   - `ChatbotService` enforces `CHAT_RATE_LIMIT` (default `20` requests/min per IP) on `/api/chatbot` and `/api/chatbot/chat`.
   - `AiRateLimitFilter` enforces `AI_RATE_LIMIT` (default `30` requests/min per IP via `X-Forwarded-For` / remote IP) across all other public LLM & Vision endpoints (`/api/cropidentification/*`, `/api/plant-identification`, `/api/disease-detection`, `/api/disease-severity`, `/api/disease-chatbot`, `/api/disease/predict`, `/api/paddy/predict`, `/api/sugarcane/predict`, `/api/soil-labs`, `/api/ee-shops`, `/api/soil-vision/*`, `/api/soil-quality/observe`, `/api/fertilizer-recommendation/scan`).
4. **Restricted CORS Defaults (`CORS_ORIGINS`):**
   - `application.yml` defaults `CORS_ORIGINS` to `http://localhost:5173,http://127.0.0.1:5173` (no wildcard `*`), and `application-prod.yml` requires your deployed frontend origin (`https://krishi-ai.vercel.app` or your custom domain via `CORS_ORIGINS`).
5. **Database Persistence (`PostgreSQL` vs Embedded H2):**
   - Embedded H2 (`jdbc:h2:mem:krishiai`) is strictly for zero-setup local development and loses data on restart; `KrishiApplication` logs a startup warning whenever embedded H2 is active outside `test`.
   - `application-prod.yml` configures PostgreSQL (`DATABASE_URL` / `DB_URL`), which must be supplied for any persistent deployment.

---

## 8. Complete REST API Reference

### Health & Docs (`HealthController`)
- `GET /` · `GET /api/health` · `GET /docs` (redirects to `/swagger-ui.html`)

### Authentication, Profile & Admin (`AuthController`, `UserController`, `AdminController`)
- `POST /api/auth/signup` · `POST /api/auth/signin` · `GET /api/auth/verify-account`
- `POST /api/auth/resend-verify-email` · `POST /auth/resend-verify-email`
- `GET /api/auth/google` · `GET /api/oauth/google` (and `/callback` aliases)
- `GET /api/user/profile` · `PUT /api/user/profile` · `DELETE /api/user/account`
- `GET /api/admin/users` · `PUT /api/admin/users/{id}/role` · `DELETE /api/admin/users/{id}`

### Crop Intelligence & History (`CropController`)
- `POST /api/croprecommendation/predict` (aliases: `/api/crop/predict`, `/api/crop/recommend-ml`)
- `GET /api/croprecommendation/accuracy`
- `POST /api/croprecommendation/recommend` (aliases: `/api/rotation/recommend`, `/api/crop/recommend`)
- `POST /api/croprotation/recommend` · `POST /api/croprotationplan/generate`
- `GET /api/cropidentification/health` · `POST /api/cropidentification/identify` (multipart `image`) · `POST /api/cropidentification/chat`
- `POST /api/crop/save` · `GET /api/crop/history` · `DELETE /api/crop/history/{id}`

### Soil & Fertilizer (`SoilController`)
- `POST /api/soil/analyze` · `POST /api/soil/quality`
- `POST /api/soil-test` · `POST /api/soil-test/ocr` (multipart `pdf`)
- `POST /api/soil-health` · `POST /api/soil-image-analysis` (multipart `image`)
- `POST /api/fertilizer-recommendation` · `POST /api/fertilizer-recommendation/scan` (multipart `image`) · `POST /api/fertilizer/predict`
- `POST /api/soil-vision/analyze` (multipart `image`) · `POST /api/soil-vision/chat` · `POST /api/soil-quality/observe` (multipart `image`)

### Plant Disease & Reports (`DiseaseController`)
- `POST /api/plant-identification` (multipart `images`) · `POST /api/disease-detection` (multipart `image`) · `POST /api/disease-severity` (multipart `image`)
- `POST /api/treatment-recommendation` · `POST /api/disease-prevention` · `POST /api/disease-chatbot`
- `GET /api/disease-report/pdf` · `GET /api/disease-history`
- Legacy aliases: `POST /api/disease/predict`, `/api/paddy/predict`, `/api/sugarcane/predict`

### Commodity Prices & Mandi (`PriceController`)
- `GET /api/prices/mandi` (`offset`, `limit`, `commodity`, `state`)
- `GET /api/prices/overview` · `GET /api/priceprediction/overview`
- `POST /api/prices/commodity` · `POST /api/priceprediction/detail`
- `GET /api/priceprediction/commodities`

### Chatbot, Tools & News (`ChatbotController`, `ToolsController`)
- `POST /api/chatbot` · `POST /api/chatbot/chat`
- `POST /api/soil-labs` · `POST /api/ee-shops` · `POST /api/irrigation/predict`
- `POST /api/seed/quality` (multipart `file`) · `POST /api/mushroom/predict` · `POST /api/mushroom/edibility`
- `GET /api/farmer-news` (`category=latest|markets|policy|inputs|technology`)

### Marketplace, Nursery, Shop, Discussions & Feedback
- **Market (`MarketController`, `/api/market`):** `POST /auth/quick-login`, `POST /auth/agent-login`, `POST /auth/register-agent`, `GET /agents`, `GET /pending-agents`, `POST /admin/verify-agent`, `GET|POST /prices`, `GET /history`, `GET|POST /contracts`, `PATCH /contracts/{id}`, `POST /seed`
- **Nursery (`NurseryController`, `/api/nursery`):** `GET /search`, `GET /smart-search`, `GET /suggestions`, `GET /home`, `GET /categories`, `GET /crops`, `GET /crops/{id}`, `GET /map`, `GET /reviews/{id}`, `GET /detail/{id}`, `GET /plants/search`, `POST /seed`, `GET|POST /orders`, `POST /reviews`, `GET|POST /wishlist`, `GET /recommendations`, `POST /chat`, `POST /chat/{id}/message`, `POST /register`, `GET|PUT /profile`, `GET|POST /plants`, `PUT|DELETE /plants/{id}`, `PUT /orders/{id}`, `GET /dashboard-summary`, `GET /admin/nurseries`, `GET /admin/orders`, `PUT /admin/nurseries/{id}/status`
- **Shop & Rent (`ShopAndRentController`):** `GET /api/rent/products`, `POST /api/rent/order`, `GET /api/shop/products`, `GET /api/shop/products/search`, `GET /api/shop/products/{id}`
- **Discussions (`DiscussionController`, `/api/discussions`):** `GET|POST /posts`, `POST /posts/{postId}/comments`, `DELETE /posts/{postId}/comments/{commentId}`
- **Feedback & Contact (`FeedbackController`, `ContactController`):** `POST /api/feedback`, `POST /api/contactus`

---

## 9. Frontend Integration (`frontend/`)

- **Proxy & Env Configuration:**
  - `frontend/vite.config.js` proxies `/api` to `http://localhost:8080`.
  - `frontend/src/lib/api.js`, `AuthPage.jsx`, `Discussions.jsx`, `EmailVerification.jsx`, `ResendVerification.jsx`, `Footer.jsx`, and `Contact.jsx` resolve `import.meta.env.VITE_BACKEND_URL || "http://localhost:8080"`.
- **Active Routes (`frontend/src/MainContent.jsx`):**
  - Core & Info: `/`, `/about`, `/aboutus`, `/whyai`, `/article`, `/contact`, `/contributor`, `/thank-you`, `/news`, `/privacy-policy`, `/terms`, `/cookie-policy`, `/licensing`, `/code-of-conduct`
  - Auth: `/login`, `/signup`, `/verify-email`, `/verification`, `/forgot-password`, `/profile`
  - Crop & Farm: `/crop_recommendation`, `/crop/dashboard`, `/crop-identification`, `/crop-rotation-recommendation`, `/crop_Rotation_AI`, `/farm-twin`, `/irrigation-planner`
  - Soil & Disease: `/soil`, `/soil/image-analysis`, `/soil/test-input`, `/soil/fertilizer`, `/soil/quality`, `/soil/detection`, `/disease`, `/disease/identify`, `/disease/detect`, `/disease/flowers`, `/disease/vegetables`, `/disease/severity`, `/disease/chatbot`
  - Prices, Tools & Store: `/crop_prices`, `/reports`, `/Krishiai_chat`, `/npk-calculator`, `/govt-schemes`, `/farmer-benefits`, `/Climate`, `/MushroomEdibility`, `/products`, `/explore`

---

## 10. Configuration, Profiles & Running Locally

### Environment Setup
Copy `springboot_backend/.env.example` to `springboot_backend/.env` and `frontend/.env.sample` to `frontend/.env`.

Key backend variables (`springboot_backend/src/main/resources/application.yml`):
- `PORT` (default `8080`), `FRONTEND_URL` (`http://localhost:5173`), `CORS_ORIGINS` (`http://localhost:5173,http://127.0.0.1:5173` in dev; set to your deployed frontend domain in production)
- `DATABASE_URL` or `DB_URL` / `DB_USER` / `DB_PASSWORD` (PostgreSQL required for persistent deployments and `prod` profile; H2 fallback loses data on restart)
- `JWT_SECRET`
- `OPENROUTER_API_KEY`, `OPENROUTER_API_KEY_BACKUP`, `OPENROUTER_FREE_VISION_MODEL`, `GROQ_API_KEY`, `OPENAI_API_KEY`, `GEMINI_API_KEY`
- `DATA_GOV_IN_API_KEY`, `DATA_GOV_IN_MANDI_RESOURCE_ID`
- `FIREBASE_CREDENTIALS_PATH`, `FIREBASE_PROJECT_ID`, `FIREBASE_CLIENT_EMAIL`, `FIREBASE_PRIVATE_KEY`, `FIREBASE_ENABLED`
- `CHAT_RATE_LIMIT` (default `20`), `AI_RATE_LIMIT` (default `30`)

### Profiles
- **Default:** `application.yml` (embedded H2 for local dev + automatic `.env` loading).
- **`dev` (`--spring.profiles.active=dev`):** Enables H2 web console (`/h2-console`) and `DEBUG` logging for `com.krishiai`.
- **`prod` (`--spring.profiles.active=prod`):** Uses PostgreSQL (`DB_URL`/`DATABASE_URL`), restricts `CORS_ORIGINS` to your production frontend domain, and sets `INFO` logging.
- **`test` (`--spring.profiles.active=test`):** Isolated H2 database (`krishi_test`), `.env` skipping in `EnvDotenvLoader`, and Firebase auto-init disabled (`krishi.firebase.enabled=false`).

### Local Startup Commands
```powershell
# 1. Start Spring Boot backend (port 8080)
cd springboot_backend
mvn spring-boot:run
# or double-click / run: .\run.bat

# 2. Start React Vite frontend (port 5173, proxies /api -> 8080)
cd frontend
npm run dev
```

### Container Build (`springboot_backend/Dockerfile`)
```bash
cd springboot_backend
docker build -t krishi-ai-backend .
docker run -p 8080:8080 --env-file .env krishi-ai-backend
```

---

## 11. Verification & Test Suite Status

| Suite / Command | Scope Covered | Latest Observed Result |
|---|---|---|
| `mvn -o test` (`springboot_backend`) | `ApiCompatibilityTest`, `SecurityAndMarketplaceTest`, `TomcatMultipartReproTest` (Crop RF/SVM + accuracy, CART prices, TF-IDF RAG fallback, PDFBox OCR/report, Soil RF + RGB image, Rotation, Auth/JWT/Admin RBAC, Feedback Firestore/503, Nursery seed/order stock decrement, Market contracts, Shop/Rent, Discussions, Contact, Embedded Tomcat multipart uploads, `AiRateLimitFilter` HTTP 429 enforcement) | **13 tests run, 0 failures, 0 errors, 0 skipped** |
| `node --test ...` (`frontend/src`) | `authFlow.test.js`, `geometry.test.js`, `irrigation.test.js`, `soilCropPlanner.test.js`, `npkMath.test.js` | **19 passed, 0 failed** |
| `npm.cmd run build` (`frontend`) | Vite 5.4.8 production bundle (`2553 modules`) | **Succeeded (`built in 27.81s`)** |
| Live HTTP verification (`localhost:8080`) | `GET /api/cropidentification/health`, `POST /api/cropidentification/identify` (multipart `paddy.png`), `POST /api/cropidentification/chat` | **HTTP 200** (`crop_name: "Rice"`, `confidence: 95`, 3 `alternatives`, AI chat reply) |
