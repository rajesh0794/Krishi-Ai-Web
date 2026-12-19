package com.krishiai.backend.config;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.env.EnvironmentPostProcessor;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;
import org.springframework.core.env.Profiles;

/**
 * Loads optional .env files from common Krishi-AI locations (without overriding real OS environment variables)
 * and maps DATABASE_URL (postgres://...) into Spring's datasource properties if provided.
 */
public class EnvDotenvLoader implements EnvironmentPostProcessor {

    @Override
    public void postProcessEnvironment(ConfigurableEnvironment environment, SpringApplication application) {
        if (environment.acceptsProfiles(Profiles.of("test"))) {
            return;
        }
        Map<String, Object> loaded = new LinkedHashMap<>();
        List<Path> candidates = List.of(
                Path.of(".env"),
                Path.of("springboot_backend", ".env"),
                Path.of("..", "api", ".env"),
                Path.of("..", "backend", ".env"),
                Path.of("..", ".env")
        );

        for (Path candidate : candidates) {
            if (Files.isRegularFile(candidate)) {
                parseDotenv(candidate, loaded);
            }
        }

        // Normalize PostgreSQL DATABASE_URL if set in env or .env and DB_URL is unset
        String dbUrl = environment.getProperty("DB_URL");
        if (dbUrl == null || dbUrl.isBlank()) {
            String rawDatabaseUrl = environment.getProperty("DATABASE_URL");
            if ((rawDatabaseUrl == null || rawDatabaseUrl.isBlank()) && loaded.get("DATABASE_URL") instanceof String s) {
                rawDatabaseUrl = s;
            }
            if (rawDatabaseUrl != null && (rawDatabaseUrl.startsWith("postgres://") || rawDatabaseUrl.startsWith("postgresql://"))) {
                mapPostgresUrl(rawDatabaseUrl, loaded);
            }
        }

        if (!loaded.isEmpty()) {
            environment.getPropertySources().addLast(new MapPropertySource("krishiDotenv", loaded));
        }
    }

    private void parseDotenv(Path file, Map<String, Object> target) {
        try {
            for (String rawLine : Files.readAllLines(file, StandardCharsets.UTF_8)) {
                String line = rawLine.trim();
                if (line.isEmpty() || line.startsWith("#")) {
                    continue;
                }
                if (line.startsWith("export ")) {
                    line = line.substring(7).trim();
                }
                int eq = line.indexOf('=');
                if (eq <= 0) {
                    continue;
                }
                String key = line.substring(0, eq).trim();
                String val = line.substring(eq + 1).trim();
                if ((val.startsWith("\"") && val.endsWith("\"")) || (val.startsWith("'") && val.endsWith("'"))) {
                    if (val.length() >= 2) {
                        val = val.substring(1, val.length() - 1);
                    }
                }
                if (!key.isEmpty() && !val.isEmpty()) {
                    target.putIfAbsent(key, val);
                }
            }
        } catch (IOException ignored) {
            // Best-effort .env loading
        }
    }

    private void mapPostgresUrl(String url, Map<String, Object> target) {
        try {
            String normalized = url.replaceFirst("^postgres(ql)?://", "http://");
            java.net.URI uri = java.net.URI.create(normalized);
            String host = uri.getHost();
            int port = uri.getPort() > 0 ? uri.getPort() : 5432;
            String path = uri.getPath() == null ? "/postgres" : uri.getPath();
            String query = uri.getQuery();
            String jdbc = "jdbc:postgresql://" + host + ":" + port + path + (query != null ? "?" + query : "");
            target.put("DB_URL", jdbc);
            if (uri.getUserInfo() != null) {
                String[] parts = uri.getUserInfo().split(":", 2);
                target.put("DB_USER", parts[0]);
                if (parts.length > 1) {
                    target.put("DB_PASSWORD", parts[1]);
                }
            }
        } catch (Exception ignored) {
            // Ignore malformed DATABASE_URL
        }
    }
}
