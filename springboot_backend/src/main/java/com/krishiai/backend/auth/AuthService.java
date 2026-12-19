package com.krishiai.backend.auth;

import com.krishiai.backend.common.error.ApiException;
import com.krishiai.backend.security.AuthPrincipal;
import com.krishiai.backend.security.JwtService;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private static final Set<String> VALID_ROLES = Set.of("admin", "farmer", "vendor", "customer", "nursery", "agent");

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(UserRepository users, PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Transactional
    public UserEntity register(String firstName, String lastName, String email, String password, String username) {
        if (firstName == null || firstName.isBlank() || lastName == null || lastName.isBlank()
                || email == null || email.isBlank() || password == null || password.isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "All fields are required");
        }
        if (password.length() < 6) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "Password must be at least 6 characters");
        }
        String normalizedEmail = email.trim().toLowerCase();
        if (users.findByEmailIgnoreCase(normalizedEmail).isPresent()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "USER_EXISTS", "User already exists");
        }

        String candidateUsername = (username != null && !username.isBlank())
                ? username.trim()
                : normalizedEmail.split("@")[0];
        if (users.findByUsernameIgnoreCase(candidateUsername).isPresent()) {
            candidateUsername = candidateUsername + "_" + System.currentTimeMillis();
        }

        UserEntity entity = new UserEntity();
        entity.setFirstName(firstName.trim());
        entity.setLastName(lastName.trim());
        entity.setEmail(normalizedEmail);
        entity.setUsername(candidateUsername);
        entity.setPassword(passwordEncoder.encode(password));
        entity.setRole("customer");
        entity.setVerified(true);
        entity.setVerificationToken(UUID.randomUUID().toString().replace("-", ""));
        entity.setVerificationTokenExpires(Instant.now().plus(1, ChronoUnit.HOURS));
        return users.save(entity);
    }

    public Map<String, Object> login(String email, String password) {
        if (email == null || email.isBlank() || password == null || password.isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "Email and password are required");
        }
        UserEntity user = users.findByEmailIgnoreCase(email.trim())
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", "User not found"));
        if (user.getPassword() == null || !passwordEncoder.matches(password, user.getPassword())) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", "Invalid credentials");
        }

        String idStr = String.valueOf(user.getId());
        String accessToken = jwtService.generateAccessToken(idStr, user.getRole(), user.getFirstName(), user.getEmail());
        String refreshToken = jwtService.generateRefreshToken(idStr);

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("message", "Login successful");
        response.put("accessToken", accessToken);
        response.put("refreshToken", refreshToken);
        response.put("user", Map.of(
                "id", user.getId(),
                "email", user.getEmail(),
                "username", user.getUsername(),
                "role", user.getRole()
        ));
        return response;
    }

    @Transactional
    public void verifyAccount(String token) {
        if (token == null || token.isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_TOKEN", "Verification token is required");
        }
        UserEntity user = users.findByVerificationToken(token.trim())
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "INVALID_TOKEN", "Invalid or expired verification link."));
        user.setVerified(true);
        user.setVerificationToken(null);
        users.save(user);
    }

    @Transactional
    public void resendVerification(String email) {
        if (email == null || email.isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "Email is required");
        }
        users.findByEmailIgnoreCase(email.trim()).ifPresent(user -> {
            user.setVerificationToken(UUID.randomUUID().toString().replace("-", ""));
            user.setVerificationTokenExpires(Instant.now().plus(1, ChronoUnit.HOURS));
            users.save(user);
        });
    }

    @Transactional
    public UserEntity resolveOrProvisionUser(AuthPrincipal principal) {
        if (principal.numericId() != null) {
            return users.findById(principal.numericId())
                    .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", "User not found"));
        }
        if (principal.uid() != null) {
            var byUid = users.findByFirebaseUid(principal.uid());
            if (byUid.isPresent()) {
                return byUid.get();
            }
        }
        if (principal.email() != null && !principal.email().isBlank()) {
            var byEmail = users.findByEmailIgnoreCase(principal.email());
            if (byEmail.isPresent()) {
                return byEmail.get();
            }
        }

        // Provision a local profile row for Firebase-authenticated users
        UserEntity created = new UserEntity();
        String fullName = principal.name() != null ? principal.name().trim() : "Farmer";
        String[] parts = fullName.split("\\s+", 2);
        created.setFirstName(parts[0].isEmpty() ? "Farmer" : parts[0]);
        created.setLastName(parts.length > 1 ? parts[1] : "");
        String email = (principal.email() != null && !principal.email().isBlank())
                ? principal.email().toLowerCase()
                : principal.effectiveUserId() + "@firebase.krishiai.local";
        created.setEmail(email);
        String baseUsername = email.split("@")[0];
        if (users.findByUsernameIgnoreCase(baseUsername).isPresent()) {
            baseUsername = baseUsername + "_" + System.currentTimeMillis();
        }
        created.setUsername(baseUsername);
        created.setFirebaseUid(principal.uid());
        created.setRole(principal.role() != null ? principal.role() : "farmer");
        created.setVerified(true);
        return users.save(created);
    }

    @Transactional
    public UserEntity updateProfile(AuthPrincipal principal, Map<String, Object> updates) {
        UserEntity user = resolveOrProvisionUser(principal);
        if (updates.get("firstName") instanceof String s && !s.isBlank()) {
            user.setFirstName(s.trim());
        }
        if (updates.get("lastName") instanceof String s) {
            user.setLastName(s.trim());
        }
        if (updates.get("phone") instanceof String s) {
            user.setPhone(s.trim());
        }
        if (updates.get("address") instanceof String s) {
            user.setAddress(s.trim());
        }
        if (updates.get("profilePicture") instanceof String s && !s.isBlank()) {
            user.setProfilePicture(s.trim());
        }
        if (updates.get("email") instanceof String s && !s.isBlank()) {
            String nextEmail = s.trim().toLowerCase();
            users.findByEmailIgnoreCase(nextEmail).ifPresent(other -> {
                if (!other.getId().equals(user.getId())) {
                    throw new ApiException(HttpStatus.BAD_REQUEST, "DUPLICATE", "Email or username already in use");
                }
            });
            user.setEmail(nextEmail);
        }
        if (updates.get("username") instanceof String s && !s.isBlank()) {
            String nextUser = s.trim();
            users.findByUsernameIgnoreCase(nextUser).ifPresent(other -> {
                if (!other.getId().equals(user.getId())) {
                    throw new ApiException(HttpStatus.BAD_REQUEST, "DUPLICATE", "Email or username already in use");
                }
            });
            user.setUsername(nextUser);
        }
        return users.save(user);
    }

    @Transactional
    public void deleteAccount(AuthPrincipal principal) {
        UserEntity user = resolveOrProvisionUser(principal);
        users.delete(user);
    }

    public Map<String, Object> listUsers(int page, int limit) {
        int safePage = Math.max(1, page);
        int safeLimit = Math.max(1, Math.min(100, limit));
        var pageable = PageRequest.of(safePage - 1, safeLimit, Sort.by(Sort.Direction.DESC, "createdAt"));
        var res = users.findAll(pageable);
        return Map.of(
                "users", res.getContent(),
                "total", res.getTotalElements(),
                "page", safePage,
                "pages", res.getTotalPages()
        );
    }

    @Transactional
    public UserEntity updateUserRole(AuthPrincipal admin, Long targetId, String role) {
        if (admin.numericId() != null && admin.numericId().equals(targetId)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_ACTION", "Cannot change your own role");
        }
        if (role == null || !VALID_ROLES.contains(role.toLowerCase())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_ROLE", "Invalid role");
        }
        UserEntity user = users.findById(targetId)
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "NOT_FOUND", "User not found"));
        user.setRole(role.toLowerCase());
        return users.save(user);
    }

    @Transactional
    public void deleteUserByAdmin(AuthPrincipal admin, Long targetId) {
        if (admin.numericId() != null && admin.numericId().equals(targetId)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_ACTION", "Cannot delete your own account");
        }
        users.deleteById(targetId);
    }
}
