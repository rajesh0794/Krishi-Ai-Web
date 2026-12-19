package com.krishiai.backend.auth;

import com.krishiai.backend.config.AppProperties;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class AuthController {

    private final AuthService authService;
    private final AppProperties properties;

    public AuthController(AuthService authService, AppProperties properties) {
        this.authService = authService;
        this.properties = properties;
    }

    public record SignupRequest(String firstName, String lastName, String email, String password, String username) {}
    public record SigninRequest(String email, String password) {}
    public record ResendRequest(String email) {}

    @PostMapping("/api/auth/signup")
    public ResponseEntity<Map<String, Object>> signup(@RequestBody SignupRequest req) {
        authService.register(req.firstName(), req.lastName(), req.email(), req.password(), req.username());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(Map.of("message", "Registration successful. Verify your email."));
    }

    @PostMapping("/api/auth/signin")
    public ResponseEntity<Map<String, Object>> signin(@RequestBody SigninRequest req) {
        return ResponseEntity.ok(authService.login(req.email(), req.password()));
    }

    @GetMapping("/api/auth/verify-account")
    public ResponseEntity<Map<String, Object>> verifyAccount(@RequestParam("token") String token) {
        authService.verifyAccount(token);
        return ResponseEntity.ok(Map.of("message", "Account verified successfully."));
    }

    @PostMapping({"/api/auth/resend-verify-email", "/auth/resend-verify-email"})
    public ResponseEntity<Map<String, Object>> resendVerifyEmail(@RequestBody ResendRequest req) {
        authService.resendVerification(req.email());
        return ResponseEntity.ok(Map.of("message", "Verification email sent successfully."));
    }

    @GetMapping({"/api/auth/google", "/api/oauth/google", "/api/auth/google/callback", "/api/oauth/google/callback"})
    public void googleOAuthRedirect(HttpServletResponse response) throws IOException {
        response.sendRedirect(properties.getFrontendUrl() + "/login");
    }
}
