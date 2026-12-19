package com.krishiai.backend.soil;

import com.krishiai.backend.ai.LlmVisionClient;
import com.krishiai.backend.common.error.ApiException;
import com.krishiai.backend.ml.RandomForestRegressor;
import com.krishiai.backend.ml.RandomForestTextClassifier;
import jakarta.annotation.PostConstruct;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import javax.imageio.ImageIO;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

/**
 * Pure-Java Soil Intelligence engine:
 * - RandomForestRegressor trained on soil_health_dataset.csv for health scoring
 * - RandomForestTextClassifier models trained on soil_image_dataset.csv for RGB image classification
 * - Rule-based agronomy breakdown, fertility scoring, and crop mapping
 */
@Service
public class SoilAnalysisService {

    private static final int MAX_IMAGE_BYTES = 10 * 1024 * 1024;

    private static final Map<String, List<String>> SOIL_CROP_MAP = Map.of(
            "Loamy", List.of("Wheat", "Rice", "Maize", "Soybean", "Sugarcane", "Cotton"),
            "Clayey", List.of("Rice", "Wheat", "Maize", "Sorghum", "Cotton"),
            "Sandy", List.of("Millets", "Groundnut", "Mustard", "Barley", "Sorghum"),
            "Saline", List.of("Barley", "Mustard", "Sorghum", "Millets")
    );

    private static final Map<String, List<String>> RECOMMENDATIONS = Map.of(
            "Good", List.of(
                    "Maintain organic matter with compost or green manure.",
                    "Continue balanced NPK fertilization.",
                    "Practice crop rotation to sustain fertility."
            ),
            "Moderate", List.of(
                    "Add organic compost to improve soil structure.",
                    "Apply micronutrient supplements (Zn, Fe, Mn).",
                    "Reduce tillage to prevent nutrient loss.",
                    "Test soil every season to monitor changes."
            ),
            "Poor", List.of(
                    "Apply heavy organic amendments (FYM, vermicompost).",
                    "Use green manure crops like Dhaincha or Sunhemp.",
                    "Correct pH with lime (acidic) or gypsum (saline/alkaline).",
                    "Avoid water-intensive crops until soil improves.",
                    "Consider soil reclamation techniques for saline soils."
            )
    );

    private final SoilTestRepository testRepo;
    private final LlmVisionClient llmClient;
    private RandomForestRegressor soilHealthModel;
    private RandomForestTextClassifier soilImageTypeModel;
    private RandomForestTextClassifier soilImageColorModel;
    private RandomForestTextClassifier soilImageTextureModel;
    private RandomForestTextClassifier soilImageConditionModel;

    public SoilAnalysisService(SoilTestRepository testRepo, LlmVisionClient llmClient) {
        this.testRepo = testRepo;
        this.llmClient = llmClient;
    }

    @PostConstruct
    public void trainModelsFromDatasets() {
        trainSoilHealthModel();
        trainSoilImageModels();
    }

    private void trainSoilHealthModel() {
        try {
            var res = new ClassPathResource("data/soil_health_dataset.csv");
            if (!res.exists()) return;
            List<double[]> xList = new ArrayList<>();
            List<Double> yList = new ArrayList<>();
            try (BufferedReader br = new BufferedReader(new InputStreamReader(res.getInputStream(), StandardCharsets.UTF_8))) {
                br.readLine();
                String line;
                while ((line = br.readLine()) != null) {
                    if (line.isBlank()) continue;
                    String[] p = line.split(",");
                    if (p.length < 7) continue;
                    xList.add(new double[]{
                            Double.parseDouble(p[0]), Double.parseDouble(p[1]), Double.parseDouble(p[2]),
                            Double.parseDouble(p[3]), Double.parseDouble(p[4]), Double.parseDouble(p[5])
                    });
                    yList.add(Double.parseDouble(p[6]));
                }
            }
            if (!xList.isEmpty()) {
                soilHealthModel = new RandomForestRegressor(60, 12, 3);
                soilHealthModel.fit(xList.toArray(new double[0][]), yList.stream().mapToDouble(Double::doubleValue).toArray(), 42L);
            }
        } catch (Exception ignored) {
        }
    }

