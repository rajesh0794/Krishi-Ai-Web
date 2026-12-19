# Krishi-AI Java Spring Boot Backend (`springboot_backend`)

Unified **Java 21 + Spring Boot 3.5.4** REST backend serving all Krishi-AI agricultural ML, vision, RAG chatbot, price forecasting, soil/fertilizer analytics, marketplace, nursery, and authentication APIs on port `8080`.

## Implemented Algorithms & Modules

| Module | Package | Pure-Java Algorithms & Stack |
|---|---|---|
| Crop Recommendation | `com.krishiai.backend.crop` | Pure-Java `RandomForestClassifierModel` (`field_crops`) + `RbfSvmClassifierModel` (`vegetables`, `flowers`, Platt scaling + Wu-Lin-Weng multi-class coupling) loaded from `models/*.json.gz` + `GET /api/croprecommendation/accuracy` |
| Crop Rotation & 3-Year Plan | `com.krishiai.backend.crop` | Pure-Java Gini CART `RandomForestTextClassifier` trained on `crop_rotation_dataset.csv` + agronomic rotation chain rules |
| Crop & Disease Vision | `com.krishiai.backend.crop`, `disease` | Multi-provider AI Vision Model REST client + Apache PDFBox report generator (`/api/disease-report/pdf`) |
| Commodity Prices & Mandi | `com.krishiai.backend.prices` | Pure-Java CART `DecisionTreeRegressor` trained across 23 commodity WPI CSVs (`data/crops/*.csv`) + live Data.gov.in Mandi API client (`GET /api/prices/mandi`) |
| Soil Intelligence & Fertilizer | `com.krishiai.backend.soil` | Apache PDFBox soil report OCR + `RandomForestRegressor` (`soil_health_dataset.csv`, `fertilizer_dataset.csv`) + `RandomForestTextClassifier` RGB soil image analysis (`soil_image_dataset.csv`) + rule-based NPK advisories |
| AI Chatbot | `com.krishiai.backend.chatbot` | TF-IDF (1,2)-gram cosine-similarity local RAG (`RagKnowledgeBaseService`) over `knowledge_base/*.md` with AI Language Model completion and local KB fallback + per-IP rate limiting |
| Auth, Users & Admin | `com.krishiai.backend.auth`, `security` | Spring Security stateless filter chain supporting Firebase Admin ID tokens + HMAC-SHA256 JWTs (`jjwt`), BCrypt password hashing, `@PreAuthorize` RBAC |
| Feedback & Contact | `com.krishiai.backend.feedback` | Firestore `platformFeedback` persistence (`POST /api/feedback`) and JPA contact persistence (`POST /api/contactus`) |
| Marketplace, Nursery, Shop, Forum | `market`, `nursery`, `shop`, `discussions` | Live mandi trading & forward contracts, geospatial Haversine nursery marketplace + stock-safe ordering, shop/equipment rental, community discussions |
| Tools & News | `com.krishiai.backend.tools` | Irrigation predictor, mushroom safety checker, soil labs/EE shops lookup, Economic Times RSS proxy (`/api/farmer-news`) |

## Running Locally

### Prerequisites
- Java 21+
- Maven 3.9+ (or IntelliJ bundled Maven `mvn.cmd`)

### Run Tests
```bash
cd springboot_backend
mvn test
```

### Environment & Application Files
- Copy [`.env.example`](.env.example) to `.env` inside `springboot_backend/` (already gitignored). `EnvDotenvLoader` automatically loads `.env` at startup.
- Base configuration lives in `src/main/resources/application.yml`, with optional profiles `application-dev.yml` (`--spring.profiles.active=dev`, enables `/h2-console`) and `application-prod.yml` (`--spring.profiles.active=prod`, configures PostgreSQL and restricted `CORS_ORIGINS`).
- **Production Hardening:** Set PostgreSQL (`DATABASE_URL` or `DB_URL`) for any persistent deployment (embedded H2 loses data on restart), restrict `CORS_ORIGINS` to your deployed frontend domain, and tune `AI_RATE_LIMIT` (default `30`/min) and `CHAT_RATE_LIMIT` (default `20`/min).

### Start Server
```bash
cd springboot_backend
mvn spring-boot:run
```
Defaults to `http://localhost:8080`, automatically reads `springboot_backend/.env` variables (`DATABASE_URL` / `DB_URL`, `JWT_SECRET`, AI Model API keys, `DATA_GOV_IN_API_KEY`, `FIREBASE_CREDENTIALS_PATH`), and falls back to embedded H2 PostgreSQL mode when no external PostgreSQL database is configured.

### Swagger / OpenAPI Docs
- `GET http://localhost:8080/docs` or `/swagger-ui.html`
- `GET http://localhost:8080/api/health`
