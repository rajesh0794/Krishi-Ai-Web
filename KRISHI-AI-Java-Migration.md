# KRISHI-AI — Complete Java Migration Guide

**Project:** Intelligent Cloud–Mobile Precision Agriculture with AI-Based Farm Management and IoT Crop Protection
**Scope:** Web application and backend services (React frontend + Java backend)
**Migration:** Python FastAPI **and** Node/Express → Java 21, Spring Boot 3.5 microservices, Apache Kafka

> This guide defines the target architecture, technology stack, service boundaries, Kafka events, core Java code, deployment files, and a step-by-step migration checklist. Endpoint-level details must be confirmed against your existing FastAPI/Express routes (Section 6). Anything not verifiable from the repository is marked **TODO**.

---

## Table of Contents

1. [Migration Overview](#1-migration-overview)
2. [How Each Layer Fits into the Architecture](#2-how-each-layer-fits-into-the-architecture)
3. [Technology Stack](#3-technology-stack)
4. [Repository Structure](#4-repository-structure)
5. [Service Catalogue](#5-service-catalogue)
6. [Endpoint Migration Map](#6-endpoint-migration-map)
7. [Kafka Event Design](#7-kafka-event-design)
8. [Data Design](#8-data-design)
9. [ML Model Migration (joblib → ONNX)](#9-ml-model-migration-joblib--onnx)
10. [Core Java Code](#10-core-java-code)
11. [Configuration and Secrets](#11-configuration-and-secrets)
12. [Docker, Compose and CI](#12-docker-compose-and-ci)
13. [Testing Strategy](#13-testing-strategy)
14. [Step-by-Step Migration Checklist](#14-step-by-step-migration-checklist)
15. [Report Updates](#15-report-updates)
16. [Limitations and Risks](#16-limitations-and-risks)

---

## 1. Migration Overview

| Item | Before | After |
|---|---|---|
| Agricultural API | Python, FastAPI, Pydantic | Java 21, Spring Boot 3.5, Bean Validation |
| Application backend | Node.js, Express | Spring Boot services |
| ML runtime | scikit-learn, pandas, NumPy, joblib | ONNX Runtime Java, Tablesaw, Commons Math |
| Database access | Sequelize | Spring Data JPA + Flyway |
| Messaging | None | Apache Kafka |
| API docs | FastAPI `/docs` | springdoc-openapi (`/swagger-ui.html`) |
| Tests | pytest, Jest/Vitest | JUnit 5, Mockito, Testcontainers |
| Deployment | Render + Vercel | Docker, docker-compose, optional Kubernetes; Vercel for frontend |

**Unchanged:** React + Vite + Tailwind + Leaflet + Three.js frontend, Firebase Authentication, Firestore for feedback, data.gov.in as market data source.

**Design principle:** keep every JSON request/response contract identical to the current API so the React frontend needs only base-URL changes.

---

## 2. How Each Layer Fits into the Architecture

### 2.1 Architecture diagram

```mermaid
flowchart TD
    U[User phone / computer browser] --> FE[React + Vite web interface]
    FE -->|Firebase ID token| FB[Firebase Auth]
    FE -->|HTTPS + Bearer token| GW[API Gateway<br/>Spring Cloud Gateway]

    GW --> AF[auth-feedback-service]
    GW --> CR[crop-service]
    GW --> SF[soil-fertilizer-service]
    GW --> PH[plant-health-service]
    GW --> FP[farm-planner-service]
    GW --> MP[market-price-service]
    GW --> AS[assistant-service]

    CR --> ML[ml-inference-service<br/>ONNX Runtime]
    SF --> AI[(OpenRouter / vision providers)]
    PH --> AI
    AS --> AI
    MP --> GOV[(data.gov.in)]
    AF --> FS[(Firestore)]

    CR & SF & PH & MP & AF --> K{{Apache Kafka}}
    K --> NT[notification-service]

    CR & SF & PH & FP & MP & AS --> PG[(PostgreSQL)]
    MP & GW --> RD[(Redis)]

    DS[discovery-server Eureka] -.-> GW
    CFG[config-server] -.-> CR
```

### 2.2 Layer-by-layer

| # | Layer | What it does | Technology | Talks to |
|---|---|---|---|---|
| 1 | **Presentation** | Responsive pages, maps, 3D farm preview, forms, result display and error messages | React, Vite, React Router, Tailwind, Leaflet, Three.js | Firebase Auth, API Gateway |
| 2 | **Identity** | Registration, sign-in, issues Firebase ID tokens | Firebase Authentication | Frontend, Gateway |
| 3 | **Edge / Gateway** | Single entry point; verifies Firebase ID token; CORS; rate limiting; routing; circuit breaking | Spring Cloud Gateway, Firebase Admin SDK, Resilience4j, Redis | All services |
| 4 | **Service discovery & config** | Services find each other; central profile-based configuration | Eureka, Spring Cloud Config | Every service |
| 5 | **Domain services** | Business logic for crop, soil, plant health, farm planning, prices, assistant, feedback | Spring Boot, Spring Web, Spring Security, Bean Validation | Gateway, ML, DB, Kafka, AI providers |
| 6 | **ML inference** | Loads ONNX crop models + label maps; validates feature order; returns predictions | ONNX Runtime Java | crop-service |
| 7 | **External integration** | Vision/LLM providers and market data, with timeouts, retries and clear "unavailable" errors | Spring WebClient / Spring AI, Resilience4j | OpenRouter, data.gov.in |
| 8 | **Messaging** | Asynchronous jobs and notifications; decouples slow image analysis from HTTP requests | Apache Kafka (KRaft), Spring Kafka, DLT topics, outbox pattern | Domain services, notification-service |
| 9 | **Persistence** | Relational records, caches, feedback documents, images | PostgreSQL + Flyway, Redis, Firestore, object storage | Domain services |
| 10 | **Observability** | Health, metrics, traces, structured logs with correlation IDs | Actuator, Micrometer, Prometheus, Grafana, OpenTelemetry, Zipkin | All services |
| 11 | **Delivery** | Build, test, containerize, deploy | Maven, Docker, docker-compose, GitHub Actions, Kubernetes (optional) | — |

### 2.3 Request flows

**Crop recommendation (synchronous)**

1. User enters N, P, K, temperature, humidity, pH, rainfall, category.
2. Frontend → Gateway (`POST /api/crop/recommend`) with Firebase token.
3. Gateway verifies token, routes to `crop-service`.
4. `crop-service` validates (pH 0–14, etc.), calls `ml-inference-service` (or in-process ONNX).
5. Result returned; `crop.recommendation.completed` event published to Kafka.
6. Interface displays recommendation or a clear "model unavailable" message.

**Image analysis (asynchronous)**

1. User uploads image → Gateway → `plant-health-service`.
2. Service validates type/size, stores image, returns **202 Accepted + `jobId`**.
3. Event `plant.image.uploaded` published.
4. Worker consumer calls the vision provider (circuit breaker + timeout).
5. Result saved; `disease.assessment.completed` published.
6. Frontend receives the result via SSE or polling `GET /api/jobs/{jobId}`.

**Feedback**

1. Authenticated user submits rating/suggestion/bug → Gateway → `auth-feedback-service`.
2. Token already verified; service validates and writes to Firestore (`platformFeedback`).
3. `feedback.submitted` event published for notifications.

---

## 3. Technology Stack

| Layer | Technologies | Version guidance |
|---|---|---|
| Language / runtime | Java | 21 (LTS) |
| Framework | Spring Boot, Spring Web, Spring WebFlux (gateway/WebClient) | 3.5.x |
| Cloud | Spring Cloud Gateway, Eureka, Config Server | 2025.0.x release train |
| Security | Spring Security, Firebase Admin Java SDK | latest stable |
| Data access | Spring Data JPA, Hibernate, Flyway, PostgreSQL | PostgreSQL 16 |
| Cache | Redis, Spring Data Redis | Redis 7 |
| Messaging | Apache Kafka (KRaft), Spring Kafka | Kafka 3.7+ |
| ML | ONNX Runtime Java (`com.microsoft.onnxruntime:onnxruntime`) | 1.19+ |
| Data utils | Tablesaw, Apache Commons Math | latest stable |
| AI providers | Spring AI or WebClient → OpenRouter | — |
| Resilience | Resilience4j (circuit breaker, retry, bulkhead, time limiter) | 2.x |
| Mapping / boilerplate | MapStruct, Lombok | — |
| API docs | springdoc-openapi | 2.x |
| Observability | Actuator, Micrometer, Prometheus, Grafana, OpenTelemetry, Zipkin | — |
| Testing | JUnit 5, Mockito, Testcontainers, WireMock, REST Assured | — |
| Build / CI | Maven (multi-module), GitHub Actions, Docker | — |
| Frontend (unchanged) | React, Vite, React Router, Tailwind, Leaflet, Three.js, React Three Fiber | — |
| Hosting | Vercel (frontend), Docker host / Render / Kubernetes (backend) | verify before claiming live deployment |

> Confirm exact versions against Spring Boot's dependency management when you generate the project; pin them in the parent POM.

---

## 4. Repository Structure

```
krishi-ai-java/
├── pom.xml                         # parent POM (dependencyManagement, plugins)
├── README.md
├── frontend/                       # React + Vite (unchanged; update env URLs)
├── common/                         # shared DTOs, error model, Kafka event records
├── gateway/
├── discovery-server/
├── config-server/
├── services/
│   ├── auth-feedback-service/
│   ├── crop-service/
│   ├── soil-fertilizer-service/
│   ├── plant-health-service/
│   ├── farm-planner-service/
│   ├── market-price-service/
│   ├── assistant-service/
│   ├── ml-inference-service/
│   └── notification-service/
├── ml-export/
│   ├── export_onnx.py              # one-time joblib -> ONNX conversion
│   └── requirements.txt
├── deploy/
│   ├── docker-compose.yml
│   ├── prometheus.yml
│   └── k8s/                        # optional
├── docs/                           # Postman collection, diagrams
└── .github/workflows/ci.yml
```

---

## 5. Service Catalogue

| Service | Port | Responsibility | Report section |
|---|---|---|---|
| `gateway` | 8080 | Token check, CORS, routing, rate limit | 4.1, 4.5 |
| `discovery-server` | 8761 | Eureka registry | 4.1 |
| `config-server` | 8888 | Central configuration | 7.4 |
| `auth-feedback-service` | 8081 | User profile, authenticated feedback → Firestore | 3.2 FR1, FR7 |
| `crop-service` | 8082 | Crop recommendation, accuracy endpoint, rotation plans | 5.1, 5.2 |
| `soil-fertilizer-service` | 8083 | Soil observations, fertilizer scanner, NPK/fertilizer calculators | 6.1, 6.2 |
| `plant-health-service` | 8084 | Plant ID, flower/vegetable disease, plant doctor | 6.3 |
| `farm-planner-service` | 8085 | Digital Farm Twin geometry, irrigation planner | 5.3, 5.4 |
| `market-price-service` | 8086 | data.gov.in mandi prices, cache, scheduled refresh | 5.5 |
| `assistant-service` | 8087 | Agricultural chatbot, local knowledge-base fallback | 6.4 |
| `ml-inference-service` | 8088 | ONNX crop model hosting | 5.1 |
| `notification-service` | 8089 | Kafka consumer: email / push / WebSocket | — |

---

## 6. Endpoint Migration Map

Fill this table from your actual `backend/` (Express) and `api/` (FastAPI) routers **before coding**. Keep paths and JSON shapes unchanged.

| Old service | Old route | New service | New controller method | Status |
|---|---|---|---|---|
| FastAPI | `POST /api/crop/predict` (TODO verify) | crop-service | `CropController.recommend` | ☐ |
| FastAPI | crop accuracy endpoint (TODO) | crop-service | `CropController.accuracy` | ☐ |
| FastAPI | rotation plan (TODO) | crop-service | `RotationController.plan` | ☐ |
| FastAPI | soil image / info (TODO) | soil-fertilizer-service | `SoilController.analyze` | ☐ |
| FastAPI | fertilizer scanner (TODO) | soil-fertilizer-service | `FertilizerController.scan` | ☐ |
| FastAPI | NPK calculator (TODO) | soil-fertilizer-service | `CalculatorController.npk` | ☐ |
| FastAPI | plant identify / disease / doctor (TODO) | plant-health-service | `PlantController.*` | ☐ |
| FastAPI | mandi prices (TODO) | market-price-service | `PriceController.list` | ☐ |
| FastAPI | chatbot (TODO) | assistant-service | `ChatController.ask` | ☐ |
| Express | authenticated feedback | auth-feedback-service | `FeedbackController.submit` | ☐ |
| Express | marketplace / admin routes (TODO review) | auth-feedback-service or new service | — | ☐ |
| Both | health check | every service | Actuator `/actuator/health` | ☐ |

> The draft notes that marketplace write and administrator routes need an authorization review. Apply role checks (`FARMER`, `ADMIN`) with `@PreAuthorize` in the Java version and test them.

---

## 7. Kafka Event Design

| Topic | Producer | Consumer(s) | Payload (key fields) |
|---|---|---|---|
| `crop.recommendation.completed` | crop-service | notification-service, analytics | requestId, userId, category, topCrop, modelVersion, timestamp |
| `plant.image.uploaded` | plant-health-service | plant-health worker | jobId, userId, imageRef, analysisType |
| `disease.assessment.completed` | plant-health-service | notification-service | jobId, userId, status, summary |
| `soil.image.uploaded` | soil-fertilizer-service | soil worker | jobId, userId, imageRef |
| `price.updated` | market-price-service | notification-service | commodity, market, price, date |
| `feedback.submitted` | auth-feedback-service | notification-service | feedbackId, userId, type, rating |
| `notification.requested` | any | notification-service | userId, channel, templateId, params |
| `*.DLT` | Kafka error handler | ops | original record + error |

Conventions: partition key = `userId` (preserves per-user ordering); idempotent producers (`enable.idempotence=true`, `acks=all`); consumers use retry with exponential backoff, then dead-letter topic; use the **outbox pattern** for events that must not be lost when the DB write succeeds.

---

## 8. Data Design

| Entity | Fields | Store |
|---|---|---|
| UserProfile | firebaseUid, name, email, farmDetails | Firebase + PostgreSQL (optional mirror) |
| PlatformFeedback | userId, type, rating, message, pagePath, createdAt | Firestore `platformFeedback` |
| CropAnalysisRequest | id, userId, N, P, K, temp, humidity, pH, rainfall, category, result, modelVersion, createdAt | PostgreSQL (`crop` schema) — persistence is new; the old API did not imply it |
| ImageJob | jobId, userId, type, imageRef, status, resultJson, createdAt | PostgreSQL + Redis (status cache) |
| FarmPlan | userId, boundaryGeoJson, spacing, layout | PostgreSQL (`planner` schema) |
| MandiPriceSnapshot | commodity, market, price, date, fetchedAt | Redis cache + PostgreSQL |
| OutboxEvent | id, topic, key, payload, sentAt | PostgreSQL |

Use **one schema (or database) per service** and Flyway migrations per service (`db/migration/V1__init.sql`).

---

## 9. ML Model Migration (joblib → ONNX)

Java cannot load `.joblib` files. Convert once in Python, then run in Java.

### 9.1 `ml-export/export_onnx.py`

```python
"""One-time export of category-specific crop models to ONNX.
Adjust FEATURES / paths to match your existing training code."""
import json, pathlib, joblib
from skl2onnx import convert_sklearn
from skl2onnx.common.data_types import FloatTensorType

FEATURES = ["N", "P", "K", "temperature", "humidity", "ph", "rainfall"]  # TODO: confirm order
MODEL_DIR = pathlib.Path("api/models")          # TODO: your model directory
OUT_DIR = pathlib.Path("services/ml-inference-service/src/main/resources/models")
OUT_DIR.mkdir(parents=True, exist_ok=True)

for model_path in MODEL_DIR.glob("*_model.joblib"):          # TODO: match your naming
    category = model_path.stem.replace("_model", "")
    model = joblib.load(model_path)
    encoder = joblib.load(MODEL_DIR / f"{category}_encoder.joblib")  # TODO: match naming

    onnx_model = convert_sklearn(
        model,
        initial_types=[("input", FloatTensorType([None, len(FEATURES)]))],
        options={id(model): {"zipmap": False}},
    )
    (OUT_DIR / f"{category}.onnx").write_bytes(onnx_model.SerializeToString())
    labels = {int(i): str(c) for i, c in enumerate(encoder.classes_)}
    (OUT_DIR / f"{category}.labels.json").write_text(json.dumps(labels, indent=2))
    print("exported", category)
```

**Verify equivalence:** for a set of test rows, compare scikit-learn predictions with ONNX Runtime predictions (Python) before moving on. Record mismatches. If a model cannot be converted, keep it behind a small Python container and call it via WebClient — document this in the report.

### 9.2 `requirements.txt` (export only)

```
scikit-learn
skl2onnx
onnxruntime
joblib
numpy
```

---

## 10. Core Java Code

### 10.1 Parent `pom.xml`

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 https://maven.apache.org/xsd/maven-4.0.0.xsd">
  <modelVersion>4.0.0</modelVersion>

  <parent>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-parent</artifactId>
    <version>3.5.0</version> <!-- pin to the latest 3.5.x you verify -->
    <relativePath/>
  </parent>

  <groupId>com.krishiai</groupId>
  <artifactId>krishi-ai-parent</artifactId>
  <version>1.0.0</version>
  <packaging>pom</packaging>

  <properties>
    <java.version>21</java.version>
    <spring-cloud.version>2025.0.0</spring-cloud.version> <!-- verify compatibility with your Boot version -->
    <onnxruntime.version>1.19.2</onnxruntime.version>
    <springdoc.version>2.8.5</springdoc.version>
    <mapstruct.version>1.6.3</mapstruct.version>
    <firebase-admin.version>9.4.3</firebase-admin.version>
  </properties>

  <modules>
    <module>common</module>
    <module>discovery-server</module>
    <module>config-server</module>
    <module>gateway</module>
    <module>services/auth-feedback-service</module>
    <module>services/crop-service</module>
    <module>services/soil-fertilizer-service</module>
    <module>services/plant-health-service</module>
    <module>services/farm-planner-service</module>
    <module>services/market-price-service</module>
    <module>services/assistant-service</module>
    <module>services/ml-inference-service</module>
    <module>services/notification-service</module>
  </modules>

  <dependencyManagement>
    <dependencies>
      <dependency>
        <groupId>org.springframework.cloud</groupId>
        <artifactId>spring-cloud-dependencies</artifactId>
        <version>${spring-cloud.version}</version>
        <type>pom</type>
        <scope>import</scope>
      </dependency>
      <dependency>
        <groupId>com.microsoft.onnxruntime</groupId>
        <artifactId>onnxruntime</artifactId>
        <version>${onnxruntime.version}</version>
      </dependency>
      <dependency>
        <groupId>org.springdoc</groupId>
        <artifactId>springdoc-openapi-starter-webmvc-ui</artifactId>
        <version>${springdoc.version}</version>
      </dependency>
      <dependency>
        <groupId>com.google.firebase</groupId>
        <artifactId>firebase-admin</artifactId>
        <version>${firebase-admin.version}</version>
      </dependency>
      <dependency>
        <groupId>org.mapstruct</groupId>
        <artifactId>mapstruct</artifactId>
        <version>${mapstruct.version}</version>
      </dependency>
    </dependencies>
  </dependencyManagement>
</project>
```

### 10.2 Common module — shared error model and events

```java
// common/src/main/java/com/krishiai/common/error/ApiError.java
package com.krishiai.common.error;

import java.time.Instant;
import java.util.List;

public record ApiError(
        Instant timestamp,
        int status,
        String code,          // e.g. VALIDATION_ERROR, SERVICE_UNAVAILABLE
        String message,
        String path,
        List<String> details) {}
```

```java
// common/src/main/java/com/krishiai/common/events/CropRecommendationCompleted.java
package com.krishiai.common.events;

import java.time.Instant;

public record CropRecommendationCompleted(
        String requestId,
        String userId,
        String category,
        String topCrop,
        String modelVersion,
        Instant timestamp) {}
```

```java
// common/src/main/java/com/krishiai/common/events/ImageJobEvent.java
package com.krishiai.common.events;

public record ImageJobEvent(
        String jobId,
        String userId,
        String analysisType,   // PLANT_ID, DISEASE, SOIL, FERTILIZER_LABEL
        String imageRef,
        java.time.Instant timestamp) {}
```

```java
// common/src/main/java/com/krishiai/common/error/GlobalExceptionHandler.java
package com.krishiai.common.error;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.*;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import java.time.Instant;
import java.util.List;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> validation(MethodArgumentNotValidException ex, HttpServletRequest req) {
        List<String> details = ex.getBindingResult().getFieldErrors().stream()
                .map(f -> f.getField() + ": " + f.getDefaultMessage()).toList();
        return build(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "Invalid input", req, details);
    }

    @ExceptionHandler(ServiceUnavailableException.class)
    public ResponseEntity<ApiError> unavailable(ServiceUnavailableException ex, HttpServletRequest req) {
        return build(HttpStatus.SERVICE_UNAVAILABLE, "SERVICE_UNAVAILABLE", ex.getMessage(), req, List.of());
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiError> generic(Exception ex, HttpServletRequest req) {
        return build(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR", "Unexpected error", req, List.of());
    }

    private ResponseEntity<ApiError> build(HttpStatus s, String code, String msg,
                                           HttpServletRequest req, List<String> details) {
        return ResponseEntity.status(s)
                .body(new ApiError(Instant.now(), s.value(), code, msg, req.getRequestURI(), details));
    }
}
```

```java
// common/src/main/java/com/krishiai/common/error/ServiceUnavailableException.java
package com.krishiai.common.error;

public class ServiceUnavailableException extends RuntimeException {
    public ServiceUnavailableException(String message) { super(message); }
}
```

### 10.3 Gateway — Firebase token verification

`gateway/src/main/resources/application.yml`

```yaml
server:
  port: 8080
spring:
  application:
    name: gateway
  cloud:
    gateway:
      globalcors:
        cors-configurations:
          '[/**]':
            allowedOrigins: ${FRONTEND_ORIGIN:http://localhost:5173}
            allowedMethods: [GET, POST, PUT, DELETE, OPTIONS]
            allowedHeaders: "*"
      routes:
        - id: crop
          uri: lb://crop-service
          predicates: [Path=/api/crop/**]
        - id: soil
          uri: lb://soil-fertilizer-service
          predicates: [Path=/api/soil/**, /api/fertilizer/**]
        - id: plant
          uri: lb://plant-health-service
          predicates: [Path=/api/plant/**, /api/jobs/**]
        - id: planner
          uri: lb://farm-planner-service
          predicates: [Path=/api/farm/**, /api/irrigation/**]
        - id: prices
          uri: lb://market-price-service
          predicates: [Path=/api/prices/**]
        - id: assistant
          uri: lb://assistant-service
          predicates: [Path=/api/chat/**]
        - id: feedback
          uri: lb://auth-feedback-service
          predicates: [Path=/api/feedback/**, /api/users/**]
eureka:
  client:
    service-url:
      defaultZone: ${EUREKA_URL:http://localhost:8761/eureka}
management:
  endpoints:
    web:
      exposure:
        include: health,info,prometheus
```

```java
// gateway/src/main/java/com/krishiai/gateway/FirebaseAuthFilter.java
package com.krishiai.gateway;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseToken;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.util.List;

@Component
public class FirebaseAuthFilter implements GlobalFilter, Ordered {

    // Routes that do not need a token (adjust to match current public behaviour)
    private static final List<String> PUBLIC_PREFIXES =
            List.of("/api/prices", "/actuator", "/v3/api-docs", "/swagger-ui");

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        String path = exchange.getRequest().getURI().getPath();
        if (PUBLIC_PREFIXES.stream().anyMatch(path::startsWith)
                || "OPTIONS".equals(exchange.getRequest().getMethod().name())) {
            return chain.filter(exchange);
        }

        String header = exchange.getRequest().getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
        if (header == null || !header.startsWith("Bearer ")) {
            exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
            return exchange.getResponse().setComplete();
        }
        String idToken = header.substring(7);

        // Firebase Admin is blocking -> run on boundedElastic
        return Mono.fromCallable(() -> FirebaseAuth.getInstance().verifyIdToken(idToken))
                .subscribeOn(Schedulers.boundedElastic())
                .flatMap((FirebaseToken t) -> {
                    var mutated = exchange.getRequest().mutate()
                            .header("X-User-Id", t.getUid())
                            .header("X-User-Email", t.getEmail() == null ? "" : t.getEmail())
                            .build();
                    return chain.filter(exchange.mutate().request(mutated).build());
                })
                .onErrorResume(e -> {
                    exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
                    return exchange.getResponse().setComplete();
                });
    }

    @Override
    public int getOrder() { return -1; }
}
```

```java
// gateway/src/main/java/com/krishiai/gateway/FirebaseConfig.java
package com.krishiai.gateway;

import com.google.auth.oauth2.GoogleCredentials;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

import java.io.FileInputStream;

@Configuration
public class FirebaseConfig {

    @Value("${firebase.credentials-path}")   // env: FIREBASE_CREDENTIALS_PATH
    private String credentialsPath;

    @PostConstruct
    void init() throws Exception {
        if (FirebaseApp.getApps().isEmpty()) {
            try (var in = new FileInputStream(credentialsPath)) {
                FirebaseApp.initializeApp(FirebaseOptions.builder()
                        .setCredentials(GoogleCredentials.fromStream(in)).build());
            }
        }
    }
}
```

> Downstream services trust `X-User-Id` only because they are **not exposed publicly** (reachable only through the gateway / internal network). Enforce this with network policy; for defense in depth also re-verify a signed internal JWT.

### 10.4 crop-service

`pom.xml` (key dependencies)

```xml
<dependencies>
  <dependency><groupId>org.springframework.boot</groupId><artifactId>spring-boot-starter-web</artifactId></dependency>
  <dependency><groupId>org.springframework.boot</groupId><artifactId>spring-boot-starter-validation</artifactId></dependency>
  <dependency><groupId>org.springframework.boot</groupId><artifactId>spring-boot-starter-data-jpa</artifactId></dependency>
  <dependency><groupId>org.springframework.boot</groupId><artifactId>spring-boot-starter-actuator</artifactId></dependency>
  <dependency><groupId>org.springframework.kafka</groupId><artifactId>spring-kafka</artifactId></dependency>
  <dependency><groupId>org.springframework.cloud</groupId><artifactId>spring-cloud-starter-netflix-eureka-client</artifactId></dependency>
  <dependency><groupId>com.microsoft.onnxruntime</groupId><artifactId>onnxruntime</artifactId></dependency>
  <dependency><groupId>org.flywaydb</groupId><artifactId>flyway-core</artifactId></dependency>
  <dependency><groupId>org.flywaydb</groupId><artifactId>flyway-database-postgresql</artifactId></dependency>
  <dependency><groupId>org.postgresql</groupId><artifactId>postgresql</artifactId><scope>runtime</scope></dependency>
  <dependency><groupId>org.springdoc</groupId><artifactId>springdoc-openapi-starter-webmvc-ui</artifactId></dependency>
  <dependency><groupId>com.krishiai</groupId><artifactId>common</artifactId><version>${project.version}</version></dependency>
</dependencies>
```

Request / response DTOs (Pydantic → Bean Validation; **confirm ranges against your Pydantic models**)

```java
// crop-service/src/main/java/com/krishiai/crop/dto/CropRequest.java
package com.krishiai.crop.dto;

import jakarta.validation.constraints.*;

public record CropRequest(
        @NotNull @DecimalMin("0") Double nitrogen,      // kg/ha
        @NotNull @DecimalMin("0") Double phosphorus,    // kg/ha
        @NotNull @DecimalMin("0") Double potassium,     // kg/ha
        @NotNull @DecimalMin("-10") @DecimalMax("60") Double temperature,  // °C (TODO confirm)
        @NotNull @DecimalMin("0") @DecimalMax("100") Double humidity,      // %
        @NotNull @DecimalMin("0") @DecimalMax("14") Double ph,             // 0-14
        @NotNull @DecimalMin("0") Double rainfall,                         // mm
        @NotBlank String category) {}
```

```java
// crop-service/src/main/java/com/krishiai/crop/dto/CropResponse.java
package com.krishiai.crop.dto;

import java.util.List;

public record CropResponse(
        String recommendedCrop,
        List<Alternative> alternatives,
        String category,
        String modelVersion,
        String disclaimer) {

    public record Alternative(String crop, double probability) {}
}
```

ONNX-backed model service

```java
// crop-service/src/main/java/com/krishiai/crop/ml/CropModelService.java
package com.krishiai.crop.ml;

import ai.onnxruntime.*;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.krishiai.common.error.ServiceUnavailableException;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.stereotype.Service;

import java.io.InputStream;
import java.util.*;

@Service
public class CropModelService {

    private final OrtEnvironment env = OrtEnvironment.getEnvironment();
    private final Map<String, OrtSession> sessions = new HashMap<>();
    private final Map<String, Map<Integer, String>> labels = new HashMap<>();
    private final ObjectMapper mapper = new ObjectMapper();

    @Value("${crop.model-version:v1}")
    private String modelVersion;

    @PostConstruct
    void load() throws Exception {
        var resolver = new PathMatchingResourcePatternResolver();
        for (Resource r : resolver.getResources("classpath:models/*.onnx")) {
            String category = Objects.requireNonNull(r.getFilename()).replace(".onnx", "");
            try (InputStream in = r.getInputStream()) {
                sessions.put(category, env.createSession(in.readAllBytes(), new OrtSession.SessionOptions()));
            }
            Resource lab = resolver.getResource("classpath:models/" + category + ".labels.json");
            try (InputStream in = lab.getInputStream()) {
                labels.put(category, mapper.readValue(in, new TypeReference<Map<Integer, String>>() {}));
            }
        }
    }

    public Prediction predict(String category, float[] features) {
        OrtSession session = sessions.get(category.toLowerCase());
        if (session == null) {
            throw new ServiceUnavailableException(
                    "Crop model for category '" + category + "' is not installed.");
        }
        try (OnnxTensor input = OnnxTensor.createTensor(env, new float[][]{features});
             OrtSession.Result out = session.run(Map.of("input", input))) {

            long[] predicted = (long[]) out.get(0).getValue();
            String top = labels.get(category.toLowerCase()).get((int) predicted[0]);

            List<CropAlt> alts = new ArrayList<>();
            if (out.size() > 1) {   // probabilities output (zipmap disabled) -> float[][]
                float[][] probs = (float[][]) out.get(1).getValue();
                var map = labels.get(category.toLowerCase());
                for (int i = 0; i < probs[0].length; i++) {
                    alts.add(new CropAlt(map.get(i), probs[0][i]));
                }
                alts.sort(Comparator.comparingDouble(CropAlt::probability).reversed());
            }
            return new Prediction(top, alts.stream().limit(3).toList(), modelVersion);
        } catch (OrtException e) {
            throw new ServiceUnavailableException("Model inference failed: " + e.getMessage());
        }
    }

    @PreDestroy
    void close() throws OrtException {
        for (var s : sessions.values()) s.close();
    }

    public record CropAlt(String crop, double probability) {}
    public record Prediction(String topCrop, List<CropAlt> alternatives, String modelVersion) {}
}
```

Business service, Kafka producer and controller

```java
// crop-service/src/main/java/com/krishiai/crop/service/CropRecommendationService.java
package com.krishiai.crop.service;

import com.krishiai.common.events.CropRecommendationCompleted;
import com.krishiai.crop.dto.*;
import com.krishiai.crop.ml.CropModelService;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.UUID;

@Service
public class CropRecommendationService {

    private static final String TOPIC = "crop.recommendation.completed";
    private static final String DISCLAIMER =
            "Preliminary decision support. Confirm with local measurements and expert advice.";

    private final CropModelService model;
    private final KafkaTemplate<String, Object> kafka;

    public CropRecommendationService(CropModelService model, KafkaTemplate<String, Object> kafka) {
        this.model = model;
        this.kafka = kafka;
    }

    public CropResponse recommend(String userId, CropRequest r) {
        // Feature order MUST match the training order used in export_onnx.py
        float[] features = {
                r.nitrogen().floatValue(), r.phosphorus().floatValue(), r.potassium().floatValue(),
                r.temperature().floatValue(), r.humidity().floatValue(),
                r.ph().floatValue(), r.rainfall().floatValue()};

        var p = model.predict(r.category(), features);

        // Event publishing must never break the user's response
        try {
            kafka.send(TOPIC, userId, new CropRecommendationCompleted(
                    UUID.randomUUID().toString(), userId, r.category(),
                    p.topCrop(), p.modelVersion(), Instant.now()));
        } catch (Exception ignored) { /* log + metric in real code */ }

        return new CropResponse(
                p.topCrop(),
                p.alternatives().stream()
                        .map(a -> new CropResponse.Alternative(a.crop(), a.probability())).toList(),
                r.category(), p.modelVersion(), DISCLAIMER);
    }
}
```

```java
// crop-service/src/main/java/com/krishiai/crop/web/CropController.java
package com.krishiai.crop.web;

import com.krishiai.crop.dto.*;
import com.krishiai.crop.service.CropRecommendationService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/crop")
public class CropController {

    private final CropRecommendationService service;

    public CropController(CropRecommendationService service) { this.service = service; }

    @PostMapping("/recommend")
    public CropResponse recommend(@RequestHeader(value = "X-User-Id", defaultValue = "anonymous") String userId,
                                  @Valid @RequestBody CropRequest request) {
        return service.recommend(userId, request);
    }
}
```

`application.yml`

```yaml
server:
  port: 8082
spring:
  application:
    name: crop-service
  datasource:
    url: ${DB_URL:jdbc:postgresql://localhost:5432/krishi_crop}
    username: ${DB_USER:krishi}
    password: ${DB_PASSWORD:change-me}
  jpa:
    hibernate:
      ddl-auto: validate
  kafka:
    bootstrap-servers: ${KAFKA_BOOTSTRAP:localhost:9092}
    producer:
      acks: all
      key-serializer: org.apache.kafka.common.serialization.StringSerializer
      value-serializer: org.springframework.kafka.support.serializer.JsonSerializer
      properties:
        enable.idempotence: true
        spring.json.add.type.headers: false
eureka:
  client:
    service-url:
      defaultZone: ${EUREKA_URL:http://localhost:8761/eureka}
management:
  endpoints:
    web:
      exposure:
        include: health,info,prometheus
crop:
  model-version: v1
```

### 10.5 plant-health-service — asynchronous image analysis

```java
// plant-health-service/.../web/PlantController.java
package com.krishiai.plant.web;

import com.krishiai.plant.service.ImageJobService;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;
import java.util.Set;

@RestController
@RequestMapping("/api")
public class PlantController {

    private static final Set<String> ALLOWED = Set.of("image/jpeg", "image/png", "image/webp");
    private static final long MAX_BYTES = 5 * 1024 * 1024;

    private final ImageJobService jobs;

    public PlantController(ImageJobService jobs) { this.jobs = jobs; }

    @PostMapping(value = "/plant/{type}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> submit(@RequestHeader("X-User-Id") String userId,
                                    @PathVariable String type,        // identify | disease | doctor
                                    @RequestParam("image") MultipartFile image) {
        if (image.isEmpty() || !ALLOWED.contains(image.getContentType()) || image.getSize() > MAX_BYTES) {
            return ResponseEntity.badRequest().body(Map.of(
                    "code", "INVALID_IMAGE",
                    "message", "Upload a JPEG, PNG or WebP image up to 5 MB."));   // maps to test T04
        }
        String jobId = jobs.submit(userId, type, image);
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(Map.of("jobId", jobId, "status", "QUEUED"));
    }

    @GetMapping("/jobs/{jobId}")
    public ResponseEntity<?> status(@PathVariable String jobId) {
        return jobs.find(jobId)
                .<ResponseEntity<?>>map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }
}
```

```java
// plant-health-service/.../kafka/ImageJobConsumer.java
package com.krishiai.plant.kafka;

import com.krishiai.common.events.ImageJobEvent;
import com.krishiai.plant.service.VisionClient;
import com.krishiai.plant.service.ImageJobService;
import org.springframework.kafka.annotation.DltHandler;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.annotation.RetryableTopic;
import org.springframework.retry.annotation.Backoff;
import org.springframework.stereotype.Component;

@Component
public class ImageJobConsumer {

    private final VisionClient vision;
    private final ImageJobService jobs;

    public ImageJobConsumer(VisionClient vision, ImageJobService jobs) {
        this.vision = vision; this.jobs = jobs;
    }

    @RetryableTopic(attempts = "4", backoff = @Backoff(delay = 2000, multiplier = 2.0))
    @KafkaListener(topics = "plant.image.uploaded", groupId = "plant-health-worker")
    public void handle(ImageJobEvent event) {
        jobs.markProcessing(event.jobId());
        String result = vision.analyze(event.analysisType(), event.imageRef());  // circuit breaker inside
        jobs.complete(event.jobId(), result);
    }

    @DltHandler
    public void dead(ImageJobEvent event) {
        jobs.fail(event.jobId(), "Analysis service unavailable. Please try again later."); // maps to T08
    }
}
```

```java
// plant-health-service/.../service/VisionClient.java
package com.krishiai.plant.service;

import com.krishiai.common.error.ServiceUnavailableException;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.timelimiter.annotation.TimeLimiter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

import java.time.Duration;

@Component
public class VisionClient {

    private final WebClient client;
    private final String apiKey;

    public VisionClient(WebClient.Builder builder,
                        @Value("${openrouter.base-url:https://openrouter.ai/api/v1}") String baseUrl,
                        @Value("${openrouter.api-key:}") String apiKey) {
        this.client = builder.baseUrl(baseUrl).build();
        this.apiKey = apiKey;
    }

    @CircuitBreaker(name = "vision", fallbackMethod = "fallback")
    public String analyze(String type, String imageRef) {
        if (apiKey.isBlank()) {
            throw new ServiceUnavailableException("Vision provider is not configured.");
        }
        // TODO: build the provider request exactly as your Python code does (model name, prompt, image encoding)
        return client.post().uri("/chat/completions")
                .header("Authorization", "Bearer " + apiKey)
                .bodyValue(/* request body */ java.util.Map.of())
                .retrieve().bodyToMono(String.class)
                .block(Duration.ofSeconds(30));
    }

    String fallback(String type, String imageRef, Throwable t) {
        throw new ServiceUnavailableException("Image analysis service is currently unavailable.");
    }
}
```

### 10.6 market-price-service — data.gov.in with cache

```java
// market-price-service/.../service/MandiPriceService.java
package com.krishiai.price.service;

import com.krishiai.common.error.ServiceUnavailableException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

import java.time.Duration;

@Service
public class MandiPriceService {

    private final WebClient client;
    private final String apiKey;
    private final String resourceId;

    public MandiPriceService(WebClient.Builder builder,
                             @Value("${datagov.api-key:}") String apiKey,
                             @Value("${datagov.resource-id}") String resourceId) {
        this.client = builder.baseUrl("https://api.data.gov.in").build();
        this.apiKey = apiKey;
        this.resourceId = resourceId;     // TODO: copy the resource id used by your Python code
    }

    @Cacheable(cacheNames = "mandi", key = "#commodity + ':' + #state", unless = "#result == null")
    public String fetch(String commodity, String state) {
        if (apiKey.isBlank()) {                                       // maps to test T06
            throw new ServiceUnavailableException("Market price data is unavailable: API key not configured.");
        }
        return client.get()
                .uri(u -> u.path("/resource/" + resourceId)
                        .queryParam("api-key", apiKey)
                        .queryParam("format", "json")
                        .queryParam("filters[commodity]", commodity)
                        .queryParam("filters[state]", state)
                        .queryParam("limit", 100).build())
                .retrieve().bodyToMono(String.class)
                .block(Duration.ofSeconds(15));
    }
}
```

### 10.7 auth-feedback-service — authenticated feedback to Firestore

```java
// auth-feedback-service/.../web/FeedbackController.java
package com.krishiai.feedback.web;

import com.google.cloud.firestore.Firestore;
import com.google.firebase.cloud.FirestoreClient;
import com.krishiai.common.error.ServiceUnavailableException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/feedback")
public class FeedbackController {

    public record FeedbackRequest(
            @NotBlank @Pattern(regexp = "rating|suggestion|bug") String type,
            @Min(1) @Max(5) Integer rating,
            @NotBlank @Size(max = 2000) String message,
            @Size(max = 200) String pagePath) {}

    @PostMapping
    public ResponseEntity<Map<String, String>> submit(@RequestHeader("X-User-Id") String userId,
                                                      @Valid @RequestBody FeedbackRequest req) {
        try {
            Firestore db = FirestoreClient.getFirestore();
            Map<String, Object> doc = new HashMap<>();
            doc.put("userId", userId);
            doc.put("type", req.type());
            doc.put("rating", req.rating());
            doc.put("message", req.message());
            doc.put("pagePath", req.pagePath());
            doc.put("createdAt", Instant.now().toString());
            String id = db.collection("platformFeedback").add(doc).get().getId();
            return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("id", id));
        } catch (Exception e) {
            throw new ServiceUnavailableException("Feedback could not be stored right now.");  // maps to T05
        }
    }
}
```

### 10.8 Kafka topic provisioning (any producer service or a dedicated config)

```java
package com.krishiai.common.kafka;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaTopics {
    @Bean NewTopic cropCompleted()  { return TopicBuilder.name("crop.recommendation.completed").partitions(3).replicas(1).build(); }
    @Bean NewTopic plantUploaded()  { return TopicBuilder.name("plant.image.uploaded").partitions(3).replicas(1).build(); }
    @Bean NewTopic diseaseDone()    { return TopicBuilder.name("disease.assessment.completed").partitions(3).replicas(1).build(); }
    @Bean NewTopic soilUploaded()   { return TopicBuilder.name("soil.image.uploaded").partitions(3).replicas(1).build(); }
    @Bean NewTopic priceUpdated()   { return TopicBuilder.name("price.updated").partitions(1).replicas(1).build(); }
    @Bean NewTopic feedbackSubmit() { return TopicBuilder.name("feedback.submitted").partitions(1).replicas(1).build(); }
    @Bean NewTopic notifyRequested(){ return TopicBuilder.name("notification.requested").partitions(3).replicas(1).build(); }
}
```

### 10.9 Frontend change

Update only environment URLs:

```env
# frontend/.env.production
VITE_BACKEND_URL=https://api.your-domain.com      # now the Java gateway
VITE_CROP_API_URL=https://api.your-domain.com     # same gateway
```

For local development, point the Vite proxy `/api` to `http://localhost:8080`. For asynchronous image endpoints, the UI must handle `202 + jobId` and poll `GET /api/jobs/{jobId}` (or use SSE). This is the one frontend change beyond URLs.

---

## 11. Configuration and Secrets

| Variable | Used by | Notes |
|---|---|---|
| `FIREBASE_CREDENTIALS_PATH` | gateway, auth-feedback | Service-account JSON; never commit |
| `FRONTEND_ORIGIN` | gateway | CORS allowed origin |
| `OPENROUTER_API_KEY` | plant-health, soil-fertilizer, assistant | Server-side only |
| `DATAGOV_API_KEY`, `DATAGOV_RESOURCE_ID` | market-price | Required for live prices |
| `DB_URL`, `DB_USER`, `DB_PASSWORD` | services with PostgreSQL | One DB/schema per service |
| `REDIS_HOST`, `REDIS_PORT` | gateway, market-price | Rate limit and cache |
| `KAFKA_BOOTSTRAP` | all Kafka services | e.g. `kafka:9092` |
| `EUREKA_URL` | all | Registry address |

Never place secrets in `VITE_` variables. Use environment variables, Docker secrets, or Kubernetes Secrets.

---

## 12. Docker, Compose and CI

### 12.1 Dockerfile (per service, multi-stage, non-root)

```dockerfile
FROM eclipse-temurin:21-jdk AS build
WORKDIR /app
COPY . .
RUN ./mvnw -q -pl services/crop-service -am package -DskipTests

FROM eclipse-temurin:21-jre
RUN useradd -r -u 1001 krishi
WORKDIR /app
COPY --from=build /app/services/crop-service/target/*.jar app.jar
USER krishi
EXPOSE 8082
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "app.jar"]
```

### 12.2 `deploy/docker-compose.yml` (infrastructure + sample services)

```yaml
services:
  postgres:
    image: postgres:16
    environment:
      POSTGRES_USER: krishi
      POSTGRES_PASSWORD: ${DB_PASSWORD}
    ports: ["5432:5432"]
    volumes: [pgdata:/var/lib/postgresql/data]

  redis:
    image: redis:7
    ports: ["6379:6379"]

  kafka:
    image: apache/kafka:3.8.0
    ports: ["9092:9092"]
    environment:
      KAFKA_NODE_ID: 1
      KAFKA_PROCESS_ROLES: broker,controller
      KAFKA_LISTENERS: PLAINTEXT://:9092,CONTROLLER://:9093
      KAFKA_ADVERTISED_LISTENERS: PLAINTEXT://kafka:9092
      KAFKA_CONTROLLER_LISTENER_NAMES: CONTROLLER
      KAFKA_LISTENER_SECURITY_PROTOCOL_MAP: CONTROLLER:PLAINTEXT,PLAINTEXT:PLAINTEXT
      KAFKA_CONTROLLER_QUORUM_VOTERS: 1@kafka:9093
      KAFKA_OFFSETS_TOPIC_REPLICATION_FACTOR: 1

  zipkin:
    image: openzipkin/zipkin
    ports: ["9411:9411"]

  prometheus:
    image: prom/prometheus
    volumes: [./prometheus.yml:/etc/prometheus/prometheus.yml]
    ports: ["9090:9090"]

  grafana:
    image: grafana/grafana
    ports: ["3000:3000"]

  discovery-server:
    build: { context: .., dockerfile: deploy/Dockerfile.discovery }
    ports: ["8761:8761"]

  gateway:
    build: { context: .., dockerfile: deploy/Dockerfile.gateway }
    ports: ["8080:8080"]
    environment:
      EUREKA_URL: http://discovery-server:8761/eureka
      FIREBASE_CREDENTIALS_PATH: /run/secrets/firebase.json
    depends_on: [discovery-server, redis]

  crop-service:
    build: { context: .., dockerfile: deploy/Dockerfile.crop }
    environment:
      EUREKA_URL: http://discovery-server:8761/eureka
      KAFKA_BOOTSTRAP: kafka:9092
      DB_URL: jdbc:postgresql://postgres:5432/krishi_crop
      DB_USER: krishi
      DB_PASSWORD: ${DB_PASSWORD}
    depends_on: [postgres, kafka, discovery-server]

volumes:
  pgdata:
```

Add the remaining services the same way. Do not expose service ports publicly in production; only the gateway.

### 12.3 `.github/workflows/ci.yml`

```yaml
name: CI
on: [push, pull_request]
jobs:
  build:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - uses: actions/setup-java@v4
        with: { distribution: temurin, java-version: 21, cache: maven }
      - name: Build and test
        run: ./mvnw -B verify
      - uses: actions/setup-node@v4
        with: { node-version: 20 }
      - name: Frontend build and tests
        working-directory: frontend
        run: npm ci && npm test --if-present && npm run build
```

---

## 13. Testing Strategy

Port the current suites (the draft reports 22 frontend, 23 FastAPI and 3 Express tests). **Rerun all and record date and revision before quoting any numbers.**

| Report test | Java test approach |
|---|---|
| T01 valid sign-in | Gateway test with a mocked Firebase verifier → 200; no token → 401 |
| T02 invalid crop inputs | `@WebMvcTest` on `CropController`: pH 20 → 400 `VALIDATION_ERROR` |
| T03 valid crop inputs with models | Integration test with a small test `.onnx` model → 200; missing model → 503 |
| T04 invalid image | MockMvc multipart with `text/plain` → 400 `INVALID_IMAGE` |
| T05 authenticated feedback | Controller test with mocked Firestore; storage failure → 503; real Firestore verified manually |
| T06 mandi prices without key | `MandiPriceService` with blank key → 503 clear message |
| T07 phone/desktop layout | Manual or Playwright (frontend); record browsers and screenshots |
| T08 provider disabled | WireMock returns 500 / timeout → circuit breaker → "service unavailable" job state |

Additional test layers:

```java
// Example: crop validation test
@WebMvcTest(CropController.class)
class CropControllerTest {
    @Autowired MockMvc mvc;
    @MockBean CropRecommendationService service;

    @Test
    void rejectsPhOutOfRange() throws Exception {
        mvc.perform(post("/api/crop/recommend")
                .contentType("application/json")
                .content("""
                  {"nitrogen":90,"phosphorus":42,"potassium":43,
                   "temperature":24,"humidity":80,"ph":20,"rainfall":200,"category":"cereal"}"""))
           .andExpect(status().isBadRequest())
           .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }
}
```

- **Integration:** Testcontainers for PostgreSQL, Kafka and Redis.
- **Contract:** compare responses to recorded old FastAPI/Express responses for the same inputs.
- **Model equivalence:** same test rows through scikit-learn and ONNX; record any difference.
- **Model evaluation (report 8.4):** use independent data not used for training; the dataset in-sample agreement is not field accuracy.
- **Performance:** measure with k6 or JMeter; report numbers only after measurement.

---

## 14. Step-by-Step Migration Checklist

**Phase 0 — Inventory**
- [ ] List every FastAPI router and Express route (method, path, request, response, auth).
- [ ] Save sample request/response JSON for each (contract baseline).
- [ ] List model files, encoders, dataset, env variables, third-party calls.

**Phase 1 — Foundation**
- [ ] Parent POM, `common` module, global exception handler.
- [ ] `discovery-server`, `config-server`.
- [ ] `gateway` with Firebase filter, CORS, routes.
- [ ] `docker-compose` with PostgreSQL, Redis, Kafka, Zipkin, Prometheus, Grafana.

**Phase 2 — ML**
- [ ] Run `export_onnx.py`; verify ONNX vs scikit-learn predictions.
- [ ] Implement `CropModelService`; document any non-convertible model.

**Phase 3 — Services (one at a time)**
- [ ] auth-feedback-service
- [ ] crop-service (+ rotation, accuracy endpoint)
- [ ] soil-fertilizer-service (calculators first, then image scanner)
- [ ] plant-health-service (async jobs)
- [ ] farm-planner-service
- [ ] market-price-service
- [ ] assistant-service (LLM + knowledge-base fallback)
- [ ] notification-service

**Phase 4 — Hardening**
- [ ] `@PreAuthorize` role checks on marketplace/admin routes; authorization review.
- [ ] Rate limiting, Resilience4j settings, request size limits.
- [ ] Review CORS, Firestore rules, secrets, data retention.

**Phase 5 — Verification**
- [ ] Contract tests against old API responses.
- [ ] Full test run; record date, revision, environment.
- [ ] Frontend: update URLs; handle `202 + jobId` for image flows.
- [ ] Capture real screenshots for Chapter 9.

**Phase 6 — Cutover**
- [ ] Run old and new backends in parallel; compare.
- [ ] Switch frontend env vars; keep old backend as fallback briefly.
- [ ] Decommission Python/Node services; archive in `legacy/`.

---

## 15. Report Updates

| Report location | Change |
|---|---|
| Abstract, Section 1.5 | Replace "Express and Node.js" and "Python FastAPI" with Java Spring Boot microservices and Kafka |
| Table 3.1 Technology stack | Use Section 3 of this guide |
| Figure 4.1 Web system architecture | Use the Mermaid diagram in Section 2.1 (export as image) |
| Section 4.3 Data flow | Add the asynchronous image-analysis flow (Section 2.3) |
| Table 4.1 Data entities | Add ImageJob, CropAnalysisRequest persistence (new behaviour) |
| Section 4.5 Security | Describe gateway token verification and role checks |
| Chapter 7 | New repository layout, configuration table (Section 11), Docker deployment |
| Section 8.2 | Replace test counts with Java suite results after rerun |
| Section 8.4 | Document ONNX equivalence check and independent model evaluation |

Keep the report's honesty rules: do not claim measured accuracy, live deployment, or field outcomes until evidence exists.

---

## 16. Limitations and Risks

- **Model conversion:** some scikit-learn pipelines (custom transformers) may not convert cleanly to ONNX. Test early.
- **Behavioural differences:** pandas/NumPy preprocessing must be reproduced exactly in Java (feature order, scaling, encoding).
- **Scope size:** nine services plus infrastructure is large for a student project. A reasonable reduced version: gateway + auth-feedback + crop + plant-health + market-price + notification, with soil, planner and assistant folded into one `farm-services` module.
- **Operational cost:** Kafka, PostgreSQL, Redis, and observability tools need more memory than the old two-service setup.
- **Security:** trusting `X-User-Id` requires that services are unreachable except via the gateway.
- **Unverified items:** every **TODO** in this guide (endpoint paths, Pydantic ranges, model names, provider request format, data.gov.in resource id) must be taken from your existing code.

---

*Generated as a planning and implementation guide. Verify all dependency versions and compatibility (Spring Boot ↔ Spring Cloud ↔ Kafka client) when you generate the project.*

---

## 17. Implemented Spring Boot Backend Status (`springboot_backend/`)

A unified **Java 21 + Spring Boot 3.5.4** REST backend has been implemented in `springboot_backend/` consolidating the Node/Express (`backend/`) and Python/FastAPI (`api/`) endpoints onto a single REST service on port `8080`:

- **Pure-Java ML & Algorithms (no Python runtime required at inference time):**
  - `RandomForestClassifierModel` (`field_crops`) and `RbfSvmClassifierModel` (`vegetables`, `flowers`) exported via `springboot_backend/scripts/export_models.py` into `src/main/resources/models/*.json.gz`.
  - `DecisionTreeRegressor` (CART variance reduction) across the 23 commodity CSVs (`src/main/resources/data/crops/*.csv`) for `/api/prices/overview`, `/api/prices/commodity`, and `/api/priceprediction/*`.
  - `RandomForestRegressor` + `RandomForestTextClassifier` for soil health scoring (`/api/soil-health`), fertilizer prediction (`/api/fertilizer-recommendation`, `/api/fertilizer/predict`), RGB soil image classification (`/api/soil-image-analysis`), and crop rotation (`/api/croprecommendation/recommend`, `/api/croprotation/*`).
  - `RagKnowledgeBaseService` (TF-IDF unigram/bigram cosine similarity over `src/main/resources/knowledge_base/*.md`) backing `/api/chatbot` and `/api/chatbot/chat` with external LLM completion and local KB fallback.
  - Apache PDFBox OCR (`/api/soil-test/ocr`) and PDF report generation (`/api/disease-report/pdf`).
- **Dual Persistence & Security:**
  - PostgreSQL via `DATABASE_URL`/`DB_URL` with H2 PostgreSQL-mode fallback for zero-setup local development and tests.
  - Firebase Admin ID token + HMAC JWT verification (`AuthFilter`), BCrypt password hashing, and `@PreAuthorize` role enforcement (`/api/admin/**`, `/api/nursery/admin/**`, `/api/feedback/**`, `/api/user/**`, `/api/rent/order`, `/api/crop/save`, `/api/crop/history/**`).
- **Frontend Integration (`frontend/`):**
  - UI components, JSX markup, and styling remain unchanged; API base URLs and Vite `/api` proxy (`frontend/vite.config.js`, `frontend/.env.sample`, `AuthPage.jsx`, `ResendVerification.jsx`, `Discussions.jsx`, `Contact.jsx`) now target `http://localhost:8080` (`VITE_BACKEND_URL`).