    private void trainSoilImageModels() {
        try {
            var res = new ClassPathResource("data/soil_image_dataset.csv");
            if (!res.exists()) return;
            List<double[]> xList = new ArrayList<>();
            List<String> types = new ArrayList<>();
            List<String> colors = new ArrayList<>();
            List<String> textures = new ArrayList<>();
            List<String> conditions = new ArrayList<>();

            try (BufferedReader br = new BufferedReader(new InputStreamReader(res.getInputStream(), StandardCharsets.UTF_8))) {
                br.readLine();
                String line;
                while ((line = br.readLine()) != null) {
                    if (line.isBlank()) continue;
                    String[] p = line.split(",");
                    if (p.length < 11) continue;
                    xList.add(new double[]{
                            Double.parseDouble(p[0]), Double.parseDouble(p[1]), Double.parseDouble(p[2]),
                            Double.parseDouble(p[3]), Double.parseDouble(p[4]), Double.parseDouble(p[5]),
                            Double.parseDouble(p[6])
                    });
                    types.add(p[7].trim());
                    colors.add(p[8].trim());
                    textures.add(p[9].trim());
                    conditions.add(p[10].trim());
                }
            }
            if (!xList.isEmpty()) {
                double[][] x = xList.toArray(new double[0][]);
                soilImageTypeModel = new RandomForestTextClassifier(50, 14, 2);
                soilImageTypeModel.fit(x, types.toArray(new String[0]), 42L);

                soilImageColorModel = new RandomForestTextClassifier(50, 14, 2);
                soilImageColorModel.fit(x, colors.toArray(new String[0]), 43L);

                soilImageTextureModel = new RandomForestTextClassifier(50, 14, 2);
                soilImageTextureModel.fit(x, textures.toArray(new String[0]), 44L);

                soilImageConditionModel = new RandomForestTextClassifier(50, 14, 2);
                soilImageConditionModel.fit(x, conditions.toArray(new String[0]), 45L);
            }
        } catch (Exception ignored) {
        }
    }

    public SoilTestRecordEntity saveSoilTest(double nitrogen, double phosphorus, double potassium,
                                             double ph, double organicCarbon, double ec) {
        SoilTestRecordEntity entity = new SoilTestRecordEntity();
        entity.setNitrogen(nitrogen);
        entity.setPhosphorus(phosphorus);
        entity.setPotassium(potassium);
        entity.setPh(ph);
        entity.setOrganicCarbon(organicCarbon);
        entity.setEc(ec);
        return testRepo.save(entity);
    }

