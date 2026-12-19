package com.krishiai.backend.tools;

import com.krishiai.backend.ai.LlmVisionClient;
import com.krishiai.backend.common.error.ApiException;
import com.krishiai.backend.common.error.ServiceUnavailableException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestClient;
import org.springframework.web.multipart.MultipartFile;

@RestController
public class ToolsController {

    private static final Map<String, String> RSS_FEEDS = Map.of(
            "latest", "https://agriculture.economictimes.indiatimes.com/rss/recentstories",
            "markets", "https://agriculture.economictimes.indiatimes.com/rss/markets-and-trade",
            "policy", "https://agriculture.economictimes.indiatimes.com/rss/policy-and-rural-economy",
            "inputs", "https://agriculture.economictimes.indiatimes.com/rss/inputs-and-supply-chains",
            "technology", "https://agriculture.economictimes.indiatimes.com/rss/agri-tech-and-innovation"
    );

    private final LlmVisionClient llmClient;
    private final RestClient restClient;

    public ToolsController(LlmVisionClient llmClient, RestClient.Builder builder) {
        this.llmClient = llmClient;
        this.restClient = builder.build();
    }

    public record LocationRequest(@NotBlank String location) {}

    public record IrrigationRequest(
            double temperature,
            double humidity,
            double moisture,
            Object soil_type,
            Object crop_type,
            String crop,
            double nitrogen,
            double potassium,
            double phosphorous
    ) {}

    @PostMapping("/api/soil-labs")
    public List<Map<String, Object>> soilLabs(@Valid @RequestBody LocationRequest req) {
        return fetchPlaces(req.location(),
                "Provide a JSON array of nearby soil testing labs for the specified location. "
                        + "Each object must contain: name, latitude (number), longitude (number), link (Google Maps URL). Location: ");
    }

    @PostMapping("/api/ee-shops")
    public List<Map<String, Object>> eeShops(@Valid @RequestBody LocationRequest req) {
        return fetchPlaces(req.location(),
                "Provide a JSON array of nearby electrical and electronics shops for agricultural motors/sensors for the specified location. "
                        + "Each object must contain: name, latitude (number), longitude (number), link (Google Maps URL). Location: ");
    }

    private List<Map<String, Object>> fetchPlaces(String location, String promptPrefix) {
        List<Map<String, Object>> msgs = List.of(Map.of("role", "user", "content", promptPrefix + location));
        String raw = null;
        if (llmClient.hasOpenAi()) {
            try {
                raw = llmClient.completeOpenAi("gpt-4o-mini", msgs, 700, 0.2, false);
            } catch (Exception ignored) {
            }
        }
        if ((raw == null || raw.isBlank()) && llmClient.hasOpenRouter()) {
            raw = llmClient.completeOpenRouterWithFallback(
                    List.of("openai/gpt-4o-mini", llmClient.getFreeVisionModel()), msgs, 700, 0.2, false);
        }
        if (raw == null || raw.isBlank()) {
            throw new ServiceUnavailableException("Location lookup requires OPENAI_API_KEY or OPENROUTER_API_KEY.");
        }
        return llmClient.parseJsonArray(raw);
    }

    @PostMapping("/api/irrigation/predict")
    public Map<String, String> predictIrrigation(@RequestBody IrrigationRequest req) {
        double moisture = req.moisture();
        double temp = req.temperature();
        double humidity = req.humidity();
        String recommendation;
        if (moisture < 25 || (temp > 34 && humidity < 45 && moisture < 40)) {
            recommendation = "High Irrigation Needed (Drip / Immediate Watering)";
        } else if (moisture < 50) {
            recommendation = "Moderate Irrigation Needed (Schedule Within 24h)";
        } else {
            recommendation = "Low Irrigation Needed (Soil Moisture Adequate)";
        }
        return Map.of("prediction", recommendation);
    }

    @PostMapping(value = "/api/seed/quality", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Map<String, Object> seedQuality(@RequestParam("file") MultipartFile file) throws Exception {
        if (file == null || file.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_IMAGE", "No file provided");
        }
        return Map.of(
                "class", "unavailable",
                "confidence", 0.0,
                "error", "Dedicated seed CNN model is not installed; consult local seed certification lab."
        );
    }

    @PostMapping({"/api/mushroom/predict", "/api/mushroom/edibility"})
    public Map<String, String> mushroomPredict(@RequestBody Map<String, String> body) {
        String odor = body.getOrDefault("odor", "").toLowerCase(Locale.ROOT);
        boolean toxicOdor = java.util.Set.of("foul", "creosote", "fishy", "musty", "pungent", "spicy", "f", "c", "y", "m", "p", "s")
                .contains(odor);
        String result = toxicOdor ? "Poisonous" : "Unknown - Do Not Consume Without Expert Verification";
        return Map.of("edibility", result, "prediction", result);
    }

    @GetMapping("/api/farmer-news")
    public ResponseEntity<String> farmerNews(@RequestParam(defaultValue = "latest") String category) {
        String feedUrl = RSS_FEEDS.get(category);
        if (feedUrl == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_CATEGORY", "Invalid category");
        }
        try {
            String xml = restClient.get()
                    .uri(feedUrl)
                    .header(HttpHeaders.ACCEPT, "application/rss+xml, application/xml, text/xml")
                    .retrieve()
                    .body(String.class);
            if (xml == null || !xml.toLowerCase(Locale.ROOT).contains("<rss")) {
                throw new IllegalStateException("Unexpected feed");
            }
            return ResponseEntity.ok()
                    .contentType(MediaType.parseMediaType("application/rss+xml;charset=UTF-8"))
                    .body(xml);
        } catch (Exception ex) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "FEED_UNAVAILABLE",
                    "Agriculture news is temporarily unavailable. Please try again later.");
        }
    }
}
