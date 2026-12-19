package com.krishiai.backend.soil;

import com.krishiai.backend.ai.LlmVisionClient;
import com.krishiai.backend.common.error.ApiException;
import com.krishiai.backend.common.error.ServiceUnavailableException;
import com.krishiai.backend.ml.RandomForestRegressor;
import com.krishiai.backend.ml.RandomForestTextClassifier;
import jakarta.annotation.PostConstruct;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
public class FertilizerService {

    private static final int MAX_BYTES = 10 * 1024 * 1024;
    private static final Set<String> ALLOWED_TYPES = Set.of("image/jpeg", "image/jpg", "image/png", "image/webp");
    private static final List<String> SCAN_FIELDS = List.of(
            "name", "category", "npk", "manufacturer", "expiry", "label_instructions",
            "suitable_crops", "soil_conditions", "benefits", "application_methods",
            "safety", "overuse_risks", "uncertainties"
    );

    private static final Map<String, String[]> FERT_NOTES = Map.of(
            "Urea", new String[]{"Chemical", "High nitrogen content. Apply in splits for better efficiency."},
            "DAP", new String[]{"Chemical", "Provides both N and P. Apply basal at sowing time."},
            "MOP", new String[]{"Chemical", "High potassium content. Best applied with irrigation."},
            "SSP", new String[]{"Chemical", "Also provides sulfur. Good for acidic soils."},
            "NPK_Complex", new String[]{"Chemical", "Balanced NPK. Convenient for general application."},
            "Organic_Compost", new String[]{"Organic", "Improves soil structure. Apply 2 weeks before sowing."}
    );

    private static final List<Map<String, String>> DEFAULT_SCHEDULE = List.of(
            Map.of("stage", "Basal (at sowing)", "instruction", "Apply full P and K, and 50% of recommended N"),
            Map.of("stage", "Tillering / Early growth", "instruction", "Apply 25% of recommended N"),
            Map.of("stage", "Flowering / Mid-growth", "instruction", "Apply remaining N (25%). Foliar spray of micronutrients if needed")
    );

    private final SoilAnalysisService soilService;
    private final LlmVisionClient llmClient;
    private RandomForestTextClassifier classifier;
    private RandomForestRegressor quantityModel;

    public FertilizerService(SoilAnalysisService soilService, LlmVisionClient llmClient) {
        this.soilService = soilService;
        this.llmClient = llmClient;
    }

    @PostConstruct
    public void trainModels() {
        try {
            var res = new ClassPathResource("data/fertilizer_dataset.csv");
            if (!res.exists()) return;
            List<double[]> xList = new ArrayList<>();
            List<String> yClass = new ArrayList<>();
            List<Double> yQty = new ArrayList<>();
            try (BufferedReader br = new BufferedReader(new InputStreamReader(res.getInputStream(), StandardCharsets.UTF_8))) {
                br.readLine();
                String line;
                while ((line = br.readLine()) != null) {
                    if (line.isBlank()) continue;
                    String[] p = line.split(",");
                    if (p.length < 12) continue;
                    xList.add(new double[]{
                            Double.parseDouble(p[0]), Double.parseDouble(p[1]), Double.parseDouble(p[2]),
                            Double.parseDouble(p[5]), Double.parseDouble(p[6]),
                            Double.parseDouble(p[7]), Double.parseDouble(p[8]), Double.parseDouble(p[9])
                    });
                    yClass.add(p[10].trim());
                    yQty.add(Double.parseDouble(p[11]));
                }
            }
            if (!xList.isEmpty()) {
                double[][] x = xList.toArray(new double[0][]);
                classifier = new RandomForestTextClassifier(60, 14, 2);
                classifier.fit(x, yClass.toArray(new String[0]), 42L);
                quantityModel = new RandomForestRegressor(50, 12, 3);
                quantityModel.fit(x, yQty.stream().mapToDouble(Double::doubleValue).toArray(), 42L);
            }
        } catch (Exception ignored) {
        }
    }

    public Map<String, Object> recommendFromLatestSoil() {
        SoilTestRecordEntity s = soilService.getLatestSoilTestOrThrow();
        List<Map<String, Object>> fertilizers = recommendForValues(s.getNitrogen(), s.getPhosphorus(), s.getPotassium());

        List<String> summaryParts = new ArrayList<>();
        if (s.getNitrogen() < 50) summaryParts.add("Nitrogen is deficient (" + s.getNitrogen() + ")");
        else if (s.getNitrogen() > 150) summaryParts.add("Nitrogen is high (" + s.getNitrogen() + ")");
        if (s.getPhosphorus() < 20) summaryParts.add("Phosphorus is deficient (" + s.getPhosphorus() + ")");
        else if (s.getPhosphorus() > 60) summaryParts.add("Phosphorus is high (" + s.getPhosphorus() + ")");
        if (s.getPotassium() < 30) summaryParts.add("Potassium is deficient (" + s.getPotassium() + ")");
        else if (s.getPotassium() > 100) summaryParts.add("Potassium is high (" + s.getPotassium() + ")");

        String summary = summaryParts.isEmpty()
                ? "Soil NPK levels are well-balanced."
                : "Soil analysis shows: " + String.join("; ", summaryParts) + ".";

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("crop", null);
        out.put("fertilizers", fertilizers);
        out.put("schedule", DEFAULT_SCHEDULE);
        out.put("soil_summary", summary);
        return out;
    }

