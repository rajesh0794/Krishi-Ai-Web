package com.krishiai.backend.crop;

import com.krishiai.backend.ai.LlmVisionClient;
import com.krishiai.backend.common.error.ApiException;
import com.krishiai.backend.common.error.ServiceUnavailableException;
import com.krishiai.backend.disease.DiseaseService;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
public class CropIdentificationService {

    private static final Set<String> ALLOWED_TYPES = Set.of("image/jpeg", "image/jpg", "image/png", "image/webp");
    private static final int MAX_BYTES = 10 * 1024 * 1024;

    private static final Map<String, String> CROP_DESCRIPTIONS = Map.of(
            "rice", "Staple cereal crop grown in flooded paddies. Kharif season.",
            "wheat", "Rabi cereal crop. Grows in cool, dry climates.",
            "maize", "Kharif cereal. Tall stalks with cobs. High yield.",
            "cotton", "Kharif cash crop. White fluffy bolls at maturity.",
            "sugarcane", "Tall perennial grass. Kharif. Used for sugar production.",
            "tomato", "Warm-season vegetable. Red/yellow fruits on vines.",
            "potato", "Cool-season tuber crop. Underground starchy tubers.",
            "onion", "Bulb vegetable. Rabi season. Pungent smell.",
            "soybean", "Legume. Kharif. Nitrogen-fixing. High protein seeds.",
            "groundnut", "Legume. Kharif. Underground pods with oil-rich seeds."
    );

    private final LlmVisionClient llmClient;
    private final DiseaseService diseaseService;

    public CropIdentificationService(LlmVisionClient llmClient, DiseaseService diseaseService) {
        this.llmClient = llmClient;
        this.diseaseService = diseaseService;
    }

    public Map<String, Object> identify(byte[] imageBytes, String contentType) {
        if (contentType == null || !ALLOWED_TYPES.contains(contentType.toLowerCase(Locale.ROOT))) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_IMAGE",
                    "Unsupported file type: " + contentType + ". Use JPG, PNG, or WEBP.");
        }
        String imageDataUrl = llmClient.toImageDataUrl(imageBytes, contentType, 2048, MAX_BYTES);

        String prompt = "You are an expert agronomist. Identify the agricultural crop, vegetable, fruit, or plant visible in this image. "
                + "Provide your best primary crop identification even when the camera angle, distance, lighting, or focus is imperfect, "
                + "with a realistic confidence score (0-100) and up to 3 plausible alternative crop candidates. "
                + "Only return crop as \"Unknown\" if there is clearly no plant or crop in the image at all. "
                + "Reply strictly in JSON: {\"crop\": \"<common crop name>\", \"confidence\": <0-100>, "
                + "\"description\": \"<one sentence about the crop and visible traits>\", "
                + "\"alternatives\": [{\"crop\": \"<name>\", \"confidence\": <0-100>}]}";

        List<Map<String, Object>> messages = llmClient.visionMessage(prompt, imageDataUrl);

        if (llmClient.hasOpenRouter()) {
            try {
                String raw = llmClient.completeOpenRouterWithFallback(
                        List.of(llmClient.getFreeVisionModel(), "google/gemma-3-27b-it:free", "openai/gpt-4o-mini"),
                        messages, 500, 0.2, true);
                Map<String, Object> parsed = llmClient.parseJsonObject(raw);
                return buildResult(parsed, "OpenRouter");
            } catch (Exception ignored) {
            }
        }

        if (llmClient.hasGroq()) {
            try {
                String raw = llmClient.completeGroq("llama-3.2-11b-vision-preview", messages, 500, 0.2, true);
                Map<String, Object> parsed = llmClient.parseJsonObject(raw);
                return buildResult(parsed, "Groq");
            } catch (Exception ignored) {
            }
        }

        throw new ServiceUnavailableException("Crop identification failed: all AI providers are unavailable. Check your API keys.");
    }

    public Map<String, Object> chat(String message, String cropContext) {
        String reply = diseaseService.chatWithPlantDoctor(
                message,
                Map.of("plant", cropContext == null || cropContext.isBlank() ? "unknown" : cropContext)
        );
        return Map.of("reply", reply, "source", "AI");
    }

    private Map<String, Object> buildResult(Map<String, Object> data, String source) {
        String crop = data.get("crop") != null ? String.valueOf(data.get("crop")).trim() : "Unknown";
        if (crop.isEmpty() || "null".equalsIgnoreCase(crop)) {
            crop = "Unknown";
        }
        String desc = data.get("description") instanceof String s && !s.isBlank()
                ? s.trim()
                : CROP_DESCRIPTIONS.getOrDefault(crop.toLowerCase(Locale.ROOT), "");

        Integer confidence = parseConfidence(data.get("confidence"));
        List<Map<String, Object>> alternatives = new java.util.ArrayList<>();
        if (data.get("alternatives") instanceof List<?> altList) {
            for (Object item : altList) {
                if (item instanceof Map<?, ?> m && m.get("crop") != null) {
                    String altCrop = String.valueOf(m.get("crop")).trim();
                    if (!altCrop.isEmpty() && !altCrop.equalsIgnoreCase(crop)) {
                        Integer altConf = parseConfidence(m.get("confidence"));
                        Map<String, Object> entry = new java.util.LinkedHashMap<>();
                        entry.put("crop", altCrop);
                        entry.put("confidence", altConf != null ? altConf : 0);
                        alternatives.add(entry);
                        if (alternatives.size() >= 3) break;
                    }
                }
            }
        }

        java.util.Map<String, Object> out = new java.util.LinkedHashMap<>();
        out.put("crop_name", crop);
        out.put("confidence", confidence);
        out.put("description", desc);
        out.put("alternatives", alternatives);
        out.put("source", source);
        return out;
    }

    private static Integer parseConfidence(Object raw) {
        if (raw instanceof Number n) {
            return Math.max(0, Math.min(100, (int) Math.round(n.doubleValue())));
        }
        if (raw instanceof String s) {
            try {
                double v = Double.parseDouble(s.replace("%", "").trim());
                return Math.max(0, Math.min(100, (int) Math.round(v)));
            } catch (NumberFormatException ignored) {
            }
        }
        return null;
    }
}
