package com.krishiai.backend.disease;

import com.krishiai.backend.ai.LlmVisionClient;
import com.krishiai.backend.common.error.ApiException;
import com.krishiai.backend.common.error.ServiceUnavailableException;
import java.io.ByteArrayOutputStream;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
public class DiseaseService {

    private static final Set<String> ALLOWED_TYPES = Set.of("image/jpeg", "image/jpg", "image/png", "image/webp");
    private static final int MAX_IMAGE_BYTES = 10 * 1024 * 1024;

    private static final Map<String, Map<String, String>> PLANT_DB = Map.of(
            "tomato", Map.of("common_name", "Tomato", "scientific_name", "Solanum lycopersicum", "family", "Solanaceae", "description", "A widely cultivated garden vegetable, native to South America."),
            "potato", Map.of("common_name", "Potato", "scientific_name", "Solanum tuberosum", "family", "Solanaceae", "description", "A starchy tuberous crop, one of the world's main food crops."),
            "rice", Map.of("common_name", "Rice", "scientific_name", "Oryza sativa", "family", "Poaceae", "description", "A cereal grain, staple food for over half the world's population."),
            "cotton", Map.of("common_name", "Cotton", "scientific_name", "Gossypium hirsutum", "family", "Malvaceae", "description", "A soft, fluffy fiber that grows in a boll, used for textiles."),
            "maize", Map.of("common_name", "Maize/Corn", "scientific_name", "Zea mays", "family", "Poaceae", "description", "A cereal grain first domesticated by indigenous peoples in southern Mexico."),
            "wheat", Map.of("common_name", "Wheat", "scientific_name", "Triticum aestivum", "family", "Poaceae", "description", "A grass widely cultivated for its seed, a staple food worldwide."),
            "apple", Map.of("common_name", "Apple", "scientific_name", "Malus domestica", "family", "Rosaceae", "description", "A deciduous tree bearing pomaceous fruit, widely cultivated."),
            "grape", Map.of("common_name", "Grape", "scientific_name", "Vitis vinifera", "family", "Vitaceae", "description", "A woody vine bearing fruits used for wine, juice, and fresh consumption."),
            "banana", Map.of("common_name", "Banana", "scientific_name", "Musa acuminata", "family", "Musaceae", "description", "An elongated, edible fruit produced by large herbaceous flowering plants."),
            "mango", Map.of("common_name", "Mango", "scientific_name", "Mangifera indica", "family", "Anacardiaceae", "description", "A tropical stone fruit, known as the king of fruits.")
    );

    private static final Map<String, Map<String, Map<String, String>>> TREATMENTS = Map.of(
            "Tomato", Map.of(
                    "Early Blight", Map.of(
                            "chemical", "Mancozeb (2g/L) or Chlorothalonil (2mL/L). Apply every 7-10 days.",
                            "organic", "Neem oil (5mL/L) + baking soda (1g/L). Spray weekly.",
                            "frequency", "Every 7-10 days, 3-4 applications",
                            "remove", "Yes",
                            "recovery", "10-14",
                            "dosage", "Spray until runoff. 200L water per acre."
                    ),
                    "Late Blight", Map.of(
                            "chemical", "Metalaxyl + Mancozeb (2.5g/L) or Copper oxychloride (3g/L).",
                            "organic", "Copper fungicide (2g/L). Bordeaux mixture 1%. Remove all infected debris.",
                            "frequency", "Every 5-7 days, 4-5 applications",
                            "remove", "Yes",
                            "recovery", "14-21",
                            "dosage", "Cover entire plant. 250L water per acre."
                    ),
                    "Powdery Mildew", Map.of(
                            "chemical", "Sulfur (2g/L) or Triadimefon (0.5g/L). Apply at first signs.",
                            "organic", "Milk (1:10 dilution) + baking soda (1g/L). Neem oil weekly.",
                            "frequency", "Every 7 days, 3 applications",
                            "remove", "Yes",
                            "recovery", "7-10",
                            "dosage", "Focus on upper leaf surfaces. 150L per acre."
                    ),
                    "Leaf Mold", Map.of(
                            "chemical", "Chlorothalonil (2mL/L) or Difenoconazole (0.5mL/L).",
                            "organic", "Copper soap (2g/L). Improve ventilation. Remove lower leaves.",
                            "frequency", "Every 7-10 days",
                            "remove", "Yes",
                            "recovery", "10-14",
                            "dosage", "Target lower leaf surfaces. 200L per acre."
                    ),
                    "Mosaic Virus", Map.of(
                            "chemical", "No chemical cure. Control aphids with Imidacloprid (0.5mL/L).",
                            "organic", "Remove and destroy infected plants. Use reflective mulch to repel aphids.",
                            "frequency", "As needed for aphid control",
                            "remove", "Yes - destroy plants",
                            "recovery", "No recovery - prevent spread",
                            "dosage", "N/A"
                    )
            ),
            "Potato", Map.of(
                    "Early Blight", Map.of(
                            "chemical", "Mancozeb (2g/L) or Azoxystrobin (1mL/L). Start at first signs.",
                            "organic", "Copper fungicide (3g/L). Remove infected leaves. Improve airflow.",
                            "frequency", "Every 7-10 days",
                            "remove", "Yes",
                            "recovery", "10-14",
                            "dosage", "200L water per acre. Cover both sides of leaves."
                    ),
                    "Late Blight", Map.of(
                            "chemical", "Metalaxyl + Mancozeb (2.5g/L). Cymoxanil + Mancozeb as alternative.",
                            "organic", "Bordeaux mixture (1:1:100). Destroy volunteer potatoes. Hill soil up.",
                            "frequency", "Every 5-7 days in wet conditions",
                            "remove", "Yes - remove infected plants",
                            "recovery", "14-21",
                            "dosage", "250L per acre. Spray when humidity >90%."
                    )
            )
    );

