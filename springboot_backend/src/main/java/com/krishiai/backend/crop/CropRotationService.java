package com.krishiai.backend.crop;

import com.krishiai.backend.common.error.ApiException;
import com.krishiai.backend.ml.RandomForestTextClassifier;
import jakarta.annotation.PostConstruct;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
public class CropRotationService {

    private static final Map<String, String> ROTATION_RULES = Map.of(
            "Rice", "Chickpea",
            "Wheat", "Soybean",
            "Maize", "Chickpea",
            "Cotton", "Wheat",
            "Groundnut", "Wheat",
            "Sorghum", "Chickpea",
            "Barley", "Mustard",
            "Millets", "Wheat"
    );

    private static final Map<String, List<String>> ROTATION_CHAINS = Map.of(
            "Rice", List.of("Chickpea", "Wheat", "Mustard"),
            "Wheat", List.of("Soybean", "Mustard", "Maize"),
            "Cotton", List.of("Chickpea", "Mustard", "Wheat"),
            "Maize", List.of("Chickpea", "Wheat", "Mustard"),
            "Groundnut", List.of("Wheat", "Mustard", "Chickpea"),
            "Soybean", List.of("Wheat", "Mustard", "Groundnut")
    );

    private static final Map<String, Double> PREV_CROP_ENC = Map.of(
            "groundnut", 1.0, "millets", 2.0, "wheat", 3.0, "maize", 4.0,
            "cotton", 5.0, "sorghum", 6.0, "barley", 7.0, "rice", 8.0, "soybean", 9.0
    );

    private static final Map<String, Double> SOIL_ENC = Map.of(
            "loamy", 1.0, "clayey", 2.0, "sandy", 3.0, "saline", 4.0
    );

    private RandomForestTextClassifier mlModel;

    @PostConstruct
    public void init() {
        try {
            var res = new ClassPathResource("data/crop_rotation_dataset.csv");
            if (!res.exists()) {
                return;
            }
            List<double[]> rows = new ArrayList<>();
            List<String> labels = new ArrayList<>();
            try (BufferedReader br = new BufferedReader(new InputStreamReader(res.getInputStream(), StandardCharsets.UTF_8))) {
                br.readLine(); // header
                String line;
                while ((line = br.readLine()) != null) {
                    if (line.isBlank()) continue;
                    String[] p = line.split(",");
                    if (p.length < 7) continue;
                    rows.add(new double[]{
                            PREV_CROP_ENC.getOrDefault(p[0].trim().toLowerCase(Locale.ROOT), -1.0),
                            SOIL_ENC.getOrDefault(p[1].trim().toLowerCase(Locale.ROOT), -1.0),
                            Double.parseDouble(p[2].trim()),
                            Double.parseDouble(p[3].trim()),
                            Double.parseDouble(p[4].trim()),
                            Double.parseDouble(p[5].trim())
                    });
                    labels.add(p[6].trim());
                }
            }
            if (!rows.isEmpty()) {
                mlModel = new RandomForestTextClassifier(40, 8, 2);
                mlModel.fit(rows.toArray(new double[0][]), labels.toArray(new String[0]), 42L);
            }
        } catch (Exception ignored) {
        }
    }

    public Map<String, Object> recommendRotationStrict(String previousCropRaw) {
        String prev = titleCase(previousCropRaw);
        String next = ROTATION_RULES.get(prev);
        if (next == null) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "UNKNOWN_CROP",
                    "No rotation example is available for this crop.");
        }
        return Map.of(
                "recommended_crop", next,
                "reason", "A rule-based example based only on the previous crop; soil readings and local conditions are not assessed. Confirm suitability with a local agricultural expert."
        );
    }

    public Map<String, Object> recommendRotationMl(String previousCrop, String soilType,
                                                   double moisture, double n, double p, double k) {
        String prevTitle = titleCase(previousCrop);
        if (mlModel != null) {
            double[] x = {
                    PREV_CROP_ENC.getOrDefault(previousCrop == null ? "" : previousCrop.trim().toLowerCase(Locale.ROOT), -1.0),
                    SOIL_ENC.getOrDefault(soilType == null ? "" : soilType.trim().toLowerCase(Locale.ROOT), -1.0),
                    moisture, n, p, k
            };
            String pred = mlModel.predict(x);
            return Map.of("Recommended Crop", pred);
        }
        return Map.of("Recommended Crop", ROTATION_RULES.getOrDefault(prevTitle, "Wheat"));
    }

    public record YearPlan(int year, String crop) {}

    public Map<String, Object> generateThreeYearPlan(String previousCropRaw) {
        String prev = titleCase(previousCropRaw);
        List<String> chain = ROTATION_CHAINS.get(prev);
        if (chain == null) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "UNKNOWN_CROP",
                    "No rotation template is available for this crop.");
        }
        List<YearPlan> plans = new ArrayList<>();
        for (int i = 0; i < chain.size(); i++) {
            plans.add(new YearPlan(i + 1, chain.get(i)));
        }
        return Map.of(
                "previous_crop", prev,
                "year_plans", plans,
                "method", "Rule-based example",
                "limitations", "This example uses only the previous crop. It does not use soil readings, location, "
                        + "season, irrigation, disease history, market prices or field measurements. "
                        + "It has not been validated for your field. Confirm crop suitability and planting dates "
                        + "with a local agricultural expert before planting."
        );
    }

    private static String titleCase(String s) {
        if (s == null || s.isBlank()) {
            return "";
        }
        String trimmed = s.trim().toLowerCase(Locale.ROOT);
        return Character.toUpperCase(trimmed.charAt(0)) + trimmed.substring(1);
    }
}
