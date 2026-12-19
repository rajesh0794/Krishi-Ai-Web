package com.krishiai.backend.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.krishiai.backend.common.error.ApiError;
import com.krishiai.backend.config.AppProperties;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Instant;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedDeque;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Per-IP sliding-window rate limiter across public LLM/Vision endpoints
 * (beyond /api/chatbot, which enforces CHAT_RATE_LIMIT).
 */
@Component
public class AiRateLimitFilter extends OncePerRequestFilter {

    private static final List<String> LLM_PREFIXES = List.of(
            "/api/cropidentification/identify",
            "/api/cropidentification/chat",
            "/api/plant-identification",
            "/api/disease-detection",
            "/api/disease-severity",
            "/api/disease-chatbot",
            "/api/disease/predict",
            "/api/paddy/predict",
            "/api/sugarcane/predict",
            "/api/soil-labs",
            "/api/ee-shops",
            "/api/soil-vision/",
            "/api/soil-quality/observe",
            "/api/fertilizer-recommendation/scan"
    );

    private final AppProperties properties;
    private final ObjectMapper objectMapper;
    private final Map<String, Deque<Long>> windows = new ConcurrentHashMap<>();

    public AiRateLimitFilter(AppProperties properties, ObjectMapper objectMapper) {
        this.properties = properties;
        this.objectMapper = objectMapper;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        if ("POST".equalsIgnoreCase(request.getMethod()) && isRateLimitedPath(request.getRequestURI())) {
            String key = clientIp(request);
            if (isRateLimited(key)) {
                response.setStatus(429);
                response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                objectMapper.writeValue(response.getOutputStream(),
                        ApiError.of(429, "RATE_LIMITED",
                                "AI rate limit exceeded. Please wait and try again.",
                                request.getRequestURI(), List.of()));
                return;
            }
        }
        filterChain.doFilter(request, response);
    }

    private boolean isRateLimitedPath(String uri) {
        if (uri == null) return false;
        for (String prefix : LLM_PREFIXES) {
            if (uri.startsWith(prefix)) {
                return true;
            }
        }
        return false;
    }

    private boolean isRateLimited(String clientKey) {
        int limit = Math.max(1, properties.getAi().getAiRateLimitPerMinute());
        long now = Instant.now().toEpochMilli();
        long cutoff = now - 60_000L;
        Deque<Long> q = windows.computeIfAbsent(clientKey, k -> new ConcurrentLinkedDeque<>());
        synchronized (q) {
            while (!q.isEmpty() && q.peekFirst() < cutoff) {
                q.pollFirst();
            }
            if (q.size() >= limit) {
                return true;
            }
            q.addLast(now);
            return false;
        }
    }

    private static String clientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr() != null ? request.getRemoteAddr() : "unknown";
    }
}