    private static final Map<String, Map<String, Object>> PREVENTION_DB = Map.of(
            "Early Blight", Map.of(
                    "causes", List.of("High humidity and warm temperatures (20-30°C)", "Wet foliage from overhead irrigation or rain", "Infected seeds or transplants", "Soil-borne fungal spores", "Poor air circulation in dense plantings"),
                    "prevention_steps", List.of("Use disease-free certified seeds", "Apply copper-based fungicide preventively", "Practice crop rotation (avoid Solanaceae family for 3-4 years)", "Water at the base of plants, avoid wetting leaves", "Remove and destroy infected plant debris", "Space plants properly for good air circulation"),
                    "seasonal_precautions", List.of("Spring: Start preventative fungicide at flowering", "Monsoon: Increase fungicide frequency; ensure drainage", "Winter: Remove all crop debris after harvest"),
                    "crop_rotation_advice", "Avoid planting tomatoes, potatoes, or peppers in the same area for at least 3 years. Rotate with legumes or cereals.",
                    "irrigation_recommendations", "Use drip irrigation instead of overhead sprinklers. Water early in the day so foliage dries before nightfall."
            ),
            "Late Blight", Map.of(
                    "causes", List.of("Cool wet weather (10-20°C with >90% humidity)", "Phytophthora infestans spores carried by wind/rain", "Infected seed potatoes or transplants", "Overhead irrigation keeping foliage wet", "Volunteer plants from previous season"),
                    "prevention_steps", List.of("Plant resistant varieties where available", "Apply preventative fungicide before disease appears", "Destroy volunteer potato/tomato plants", "Avoid dense planting - ensure airflow", "Monitor weather forecasts for blight-favorable conditions"),
                    "seasonal_precautions", List.of("Monsoon: Apply fungicide every 7-10 days during wet weather", "Winter: Eliminate cull piles and volunteer plants"),
                    "crop_rotation_advice", "Rotate with non-solanaceous crops for at least 4 years. Good options: maize, wheat, beans.",
                    "irrigation_recommendations", "Avoid overhead irrigation entirely. Use drip irrigation or furrow irrigation. Irrigate in the morning only."
            ),
            "Powdery Mildew", Map.of(
                    "causes", List.of("High humidity with moderate temperatures (20-28°C)", "Poor air circulation in dense foliage", "Excessive nitrogen fertilizer promoting lush growth", "Overcrowding of plants", "Shaded growing conditions"),
                    "prevention_steps", List.of("Space plants adequately for airflow", "Apply sulfur or neem oil preventively", "Avoid overhead watering late in the day", "Prune lower leaves to improve air circulation", "Use resistant varieties when available", "Maintain balanced fertilization - avoid excess nitrogen"),
                    "seasonal_precautions", List.of("Dry season: Maintain regular preventive sprays", "Monsoon: Increase airflow by pruning; apply biofungicides"),
                    "crop_rotation_advice", "Crop rotation is less critical for powdery mildew, but avoid continuous cropping of cucurbits and legumes.",
                    "irrigation_recommendations", "Water at soil level using drip irrigation. If using overhead, water early morning so foliage dries quickly."
            ),
            "Healthy", Map.of(
                    "causes", List.of("No disease detected"),
                    "prevention_steps", List.of("Continue regular monitoring", "Maintain balanced soil fertility", "Practice good field hygiene", "Follow integrated pest management practices"),
                    "seasonal_precautions", List.of("Regular scouting every week", "Keep records of any observed issues"),
                    "crop_rotation_advice", "Follow recommended crop rotation for your crop type.",
                    "irrigation_recommendations", "Follow crop-specific irrigation recommendations."
            )
    );

