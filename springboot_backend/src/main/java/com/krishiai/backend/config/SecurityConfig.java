package com.krishiai.backend.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.krishiai.backend.common.error.ApiError;
import com.krishiai.backend.security.AiRateLimitFilter;
import com.krishiai.backend.security.AuthFilter;
import jakarta.servlet.http.HttpServletResponse;
import java.util.Arrays;
import java.util.List;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource(AppProperties properties) {
        CorsConfiguration config = new CorsConfiguration();
        String originsRaw = properties.getCorsOrigins();
        if (originsRaw == null || originsRaw.isBlank() || "*".equals(originsRaw.trim())) {
            config.setAllowedOriginPatterns(List.of("*"));
        } else {
            List<String> origins = Arrays.stream(originsRaw.split(","))
                    .map(String::trim)
                    .filter(s -> !s.isEmpty())
                    .toList();
            config.setAllowedOrigins(origins);
        }
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("*"));
        config.setAllowCredentials(false);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, AuthFilter authFilter,
                                                   AiRateLimitFilter aiRateLimitFilter,
                                                   @Qualifier("corsConfigurationSource") CorsConfigurationSource corsSource,
                                                   ObjectMapper objectMapper) throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable)
                .cors(cors -> cors.configurationSource(corsSource))
                .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(eh -> eh
                        .authenticationEntryPoint((req, res, ex) -> {
                            res.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                            res.setContentType(MediaType.APPLICATION_JSON_VALUE);
                            objectMapper.writeValue(res.getOutputStream(),
                                    ApiError.of(401, "UNAUTHORIZED", "No token provided or invalid token", req.getRequestURI(), List.of()));
                        })
                        .accessDeniedHandler((req, res, ex) -> {
                            res.setStatus(HttpServletResponse.SC_FORBIDDEN);
                            res.setContentType(MediaType.APPLICATION_JSON_VALUE);
                            objectMapper.writeValue(res.getOutputStream(),
                                    ApiError.of(403, "FORBIDDEN", "Access denied", req.getRequestURI(), List.of()));
                        })
                )
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        // Public health, docs, auth, AI & intelligence endpoints
                        .requestMatchers("/", "/api/health", "/docs", "/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**", "/actuator/**").permitAll()
                        .requestMatchers("/api/auth/**", "/auth/**", "/api/oauth/**").permitAll()
                        .requestMatchers("/api/croprecommendation/**", "/api/croprotation/**", "/api/croprotationplan/**", "/api/cropidentification/**").permitAll()
                        .requestMatchers("/api/crop/predict", "/api/crop/recommend", "/api/rotation/**").permitAll()
                        .requestMatchers("/api/prices/**", "/api/priceprediction/**").permitAll()
                        .requestMatchers("/api/chatbot/**", "/api/disease-chatbot/**").permitAll()
                        .requestMatchers("/api/soil/**", "/api/soil-test/**", "/api/soil-health/**", "/api/soil-image-analysis/**", "/api/soil-vision/**", "/api/soil-quality/**").permitAll()
                        .requestMatchers("/api/fertilizer-recommendation/**", "/api/fertilizer/**").permitAll()
                        .requestMatchers("/api/plant-identification/**", "/api/disease-detection/**", "/api/disease-severity/**", "/api/treatment-recommendation/**", "/api/disease-prevention/**", "/api/disease-report/**", "/api/disease-history/**").permitAll()
                        .requestMatchers("/api/disease/**", "/api/paddy/**", "/api/sugarcane/**", "/api/mushroom/**", "/api/seed/**", "/api/irrigation/**").permitAll()
                        .requestMatchers("/api/soil-labs", "/api/ee-shops", "/api/farmer-news", "/api/contactus").permitAll()
                        .requestMatchers("/api/shop/**", "/api/rent/products", "/api/market/**", "/api/discussions/**").permitAll()
                        // Nursery public browsing + seed
                        .requestMatchers(HttpMethod.GET,
                                "/api/nursery/search", "/api/nursery/suggestions", "/api/nursery/smart-search",
                                "/api/nursery/home", "/api/nursery/categories", "/api/nursery/crops",
                                "/api/nursery/crops/*", "/api/nursery/map", "/api/nursery/reviews/*",
                                "/api/nursery/detail/*", "/api/nursery/plants/search"
                        ).permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/nursery/seed").permitAll()
                        // Protected routes (Firebase token or JWT required)
                        .requestMatchers("/api/feedback/**").authenticated()
                        .requestMatchers("/api/user/**").authenticated()
                        .requestMatchers("/api/crop/save", "/api/crop/history/**").authenticated()
                        .requestMatchers("/api/rent/order").authenticated()
                        .requestMatchers("/api/admin/**").hasRole("ADMIN")
                        .requestMatchers("/api/nursery/admin/**").hasRole("ADMIN")
                        .requestMatchers("/api/nursery/**").authenticated()
                        .anyRequest().permitAll()
                )
                .addFilterBefore(authFilter, UsernamePasswordAuthenticationFilter.class)
                .addFilterAfter(aiRateLimitFilter, AuthFilter.class);
        return http.build();
    }
}