    public String predictBestFertilizerName(double n, double p, double k) {
        if (classifier != null) {
            return classifier.predict(encodeFeatures(n, p, k)).replace('_', ' ');
        }
        if (n < 40 && p < 20) return "DAP";
        if (n < 40) return "Urea";
        if (p < 20) return "SSP";
        if (k < 30) return "MOP";
        return "NPK Complex";
    }

    public Map<String, String> scanLabel(byte[] imageBytes, String contentType, String crop, String soil) {
        if (contentType == null || !ALLOWED_TYPES.contains(contentType.toLowerCase(Locale.ROOT))) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_IMAGE", "Upload a JPG, PNG or WEBP image.");
        }
        String jpegB64 = llmClient.normalizeImageToJpegBase64(imageBytes, 2048, MAX_BYTES);
        if (!llmClient.hasOpenRouter()) {
            throw new ServiceUnavailableException("Fertilizer scanning is not configured on the server.");
        }

        String prompt = "Read this fertilizer package photo. Return a JSON object with string fields: "
                + String.join(", ", SCAN_FIELDS) + ". "
                + "For name, category, npk, manufacturer, expiry and label_instructions transcribe only text visible "
                + "on the package; write \"Not visible\" for anything unreadable or absent. Do not guess composition or expiry. "
                + "For suitable_crops, soil_conditions, benefits, application_methods, safety and overuse_risks, "
                + "give brief cautious general guidance only when the product is identifiable, distinguish guidance from "
                + "label text, and say when local soil testing or expert advice is needed. If not a fertilizer package "
                + "or image is unclear, say so in uncertainties and leave unidentified fields Not visible. "
                + "Do not calculate application rates or assert a product suits this land from the image alone. "
                + "Optional user-supplied crop: " + (crop == null || crop.isBlank() ? "not provided" : crop)
                + "; soil: " + (soil == null || soil.isBlank() ? "not provided" : soil) + ".";

        String raw = llmClient.completeOpenRouterWithFallback(
                List.of(llmClient.getFreeVisionModel(), "openai/gpt-4o-mini"),
                llmClient.visionMessage(prompt, jpegB64), 1000, 0.2, true);
        Map<String, Object> parsed = llmClient.parseJsonObject(raw);

        Map<String, String> result = new LinkedHashMap<>();
        for (String key : SCAN_FIELDS) {
            Object v = parsed.get(key);
            if (v instanceof String s && !s.isBlank()) {
                result.put(key, s);
            } else if (v instanceof Number || v instanceof Boolean) {
                result.put(key, String.valueOf(v));
            } else {
                result.put(key, "Not visible");
            }
        }
        return result;
    }

    private List<Map<String, Object>> recommendForValues(double n, double p, double k) {
        if (classifier != null) {
            double[] x = encodeFeatures(n, p, k);
            String fertName = classifier.predict(x);
            String qtyAcre = quantityModel != null
                    ? Math.round(quantityModel.predict(x) * 10.0) / 10.0 + " kg/acre"
                    : "30-50 kg/acre";
            String[] meta = FERT_NOTES.getOrDefault(fertName, new String[]{"Chemical", "Apply as per soil test recommendations."});
            return List.of(Map.of(
                    "name", fertName.replace('_', ' '),
                    "quantity_per_acre", qtyAcre,
                    "type", meta[0],
                    "notes", meta[1]
            ));
        }
        return List.of(Map.of(
                "name", "NPK Complex",
                "quantity_per_acre", "30-50 kg/acre",
                "type", "Chemical",
                "notes", "Balanced NPK. Convenient for general application."
        ));
    }

    private double[] encodeFeatures(double n, double p, double k) {
        int nDef = n < 40 ? 1 : (n < 70 ? 2 : 3);
        int pDef = p < 20 ? 1 : (p < 40 ? 2 : 3);
        int kDef = k < 30 ? 1 : (k < 60 ? 2 : 3);
        return new double[]{n, p, k, 0.0, 0.0, nDef, pDef, kDef};
    }
}