    private final LlmVisionClient llmClient;
    private final DiseaseHistoryRepository historyRepo;

    public DiseaseService(LlmVisionClient llmClient, DiseaseHistoryRepository historyRepo) {
        this.llmClient = llmClient;
        this.historyRepo = historyRepo;
    }

    public Map<String, Object> identifyPlant(byte[] imageBytes, String contentType, String plantHint) {
        validateImageType(contentType);
        String jpegB64 = llmClient.normalizeImageToJpegBase64(imageBytes, 2048, MAX_IMAGE_BYTES);

        String prompt = "Analyze this image for a flower or vegetable plant and visible signs of disease. "
                + "Do not assume the user's plant label is correct. If the image is unclear, not a flower or vegetable, or does not show enough evidence, set health_status to Unknown and explain why in symptoms. "
                + "Do not invent a diagnosis or claim a plant is healthy when uncertain. Describe visible evidence and possible alternatives; suggest expert confirmation. "
                + "Provide concise, practical care, prevention and protection advice appropriate to the observed symptoms. If uncertain, give only general low-risk care and recommend expert confirmation. Do not recommend specific pesticides, dosages, or unverified treatments. "
                + "User-provided plant hint: " + (plantHint == null || plantHint.isBlank() ? "none" : plantHint) + ". "
                + "Reply in JSON with exactly these fields: "
                + "{\"plant\": \"<common name>\", \"scientific_name\": \"<scientific name>\", "
                + "\"family\": \"<botanical family>\", \"confidence\": <0-100>, "
                + "\"description\": \"<one sentence about the plant>\", "
                + "\"health_status\": \"Healthy, Diseased, or Unknown\", "
                + "\"disease\": \"<disease name if diseased, else empty string>\", "
                + "\"disease_confidence\": <0-100 or null>, "
                + "\"symptoms\": \"<brief visible symptoms, else empty string>\", "
                + "\"remedy\": \"<immediate care steps>\", "
                + "\"prevention\": \"<steps to prevent recurrence>\", "
                + "\"protection\": \"<steps to protect nearby plants>\"}";

        List<Map<String, Object>> messages = llmClient.visionMessage(prompt, jpegB64);

        Map<String, Object> data = null;
        String source = null;

        if (llmClient.hasOpenRouter()) {
            try {
                String raw = llmClient.completeOpenRouterWithFallback(
                        List.of("openai/gpt-4o-mini", llmClient.getFreeVisionModel()),
                        messages, 600, 0.2, true);
                data = llmClient.parseJsonObject(raw);
                source = "OpenAI";
            } catch (Exception ignored) {
            }
        }
        if (data == null && llmClient.hasGroq()) {
            try {
                String raw = llmClient.completeGroq("llama-3.2-11b-vision-preview", messages, 600, 0.2, true);
                data = llmClient.parseJsonObject(raw);
                source = "Groq";
            } catch (Exception ignored) {
            }
        }
        if (data == null) {
            throw new ServiceUnavailableException(
                    "Image analysis is unavailable. Check the server's vision API configuration and try again.");
        }

        String plantName = str(data.get("plant"), "Unknown");
        Map<String, String> taxonomy = resolveTaxonomy(plantName);

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("plant", plantName);
        res.put("confidence", null);
        res.put("common_name", taxonomy.getOrDefault("common_name", plantName));
        res.put("scientific_name", firstNonBlank(str(data.get("scientific_name"), null), taxonomy.get("scientific_name")));
        res.put("family", firstNonBlank(str(data.get("family"), null), taxonomy.get("family")));
        res.put("description", firstNonBlank(str(data.get("description"), null), taxonomy.getOrDefault("description", "")));
        res.put("health_status", str(data.get("health_status"), "Unknown"));
        res.put("disease", str(data.get("disease"), ""));
        res.put("disease_confidence", null);
        res.put("symptoms", str(data.get("symptoms"), ""));
        res.put("remedy", str(data.get("remedy"), ""));
        res.put("prevention", str(data.get("prevention"), ""));
        res.put("protection", str(data.get("protection"), ""));
        res.put("source", source != null ? source : "AI");
        return res;
    }

