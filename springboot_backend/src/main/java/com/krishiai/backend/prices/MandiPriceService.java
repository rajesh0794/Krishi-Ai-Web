package com.krishiai.backend.prices;

import com.krishiai.backend.common.error.ApiException;
import com.krishiai.backend.common.error.ServiceUnavailableException;
import com.krishiai.backend.config.AppProperties;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;

@Service
public class MandiPriceService {

    private static final long CACHE_TTL_MS = 5 * 60 * 1000L;

    private final RestClient restClient;
    private final AppProperties properties;
    private final Map<String, CacheEntry> cache = new ConcurrentHashMap<>();

    public MandiPriceService(RestClient.Builder builder, AppProperties properties) {
        this.restClient = builder.build();
        this.properties = properties;
    }

    @SuppressWarnings("unchecked")
    public Map<String, Object> fetchMandiPrices(int offset, int limit, String commodity, String state) {
        String key = properties.getDatagov().getApiKey();
        String resource = properties.getDatagov().getMandiResourceId();
        if (key.isBlank()) {
            throw new ServiceUnavailableException(
                    "Government market data is not configured. Set DATA_GOV_IN_API_KEY on the API server.");
        }

        String cNorm = commodity == null ? "" : commodity.trim();
        String sNorm = state == null ? "" : state.trim();
        String cacheKey = offset + "|" + limit + "|" + cNorm + "|" + sNorm;
        CacheEntry cached = cache.get(cacheKey);
        if (cached != null && Instant.now().toEpochMilli() - cached.createdAtMs() < CACHE_TTL_MS) {
            return cached.payload();
        }

        UriComponentsBuilder uri = UriComponentsBuilder
                .fromUriString("https://api.data.gov.in/resource/" + resource)
                .queryParam("api-key", key)
                .queryParam("format", "json")
                .queryParam("offset", offset)
                .queryParam("limit", limit);
        if (!cNorm.isEmpty()) {
            uri.queryParam("filters[commodity]", cNorm);
        }
        if (!sNorm.isEmpty()) {
            uri.queryParam("filters[state]", sNorm);
        }

        try {
            Map<String, Object> payload = restClient.get()
                    .uri(uri.build().toUri())
                    .retrieve()
                    .body(Map.class);
            if (payload == null || !(payload.get("records") instanceof List<?> records)) {
                throw new IllegalStateException("Unexpected data response");
            }
            Map<String, Object> result = new java.util.LinkedHashMap<>();
            result.put("records", records);
            result.put("total", payload.get("total"));
            result.put("offset", offset);
            result.put("limit", limit);
            cache.put(cacheKey, new CacheEntry(Instant.now().toEpochMilli(), result));
            return result;
        } catch (Exception ex) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "UPSTREAM_UNAVAILABLE",
                    "The government market data service is unavailable or rejected the configured key or resource.");
        }
    }

    private record CacheEntry(long createdAtMs, Map<String, Object> payload) {}
}
