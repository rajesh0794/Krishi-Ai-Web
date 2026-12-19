package com.krishiai.backend.security;

import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Authenticates requests carrying Bearer Firebase ID tokens or Krishi-AI JWT tokens.
 * Leaves anonymous requests unauthenticated so Spring Security decides per endpoint.
 */
@Component
public class AuthFilter extends OncePerRequestFilter {

    private final FirebaseTokenVerifier firebaseTokenVerifier;
    private final JwtService jwtService;

    public AuthFilter(FirebaseTokenVerifier firebaseTokenVerifier, JwtService jwtService) {
        this.firebaseTokenVerifier = firebaseTokenVerifier;
        this.jwtService = jwtService;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (header != null && header.startsWith("Bearer ")) {
            String token = header.substring(7).trim();
            if (!token.isEmpty()) {
                AuthPrincipal principal = authenticateToken(token);
                if (principal != null) {
                    String normalizedRole = "ROLE_" + (principal.role() == null ? "FARMER" : principal.role().toUpperCase());
                    var auth = new UsernamePasswordAuthenticationToken(
                            principal,
                            null,
                            List.of(new SimpleGrantedAuthority(normalizedRole))
                    );
                    SecurityContextHolder.getContext().setAuthentication(auth);
                }
            }
        }
        filterChain.doFilter(request, response);
    }

    private AuthPrincipal authenticateToken(String token) {
        // 1. Try Firebase ID token first
        try {
            return firebaseTokenVerifier.verify(token);
        } catch (Exception ignored) {
            // Fall through to local JWT verification
        }

        // 2. Try Krishi-AI local HMAC JWT
        try {
            Claims claims = jwtService.parseAndVerify(token);
            String id = claims.get("id", String.class);
            if (id == null || id.isBlank()) {
                id = claims.getSubject();
            }
            Long numericId = null;
            try {
                if (id != null) {
                    numericId = Long.parseLong(id);
                }
            } catch (NumberFormatException ignored) {
            }
            String role = claims.get("role", String.class);
            String name = claims.get("name", String.class);
            String email = claims.get("email", String.class);
            return new AuthPrincipal(id, numericId, email, name, role != null ? role : "farmer", "jwt");
        } catch (Exception ignored) {
            return null;
        }
    }
}
