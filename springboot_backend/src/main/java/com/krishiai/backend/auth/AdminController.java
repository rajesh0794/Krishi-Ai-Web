package com.krishiai.backend.auth;

import com.krishiai.backend.security.AuthPrincipal;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final AuthService authService;

    public AdminController(AuthService authService) {
        this.authService = authService;
    }

    @GetMapping("/users")
    public ResponseEntity<Map<String, Object>> listUsers(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int limit) {
        return ResponseEntity.ok(authService.listUsers(page, limit));
    }

    @PutMapping("/users/{id}/role")
    public ResponseEntity<Map<String, Object>> changeRole(@AuthenticationPrincipal AuthPrincipal principal,
                                                          @PathVariable Long id,
                                                          @RequestBody Map<String, String> body) {
        String role = body.get("role");
        UserEntity updated = authService.updateUserRole(principal, id, role);
        return ResponseEntity.ok(Map.of("message", "Role updated successfully", "user", updated));
    }

    @DeleteMapping("/users/{id}")
    public ResponseEntity<Map<String, String>> removeUser(@AuthenticationPrincipal AuthPrincipal principal,
                                                          @PathVariable Long id) {
        authService.deleteUserByAdmin(principal, id);
        return ResponseEntity.ok(Map.of("message", "User deleted successfully"));
    }
}
