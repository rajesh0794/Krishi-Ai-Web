package com.krishiai.backend.security;

import java.security.Principal;

public record AuthPrincipal(
        String uid,
        Long numericId,
        String email,
        String name,
        String role,
        String provider
) implements Principal {

    @Override
    public String getName() {
        return uid;
    }

    public String effectiveUserId() {
        if (uid != null && !uid.isBlank()) {
            return uid;
        }
        return numericId != null ? String.valueOf(numericId) : "anonymous";
    }
}
