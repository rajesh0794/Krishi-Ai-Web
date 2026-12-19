package com.krishiai.backend.soil;

import com.krishiai.backend.ai.LlmVisionClient;
import com.krishiai.backend.common.error.ApiException;
import com.krishiai.backend.common.error.ServiceUnavailableException;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
public class SoilVisionService {

    private static final int MAX_IMAGE_BYTES = 10 * 1024 * 1024;
    private static final Set<String> VALID_MODES = Set.of("detection", "health_analysis", "health_rating", "visual_analysis");

    private static final Map<String, String> CHAT_SYSTEM_PROMPTS = Map.of(
            "detection", "You are a soil detection and classification specialist. Give advice on managing specific soil types, improving drainage of clay, increasing water retention of sand, fertilizing peat/chalk, and crop suitability for the identified soil type. Suggest standard soil practices first.",
            "health_analysis", "You are a professional soil health and agricultural land advisor. Provide concise, cautious guidance on soil management, organic fertilizers, compost, cover crops, soil pH adjustments, and crop suitability based on the soil context. Suggest organic and sustainable practices first. Mention when professional laboratory soil testing is recommended.",
            "health_rating", "You are a professional soil health and agricultural land advisor. Provide concise, cautious guidance on soil management, organic fertilizers, compost, cover crops, soil pH adjustments, and crop suitability based on the soil context. Suggest organic and sustainable practices first. Mention when professional laboratory soil testing is recommended.",
            "visual_analysis", "You are a professional soil image analysis advisor. Provide guidance based on visual soil traits like compaction, erosion signs, texture, aggregate size, crusting, and moisture indicators. Recommend sustainable management techniques."
    );

    private static final Map<String, String> DEFAULT_CONTEXTS = Map.of(
            "detection", "No soil classification has been performed yet.",
            "health_analysis", "No soil health analysis has been performed yet.",
            "health_rating", "No soil health analysis has been performed yet.",
            "visual_analysis", "No soil image analysis has been performed yet."
    );

    private final LlmVisionClient llmClient;

    public SoilVisionService(LlmVisionClient llmClient) {
        this.llmClient = llmClient;
    }

    public Map<String, String> analyze(byte[] imageBytes, String contentType, String mode) {
        if (!VALID_MODES.contains(mode)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_MODE",
                    "Invalid mode '" + mode + "'. Must be one of: detection, health_analysis, health_rating, visual_analysis");
        }
        if (contentType == null || !contentType.toLowerCase(Locale.ROOT).startsWith("image/")) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_IMAGE", "File must be an image (PNG, JPG, JPEG).");
        }
        String jpegB64 = llmClient.normalizeImageToJpegBase64(imageBytes, 2048, MAX_IMAGE_BYTES);
        if (!llmClient.hasOpenRouter()) {
            throw new ServiceUnavailableException("OPENROUTER_API_KEY is not configured on the server.");
        }

        String prompt = "Describe visible features of the soil photo, such as color and surface structure. "
                + "If the image is unclear or not soil, say so. Any possible soil type is tentative. "
                + "Do not infer nutrient levels, pH, soil health, water content, crop suitability, "
                + "fertilizer rates or a definitive classification from the image. Recommend soil "
                + "testing and local agricultural advice for reliable assessment.";

        String result = llmClient.completeOpenRouterWithFallback(
                List.of("particle-ai/particle-1:free", llmClient.getFreeVisionModel(), "nvidia/nemotron-3.5-super-vl:free"),
                llmClient.visionMessage(prompt, jpegB64), 600, 0.2, false);
        return Map.of("mode", mode, "result", result);
    }

    public Map<String, String> chat(String mode, String message, String context) {
        if (!VALID_MODES.contains(mode)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_MODE", "Invalid mode '" + mode + "'");
        }
        if (!llmClient.hasOpenRouter()) {
            throw new ServiceUnavailableException("OPENROUTER_API_KEY is not configured on the server.");
        }
        String soilCtx = (context == null || context.isBlank()) ? DEFAULT_CONTEXTS.get(mode) : context;
        String systemPrompt = CHAT_SYSTEM_PROMPTS.get(mode)
                + " Do not treat visual estimates as lab measurements; suggest local soil testing for nutrient and soil chemistry decisions.";

        String reply = llmClient.completeOpenRouterWithFallback(
                List.of("particle-ai/particle-1:free", llmClient.getFreeVisionModel(), "nvidia/nemotron-3.5-super-vl:free"),
                List.of(
                        Map.of("role", "system", "content", systemPrompt),
                        Map.of("role", "user", "content", "Soil context:\n" + soilCtx + "\n\nQuestion:\n" + message)
                ), 800, 0.3, false);
        return Map.of("reply", reply);
    }

    public Map<String, String> observeQuality(byte[] imageBytes, String contentType) {
        if (contentType == null || !Set.of("image/jpeg", "image/jpg", "image/png", "image/webp")
                .contains(contentType.toLowerCase(Locale.ROOT))) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_IMAGE", "Upload a JPG, PNG or WEBP image.");
        }
        String jpegB64 = llmClient.normalizeImageToJpegBase64(imageBytes, 2048, MAX_IMAGE_BYTES);
        if (!llmClient.hasOpenRouter()) {
            throw new ServiceUnavailableException("Soil image analysis is not configured on the server.");
        }

        String prompt = "Examine this photo for visible soil. Describe visible color, surface and any obvious features, "
                + "then cautiously list possible soil categories only if there is evidence, with uncertainty. "
                + "If it is not soil or is unclear, say so. Do not infer nutrient levels, pH, salinity, organic carbon, "
                + "moisture, fertility score, contaminants, crop suitability, fertilizer doses or a definitive soil type "
                + "from the photo. Suggest a soil laboratory test and a local agricultural expert for classification "
                + "and land suitability. Clearly distinguish observation from speculation.";

        String text = llmClient.completeOpenRouterWithFallback(
                List.of(llmClient.getFreeVisionModel(), "openai/gpt-4o-mini"),
                llmClient.visionMessage(prompt, jpegB64), 600, 0.2, false);
        return Map.of("observation", text);
    }
}