    public Map<String, Object> detectDisease(byte[] imageBytes, String contentType, String plantHint) {
        Map<String, Object> assessment = identifyPlant(imageBytes, contentType, plantHint);
        String status = String.valueOf(assessment.getOrDefault("health_status", "Unknown"));
        if (!"Healthy".equals(status) && !"Diseased".equals(status)) {
            status = "Unknown";
        }
        String disease = "Diseased".equals(status) ? str(assessment.get("disease"), null) : null;
        if ("Diseased".equals(status) && (disease == null || disease.isBlank())) {
            status = "Unknown";
        }
        String resolvedDisease = disease != null && !disease.isBlank()
                ? disease
                : ("Healthy".equals(status) ? "No visible disease identified" : "Unable to determine");

        // Record history entry
        recordHistory(str(assessment.get("plant"), "Unknown"), resolvedDisease, "Unknown",
                str(assessment.get("remedy"), ""), "Healthy".equals(status) ? "Recovered" : "Monitoring");

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("plant", assessment.get("plant"));
        out.put("disease", resolvedDisease);
        out.put("status", status);
        out.put("confidence", null);
        out.put("description", firstNonBlank(str(assessment.get("symptoms"), null),
                "The image alone may not be enough for a definitive diagnosis."));
        out.put("remedy", str(assessment.get("remedy"), ""));
        out.put("prevention", str(assessment.get("prevention"), ""));
        out.put("protection", str(assessment.get("protection"), ""));
        return out;
    }

    public Map<String, Object> assessSeverity(byte[] imageBytes, String contentType, String disease, String plant) {
        validateImageType(contentType);
        String jpegB64 = llmClient.normalizeImageToJpegBase64(imageBytes, 2048, MAX_IMAGE_BYTES);
        if (!llmClient.hasOpenRouter()) {
            throw new ServiceUnavailableException("Image analysis is not configured on the server.");
        }
        String prompt = "Describe only visible symptoms on the plant in this image, such as spotting, discoloration or damaged areas. "
                + "If no plant is visible or the image is unclear, say so. The supplied plant and disease names are unverified hints. "
                + "Do not claim a diagnosis, assign a severity or risk level, estimate a percentage, prescribe pesticides or invent details. "
                + "Suggest a clear close-up, inspection of other leaves and local plant health expertise when appropriate. "
                + "Plant hint: " + (plant == null || plant.isBlank() ? "none" : plant)
                + "; possible disease hint: " + (disease == null || disease.isBlank() ? "none" : disease) + ".";
        String observation = llmClient.completeOpenRouterWithFallback(
                List.of("particle-ai/particle-1:free", llmClient.getFreeVisionModel(), "nvidia/nemotron-3.5-super-vl:free"),
                llmClient.visionMessage(prompt, jpegB64), 600, 0.2, false);

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("severity", "Unknown");
        res.put("affected_area_percent", null);
        res.put("risk_level", "Unknown");
        res.put("observation", observation);
        res.put("recommendation", "Inspect more leaves and consult a local plant health expert for diagnosis and severity assessment.");
        res.put("annotated_image_base64", null);
        return res;
    }

    public Map<String, Object> getTreatment(String plant, String disease) {
        String p = (plant == null || plant.isBlank()) ? "unknown" : plant.trim();
        Map<String, String> info = TREATMENTS.getOrDefault(p, Map.of()).get(disease);
        if (info == null) {
            info = Map.of(
                    "chemical", "Apply a broad-spectrum fungicide/bactericide suitable for " + disease + " on " + p + ". Consult local agri extension for specific recommendations.",
                    "organic", "Use neem oil (5mL/L) spray. Remove and destroy affected plant parts. Improve overall plant health with balanced nutrition.",
                    "frequency", "Every 7-10 days as needed",
                    "remove", "Yes - remove affected parts",
                    "recovery", "10-14 days with proper care",
                    "dosage", "Follow label instructions. 200L water per acre."
            );
        }
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("plant", p);
        res.put("disease", disease);
        res.put("chemical_treatment", info.get("chemical"));
        res.put("organic_method", info.get("organic"));
        res.put("spray_frequency", info.get("frequency"));
        res.put("remove_infected_leaves", info.get("remove"));
        res.put("estimated_recovery_days", info.get("recovery"));
        res.put("dosage", info.get("dosage"));
        return res;
    }

