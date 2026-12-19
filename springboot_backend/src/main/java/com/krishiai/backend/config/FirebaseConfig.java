package com.krishiai.backend.config;

import com.google.auth.oauth2.GoogleCredentials;
import com.google.cloud.firestore.Firestore;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import com.google.firebase.cloud.FirestoreClient;
import jakarta.annotation.PostConstruct;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Initializes Firebase Admin SDK using:
 * 1) krishi.firebase.credentials-path / FIREBASE_CREDENTIALS_PATH
 * 2) Local backend service-account JSON if present
 * 3) Environment variables (FIREBASE_PROJECT_ID, FIREBASE_CLIENT_EMAIL, FIREBASE_PRIVATE_KEY)
 */
@Service
public class FirebaseConfig {

    private static final Logger log = LoggerFactory.getLogger(FirebaseConfig.class);
    private final AppProperties properties;
    private volatile boolean initializedWithCredentials = false;

    public FirebaseConfig(AppProperties properties) {
        this.properties = properties;
    }

    @PostConstruct
    public void init() {
        try {
            AppProperties.Firebase fb = properties.getFirebase();
            if (!fb.isEnabled()) {
                return;
            }
            if (!FirebaseApp.getApps().isEmpty()) {
                initializedWithCredentials = true;
                return;
            }
            Path credPath = resolveCredentialsPath(fb.getCredentialsPath());
            if (credPath != null) {
                try (InputStream in = Files.newInputStream(credPath)) {
                    FirebaseOptions options = FirebaseOptions.builder()
                            .setCredentials(GoogleCredentials.fromStream(in))
                            .setProjectId(fb.getProjectId())
                            .build();
                    FirebaseApp.initializeApp(options);
                    initializedWithCredentials = true;
                    log.info("Firebase Admin SDK initialized from credentials file");
                    return;
                }
            }
            if (fb.getClientEmail() != null && !fb.getClientEmail().isBlank()
                    && fb.getPrivateKey() != null && !fb.getPrivateKey().isBlank()) {
                String json = """
                        {
                          "type": "service_account",
                          "project_id": "%s",
                          "private_key": "%s",
                          "client_email": "%s"
                        }
                        """.formatted(
                        escapeJson(fb.getProjectId()),
                        escapeJson(fb.getPrivateKey().replace("\\n", "\n")),
                        escapeJson(fb.getClientEmail())
                );
                try (InputStream in = new ByteArrayInputStream(json.getBytes(StandardCharsets.UTF_8))) {
                    FirebaseOptions options = FirebaseOptions.builder()
                            .setCredentials(GoogleCredentials.fromStream(in))
                            .setProjectId(fb.getProjectId())
                            .build();
                    FirebaseApp.initializeApp(options);
                    initializedWithCredentials = true;
                    log.info("Firebase Admin SDK initialized from environment variables");
                    return;
                }
            }
            log.warn("Firebase credentials not configured — running with local fallback stores for Firestore features");
        } catch (Exception ex) {
            log.warn("Firebase Admin initialization skipped: {}", ex.getMessage());
        }
    }

    public boolean isReady() {
        return initializedWithCredentials && !FirebaseApp.getApps().isEmpty();
    }

    public Firestore firestoreOrNull() {
        if (!isReady()) {
            return null;
        }
        try {
            return FirestoreClient.getFirestore();
        } catch (Exception ex) {
            log.warn("Firestore unavailable: {}", ex.getMessage());
            return null;
        }
    }

    public String addServerDocument(String collection, java.util.Map<String, Object> fields) throws Exception {
        Firestore db = firestoreOrNull();
        if (db == null) {
            return null;
        }
        java.util.Map<String, Object> doc = new java.util.HashMap<>(fields);
        doc.put("createdAt", com.google.cloud.firestore.FieldValue.serverTimestamp());
        return db.collection(collection).add(doc).get().getId();
    }

    private Path resolveCredentialsPath(String configured) {
        if (configured != null && !configured.isBlank()) {
            Path p = Path.of(configured.trim());
            if (Files.isRegularFile(p)) {
                return p;
            }
        }
        for (Path candidate : List.of(
                Path.of("service-account.json"),
                Path.of("config", "service-account.json"),
                Path.of("backend", "config", "service-account.json"),
                Path.of("..", "backend", "config", "service-account.json")
        )) {
            if (Files.isRegularFile(candidate)) {
                return candidate;
            }
        }
        return null;
    }

    private static String escapeJson(String value) {
        return value == null ? "" : value.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n");
    }
}