    public SoilTestRecordEntity getLatestSoilTestOrThrow() {
        return testRepo.findTopByOrderByIdDesc()
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "NO_SOIL_TEST",
                        "No soil test values found. Please save soil test values first."));
    }

    public Map<String, Object> analyzeSoil(String soilType, double n, double p, double k, double ph, double ec, double oc) {
        String quality = ruleBasedQuality(n, p, k, ph, ec, oc);
        double fertility = fertilityScore(n, p, k, ph, oc);
        return Map.of(
                "soil_quality", quality,
                "fertility_score", fertility,
                "recommendations", RECOMMENDATIONS.getOrDefault(quality, RECOMMENDATIONS.get("Moderate")),
                "suitable_crops", SOIL_CROP_MAP.getOrDefault(soilType, List.of("Wheat", "Millets"))
        );
    }

    public Map<String, Object> analyzeLatestSoilHealth() {
        SoilTestRecordEntity soil = getLatestSoilTestOrThrow();
        List<Map<String, Object>> breakdown = buildBreakdown(soil);
        double score;
        if (soilHealthModel != null) {
            double pred = soilHealthModel.predict(new double[]{
                    soil.getNitrogen(), soil.getPhosphorus(), soil.getPotassium(),
                    soil.getPh(), soil.getOrganicCarbon(), soil.getEc()
            });
            score = Math.max(0.0, Math.min(100.0, Math.round(pred * 10.0) / 10.0));
        } else {
            score = ruleAverageScore(breakdown);
        }
        String summary = generateSummary(score, breakdown);
        return Map.of("score", score, "summary", summary, "breakdown", breakdown);
    }

    public Map<String, Object> analyzeSoilImage(byte[] bytes, String contentType) {
        if (contentType == null || !contentType.toLowerCase(Locale.ROOT).startsWith("image/")) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_IMAGE", "File must be an image (PNG, JPG, JPEG).");
        }
        if (bytes == null || bytes.length == 0 || bytes.length > MAX_IMAGE_BYTES) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_IMAGE", "Image size must be less than 10MB.");
        }
        double[] features = extractRgbStats(bytes);
        if (soilImageTypeModel != null) {
            var typePred = soilImageTypeModel.predictWithConfidence(features);
            var colorPred = soilImageColorModel.predictWithConfidence(features);
            var texPred = soilImageTextureModel.predictWithConfidence(features);
            var condPred = soilImageConditionModel.predictWithConfidence(features);
            double avgConf = Math.round(((typePred.confidencePercent() + colorPred.confidencePercent()
                    + texPred.confidencePercent() + condPred.confidencePercent()) / 4.0) * 10.0) / 10.0;
            return Map.of(
                    "soil_type", typePred.label(),
                    "color", colorPred.label(),
                    "texture", texPred.label(),
                    "condition", condPred.label(),
                    "confidence", avgConf
            );
        }
        return Map.of(
                "soil_type", "Loamy",
                "color", "Dark Brown",
                "texture", "Loamy",
                "condition", features[6] > 180 ? "Dry" : (features[6] < 100 ? "Wet" : "Moist"),
                "confidence", 70.0
        );
    }

    private double[] extractRgbStats(byte[] bytes) {
        try {
            BufferedImage src = ImageIO.read(new ByteArrayInputStream(bytes));
            if (src == null) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_IMAGE", "File must be a valid image.");
            }
            BufferedImage resized = new BufferedImage(224, 224, BufferedImage.TYPE_INT_RGB);
            Graphics2D g = resized.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.drawImage(src, 0, 0, 224, 224, null);
            g.dispose();

            int n = 224 * 224;
            double sumR = 0, sumG = 0, sumB = 0;
            double[] rArr = new double[n], gArr = new double[n], bArr = new double[n];
            int idx = 0;
            for (int y = 0; y < 224; y++) {
                for (int x = 0; x < 224; x++) {
                    int rgb = resized.getRGB(x, y);
                    int r = (rgb >> 16) & 0xFF;
                    int gr = (rgb >> 8) & 0xFF;
                    int b = rgb & 0xFF;
                    rArr[idx] = r; gArr[idx] = gr; bArr[idx] = b;
                    sumR += r; sumG += gr; sumB += b;
                    idx++;
                }
            }
            double avgR = sumR / n, avgG = sumG / n, avgB = sumB / n;
            double varR = 0, varG = 0, varB = 0;
            for (int i = 0; i < n; i++) {
                varR += Math.pow(rArr[i] - avgR, 2);
                varG += Math.pow(gArr[i] - avgG, 2);
                varB += Math.pow(bArr[i] - avgB, 2);
            }
            double stdR = Math.sqrt(varR / n), stdG = Math.sqrt(varG / n), stdB = Math.sqrt(varB / n);
            double brightness = (avgR + avgG + avgB) / 3.0;
            return new double[]{avgR, avgG, avgB, stdR, stdG, stdB, brightness};
        } catch (ApiException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_IMAGE", "Unable to decode image.");
        }
    }

    private String ruleBasedQuality(double n, double p, double k, double ph, double ec, double oc) {
        int score = 0;
        if (n >= 70) score += 2; else if (n >= 50) score += 1;
        if (p >= 35) score += 2; else if (p >= 25) score += 1;
        if (k >= 30) score += 2; else if (k >= 20) score += 1;
        if (ph >= 6.0 && ph <= 7.5) score += 2; else if (ph >= 5.5 && ph <= 8.0) score += 1;
        if (ec <= 0.5) score += 2; else if (ec <= 1.5) score += 1;
        if (oc >= 1.5) score += 2; else if (oc >= 0.8) score += 1;
        if (score >= 10) return "Good";
        if (score >= 6) return "Moderate";
        return "Poor";
    }

    private double fertilityScore(double n, double p, double k, double ph, double oc) {
        double nScore = Math.min(n / 100.0, 1.0) * 25.0;
        double pScore = Math.min(p / 50.0, 1.0) * 20.0;
        double kScore = Math.min(k / 45.0, 1.0) * 20.0;
        double phScore = (1.0 - Math.abs(ph - 6.8) / 3.5) * 20.0;
        double ocScore = Math.min(oc / 2.5, 1.0) * 15.0;
        return Math.round(Math.max(0.0, nScore + pScore + kScore + phScore + ocScore) * 10.0) / 10.0;
    }

    private List<Map<String, Object>> buildBreakdown(SoilTestRecordEntity s) {
        List<Map<String, Object>> list = new ArrayList<>();
        list.add(evalNutrient("Nitrogen", s.getNitrogen(), "kg/ha", 50, 150,
                "Continuous cultivation without adequate N replenishment",
                "Apply Urea (60-80 kg/acre) or organic compost (5-10 tons/acre)", "Moderate",
                "Excessive fertilizer application or organic matter buildup",
                "Reduce N fertilizer by 30-50%. Plant N-scavenging cover crops like rye", "Moderate",
                "Balanced nitrogen level supports healthy vegetative growth",
                "Maintain current fertilization practices. Side-dress with 30 kg/acre Urea at tillering", true));
        list.add(evalNutrient("Phosphorus", s.getPhosphorus(), "kg/ha", 20, 60,
                "Low organic matter content and acidic/alkaline soil conditions",
                "Apply DAP (50-60 kg/acre) or SSP (80-100 kg/acre). Use phosphate-solubilizing bacteria", "High",
                "Excessive P fertilization or manure application",
                "Stop P application for 1-2 seasons. Avoid runoff into water bodies", "Low",
                "Adequate phosphorus for root development and flowering",
                "Continue with balanced P application. Apply 25 kg/acre DAP at sowing", true));
        list.add(evalNutrient("Potassium", s.getPotassium(), "kg/ha", 30, 100,
                "Sandy soils with low CEC and intensive cropping without K replenishment",
                "Apply MOP (15-25 kg/acre) or wood ash (50-100 kg/acre). Use drip fertigation", "High",
                "Excessive K fertilizer application",
                "Reduce K application by 50%. Monitor for Mg and Ca deficiencies", "Low",
                "Good potassium level for stress tolerance and fruit quality",
                "Maintain K levels with 10-15 kg/acre MOP per season", true));
        list.add(evalNutrient("pH", s.getPh(), "", 6.0, 7.5,
                "Acidic soil from excessive rainfall, leaching, or acid-forming fertilizers",
                "Apply agricultural lime (2-4 tons/acre) or dolomite. Use acid-tolerant varieties", "Critical",
                "Alkaline soil in arid regions or from excessive liming",
                "Apply gypsum (1-2 tons/acre) or elemental sulfur. Use acidic fertilizers like ammonium sulfate", "Critical",
                "Optimal pH range for nutrient availability and microbial activity",
                "Maintain with regular soil testing. Continue balanced fertilization", true));
        list.add(evalNutrient("Organic Carbon", s.getOrganicCarbon(), "%", 0.75, 2.0,
                "Intensive tillage, low biomass return, and limited organic amendments",
                "Apply vermicompost (5-8 tons/acre). Grow green manure crops like Dhaincha. Reduce tillage", "High",
                "Excessive organic matter addition or waterlogged conditions",
                "Balance C:N ratio. Aerate soil if waterlogged. Reduce fresh organic inputs", "Low",
                "Good organic matter content for soil structure and water retention",
                "Continue adding compost (2-3 tons/acre) annually. Practice residue retention", true));
        list.add(evalNutrient("Electrical Conductivity", s.getEc(), "dS/m", 0.0, 1.0,
                "", "", null,
                "High salt accumulation from irrigation water or excessive fertilization",
                "Apply gypsum (2-3 tons/acre). Leach with good quality water. Grow salt-tolerant crops", "Critical",
                "No salinity issues. Safe for all crops",
                "Maintain current irrigation and fertilization practices", false));
        return list;
    }

    private Map<String, Object> evalNutrient(String name, double val, String unit, double lo, double hi,
                                             String lowReason, String lowRec, String lowSev,
                                             String highReason, String highRec, String highSev,
                                             String optReason, String optRec, boolean checkLow) {
        String status;
        String reason;
        String rec;
        String severity = null;
        int nScore;

        if (val >= lo && val <= hi) {
            status = "Optimal"; reason = optReason; rec = optRec; nScore = 100;
        } else if (checkLow && val < lo) {
            status = "Low"; reason = lowReason; rec = lowRec; severity = lowSev;
            nScore = Math.max(20, (int) ((val / lo) * 60));
        } else if (val > hi) {
            status = "High"; reason = highReason; rec = highRec; severity = highSev;
            double excess = (val - hi) / hi;
            nScore = Math.max(20, (int) (80 * (1.0 - excess)));
        } else {
            status = "Optimal"; reason = optReason; rec = optRec; nScore = 100;
        }

        Map<String, Object> row = new LinkedHashMap<>();
        row.put("nutrient", name);
        row.put("value", unit.isEmpty() ? String.valueOf(val) : val + " " + unit);
        row.put("status", status);
        row.put("reason", reason);
        row.put("recommendation", rec);
        row.put("severity", severity);
        row.put("_score", nScore);
        return row;
    }

    private double ruleAverageScore(List<Map<String, Object>> breakdown) {
        double sum = 0;
        for (var b : breakdown) {
            sum += ((Number) b.remove("_score")).doubleValue();
        }
        return Math.round((sum / Math.max(1, breakdown.size())) * 10.0) / 10.0;
    }

    private String generateSummary(double score, List<Map<String, Object>> breakdown) {
        breakdown.forEach(b -> b.remove("_score"));
        if (score >= 80) {
            return "Your soil is in excellent health! All nutrient levels are well-balanced. Continue your current management practices and test again next season.";
        }
        if (score >= 60) {
            List<String> off = breakdown.stream()
                    .filter(b -> !"Optimal".equals(b.get("status")))
                    .map(b -> String.valueOf(b.get("nutrient")))
                    .toList();
            if (!off.isEmpty()) {
                return "Your soil health is good but can be improved. Focus on optimizing " + String.join(", ", off)
                        + ". Follow the recommendations below for these nutrients.";
            }
            return "Your soil health is moderate. Consider implementing the recommendations to improve soil fertility.";
        }
        List<String> low = breakdown.stream()
                .filter(b -> "Low".equals(b.get("status")))
                .map(b -> String.valueOf(b.get("nutrient")))
                .toList();
        if (!low.isEmpty()) {
            return "Your soil needs attention. " + String.join(", ", low)
                    + " levels are low. Prioritize the recommendations for these nutrients and consider a comprehensive soil amendment plan.";
        }
        return "Your soil health needs significant improvement. Follow all recommendations closely and retest after one season.";
    }
}