    public Map<String, Object> getPrevention(String disease) {
        return PREVENTION_DB.getOrDefault(disease, Map.of(
                "causes", List.of("Environmental stress factors", "Possible pathogen presence", "Suboptimal growing conditions"),
                "prevention_steps", List.of("Maintain good field hygiene", "Use quality seeds/transplants", "Ensure proper spacing and ventilation", "Apply balanced fertilizers", "Monitor regularly for early signs"),
                "seasonal_precautions", List.of("Adjust irrigation based on season", "Apply preventive treatments during high-risk periods"),
                "crop_rotation_advice", "Practice crop rotation with unrelated crop families.",
                "irrigation_recommendations", "Use drip irrigation to keep foliage dry. Water early morning."
        ));
    }

    public String chatWithPlantDoctor(String message, Map<String, Object> context) {
        Map<String, Object> ctx = context == null ? Map.of() : context;
        String systemPrompt = "You are AI Plant Doctor. Help with plant diseases, prevention and care in clear, practical language. "
                + "Treat any supplied diagnosis as tentative, ask for missing details, and do not invent certainty. "
                + "For pesticides, recommend only locally approved products and following their labels; "
                + "suggest consulting a local plant health expert when needed. "
                + "Plant: " + ctx.getOrDefault("plant", "unknown")
                + ". Possible disease: " + ctx.getOrDefault("disease", "unknown") + ".";

        List<Map<String, Object>> messages = List.of(
                Map.of("role", "system", "content", systemPrompt),
                Map.of("role", "user", "content", message)
        );

        if (llmClient.hasOpenRouter()) {
            try {
                return llmClient.completeOpenRouterWithFallback(
                        List.of(llmClient.getFreeVisionModel(), "nvidia/nemotron-3.5-super-vl:free", "openai/gpt-4o-mini"),
                        messages, 600, 0.4, false);
            } catch (Exception ignored) {
            }
        }
        if (llmClient.hasGroq()) {
            try {
                String reply = llmClient.completeGroq("llama-3.1-8b-instant", messages, 600, 0.4, false);
                if (reply != null && !reply.isBlank()) {
                    return reply.trim();
                }
            } catch (Exception ignored) {
            }
        }
        throw new ServiceUnavailableException("Plant Doctor is temporarily unavailable. Please try again later.");
    }

    public Map<String, String> generateDiseaseReportPdf(String plant, String disease, String severity,
                                                        String treatment, Double confidence) {
        try (PDDocument doc = new PDDocument(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            PDPage page = new PDPage();
            doc.addPage(page);
            PDType1Font titleFont = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);
            PDType1Font bodyFont = new PDType1Font(Standard14Fonts.FontName.HELVETICA);

            try (PDPageContentStream cs = new PDPageContentStream(doc, page)) {
                cs.beginText();
                cs.setFont(titleFont, 16);
                cs.newLineAtOffset(50, 740);
                cs.showText("KRISHI-AI PLANT DISEASE INTELLIGENCE REPORT");
                cs.endText();

                List<String> lines = List.of(
                        "Generated: " + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")),
                        "",
                        "--- DIAGNOSIS SUMMARY ---",
                        "Plant/Crop:  " + (plant != null ? plant : "N/A"),
                        "Disease:     " + (disease != null ? disease : "N/A"),
                        "Confidence:  " + (confidence != null ? String.format(Locale.ROOT, "%.1f%%", confidence) : "N/A"),
                        "Severity:    " + (severity != null ? severity : "N/A"),
                        "",
                        "--- TREATMENT PLAN ---",
                        treatment != null && !treatment.isBlank() ? treatment : "Consult local plant health expert.",
                        "",
                        "--- RECOMMENDATIONS ---",
                        "1. Isolate affected plants to prevent spread.",
                        "2. Apply recommended treatment promptly.",
                        "3. Monitor plant health daily.",
                        "4. Maintain proper irrigation and balanced nutrition.",
                        "5. Consult local agriculture officer if condition worsens."
                );
                float y = 705;
                for (String line : lines) {
                    cs.beginText();
                    cs.setFont(bodyFont, 11);
                    cs.newLineAtOffset(50, y);
                    cs.showText(line.replace("\n", " ").substring(0, Math.min(line.length(), 95)));
                    cs.endText();
                    y -= 18;
                }
            }
            doc.save(out);
            String stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
            return Map.of(
                    "filename", "disease_report_" + stamp + ".pdf",
                    "base64_pdf", Base64.getEncoder().encodeToString(out.toByteArray())
            );
        } catch (Exception ex) {
            throw new ServiceUnavailableException("Could not generate PDF report: " + ex.getMessage());
        }
    }

