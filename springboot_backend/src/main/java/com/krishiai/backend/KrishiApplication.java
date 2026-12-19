package com.krishiai.backend;

import java.util.Arrays;
import javax.sql.DataSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.core.env.Environment;

@SpringBootApplication
public class KrishiApplication {

    private static final Logger log = LoggerFactory.getLogger(KrishiApplication.class);

    public static void main(String[] args) {
        SpringApplication.run(KrishiApplication.class, args);
    }

    @Bean
    ApplicationRunner persistenceGuardWarning(DataSource dataSource, Environment env) {
        return args -> {
            if (Arrays.asList(env.getActiveProfiles()).contains("test")) {
                return;
            }
            try (var conn = dataSource.getConnection()) {
                String url = conn.getMetaData().getURL();
                if (url != null && url.startsWith("jdbc:h2:")) {
                    log.warn("Using embedded H2 database ({}) — data is NOT persisted across restarts. Configure DATABASE_URL or DB_URL (PostgreSQL) for any deployment.", url);
                }
            } catch (Exception ignored) {
            }
        };
    }
}
