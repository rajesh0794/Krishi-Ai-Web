package com.krishiai.backend.auth;

import com.krishiai.backend.security.AuthPrincipal;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/user")
public class UserController {

    private final AuthService authService;

    public UserController(AuthService authService) {
        this.authService = authService;
    }

    @GetMapping("/profile")
    public ResponseEntity<UserEntity> getProfile(@AuthenticationPrincipal AuthPrincipal principal) {
        return ResponseEntity.ok(authService.resolveOrProvisionUser(principal));
    }

    @PutMapping("/profile")
    public ResponseEntity<Map<String, Object>> updateProfile(@AuthenticationPrincipal AuthPrincipal principal,
                                                             @RequestBody Map<String, Object> body) {
        UserEntity updated = authService.updateProfile(principal, body);
        return ResponseEntity.ok(Map.of("message", "Profile updated", "user", updated));
    }

    @DeleteMapping("/account")
    public ResponseEntity<Map<String, String>> deleteAccount(@AuthenticationPrincipal AuthPrincipal principal) {
        authService.deleteAccount(principal);
        return ResponseEntity.ok(Map.of("message", "Account deleted"));
    }
}
