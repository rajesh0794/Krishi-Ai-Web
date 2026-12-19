package com.krishiai.backend.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

@Configuration
public class RestClientConfig {

    @Bean
    public RestClient.Builder restClientBuilder() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(10_000);
        factory.setReadTimeout(35_000);
        return RestClient.builder().requestFactory(factory);
    }

    @Bean
    public OpenAPI krishiOpenApi() {
        return new OpenAPI().info(new Info()
                .title("Krishi-AI Unified Java REST API")
                .version("3.0.0")
                .description("Complete Spring Boot 3.5 REST API consolidating agricultural ML, vision, RAG, mandi prices, nursery marketplace, and user services."));
    }
}