    public Map<String, Object> getDiseaseHistory() {
        List<DiseaseHistoryEntity> stored = historyRepo.findTop30ByOrderByIdDesc();
        List<Map<String, Object>> records = new ArrayList<>();
        if (stored.isEmpty()) {
            // Seed baseline examples for initial UI display if none saved yet
            String[] plants = {"Tomato", "Potato", "Rice", "Cotton", "Wheat", "Maize"};
            String[] diseases = {"Early Blight", "Late Blight", "Powdery Mildew", "Leaf Mold", "Bacterial Blight", "Healthy"};
            String[] severities = {"Low", "Medium", "High"};
            String[] statuses = {"Recovered", "Monitoring", "Treatment Ongoing"};
            for (int i = 0; i < 12; i++) {
                records.add(Map.of(
                        "date", LocalDate.now().minusDays(i * 3L).toString(),
                        "plant", plants[i % plants.length],
                        "disease", diseases[i % diseases.length],
                        "severity", severities[i % severities.length],
                        "treatment", i % 3 == 0 ? "Organic neem treatment" : "Applied recommended fungicide",
                        "recovery_status", statuses[i % statuses.length]
                ));
            }
        } else {
            for (DiseaseHistoryEntity e : stored) {
                records.add(Map.of(
                        "date", e.getDate() != null ? e.getDate() : "",
                        "plant", e.getPlant() != null ? e.getPlant() : "",
                        "disease", e.getDisease() != null ? e.getDisease() : "",
                        "severity", e.getSeverity() != null ? e.getSeverity() : "Unknown",
                        "treatment", e.getTreatment() != null ? e.getTreatment() : "",
                        "recovery_status", e.getRecoveryStatus() != null ? e.getRecoveryStatus() : "Monitoring"
                ));
            }
        }

        long healthyCount = records.stream().filter(r -> "Healthy".equals(r.get("disease"))).count();
        Map<String, Integer> diseaseCounts = new HashMap<>();
        Map<String, Integer> plantCounts = new HashMap<>();
        for (var r : records) {
            diseaseCounts.merge(String.valueOf(r.get("disease")), 1, Integer::sum);
            plantCounts.merge(String.valueOf(r.get("plant")), 1, Integer::sum);
        }
        String topDisease = diseaseCounts.entrySet().stream().max(Map.Entry.comparingByValue()).map(Map.Entry::getKey).orElse("N/A");
        String topPlant = plantCounts.entrySet().stream().max(Map.Entry.comparingByValue()).map(Map.Entry::getKey).orElse("N/A");
        double healthyPct = records.isEmpty() ? 0.0 : Math.round(((double) healthyCount / records.size()) * 1000.0) / 10.0;

        Map<String, Object> stats = Map.of(
                "total_records", records.size(),
                "most_frequent_disease", topDisease,
                "most_frequent_crop", topPlant,
                "healthy_percentage", healthyPct
        );
        return Map.of("records", records, "stats", stats);
    }

    private void recordHistory(String plant, String disease, String severity, String treatment, String status) {
        try {
            DiseaseHistoryEntity e = new DiseaseHistoryEntity();
            e.setDate(LocalDate.now().toString());
            e.setPlant(plant);
            e.setDisease(disease);
            e.setSeverity(severity);
            e.setTreatment(treatment);
            e.setRecoveryStatus(status);
            historyRepo.save(e);
        } catch (Exception ignored) {
        }
    }

    private void validateImageType(String contentType) {
        if (contentType == null || !ALLOWED_TYPES.contains(contentType.toLowerCase(Locale.ROOT))) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_IMAGE", "Use a JPG, PNG, or WEBP image.");
        }
    }

    private static Map<String, String> resolveTaxonomy(String plant) {
        if (plant == null) {
            return Map.of();
        }
        String key = plant.trim().toLowerCase(Locale.ROOT);
        for (var e : PLANT_DB.entrySet()) {
            if (key.contains(e.getKey()) || e.getKey().contains(key)) {
                return e.getValue();
            }
        }
        return Map.of();
    }

    private static String str(Object o, String def) {
        return o == null ? def : String.valueOf(o);
    }

    private static String firstNonBlank(String a, String b) {
        if (a != null && !a.isBlank()) {
            return a;
        }
        return b;
    }
}
