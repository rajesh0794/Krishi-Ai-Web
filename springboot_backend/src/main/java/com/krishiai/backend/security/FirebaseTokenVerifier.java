package com.krishiai.backend.security;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseToken;
import com.krishiai.backend.config.FirebaseConfig;
import org.springframework.stereotype.Service;

@Service
public class FirebaseTokenVerifier {

    private final FirebaseConfig firebaseConfig;

    public FirebaseTokenVerifier(FirebaseConfig firebaseConfig) {
        this.firebaseConfig = firebaseConfig;
    }

    public AuthPrincipal verify(String idToken) throws Exception {
        if (!firebaseConfig.isReady()) {
            throw new IllegalStateException("Firebase Admin SDK not initialized");
        }
        FirebaseToken decoded = FirebaseAuth.getInstance().verifyIdToken(idToken);
        Object claimRole = decoded.getClaims() != null ? decoded.getClaims().get("role") : null;
        String role = claimRole instanceof String s && !s.isBlank() ? s : "farmer";
        String name = decoded.getName() != null && !decoded.getName().isBlank()
                ? decoded.getName()
                : (decoded.getEmail() != null ? decoded.getEmail() : "Farmer");
        return new AuthPrincipal(decoded.getUid(), null, decoded.getEmail(), name, role, "firebase");
    }
}
