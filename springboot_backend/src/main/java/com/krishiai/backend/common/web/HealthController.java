package com.krishiai.backend.common.web;

import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class HealthController {

    @GetMapping("/")
    public String root() {
        return "Krishi-Ai Backend Running";
    }

    @GetMapping("/api/health")
    public Map<String, Object> health() {
        return Map.of(
                "status", "ok",
                "message", "Krishi-AI Spring Boot REST API is running"
        );
    }

    @GetMapping("/docs")
    public void docs(HttpServletResponse response) throws IOException {
        response.sendRedirect("/swagger-ui.html");
    }
}
