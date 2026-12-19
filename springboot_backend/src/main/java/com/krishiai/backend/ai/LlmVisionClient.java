package com.krishiai.backend.ai;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.krishiai.backend.common.error.ApiException;
import com.krishiai.backend.common.error.ServiceUnavailableException;
import com.krishiai.backend.config.AppProperties;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.imageio.ImageIO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

/**
 * Unified OpenAI-compatible REST client for OpenRouter, Groq, and OpenAI (text and multimodal vision).
 */
@Service
public class LlmVisionClient {

    private static final Logger log = LoggerFactory.getLogger(LlmVisionClient.class);
    private static final String OPENROUTER_URL = "https://openrouter.ai/api/v1/chat/completions";
    private static final String GROQ_URL = "https://api.groq.com/openai/v1/chat/completions";
    private static final String OPENAI_URL = "https://api.openai.com/v1/chat/completions";

    private final RestClient restClient;
    private final AppProperties properties;
    private final ObjectMapper objectMapper;

    public LlmVisionClient(RestClient.Builder builder, AppProperties properties, ObjectMapper objectMapper) {
        this.restClient = builder.build();
        this.properties = properties;
        this.objectMapper = objectMapper;
    }

    public boolean hasOpenRouter() {
        return !properties.getAi().getEffectiveOpenRouterKey().isBlank();
    }

    public boolean hasGroq() {
        return !properties.getAi().getGroqApiKey().isBlank();
    }

    public boolean hasOpenAi() {
        return !properties.getAi().getOpenaiApiKey().isBlank();
    }

    public String getFreeVisionModel() {
        String configured = properties.getAi().getOpenrouterFreeVisionModel();
        return (configured == null || configured.isBlank()) ? "google/gemma-4-26b-a4b-it:free" : configured.trim();
    }

    public String normalizeImageToJpegBase64(byte[] bytes, int maxDim, int maxBytes) {
        if (bytes == null || bytes.length == 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_IMAGE", "Please choose an image.");
        }
        if (bytes.length > maxBytes) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_IMAGE",
                    "Image must be " + (maxBytes / (1024 * 1024)) + " MB or smaller.");
        }
        try {
            BufferedImage src = ImageIO.read(new ByteArrayInputStream(bytes));
            if (src == null) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_IMAGE", "The uploaded file is not a valid image.");
            }
            int w = src.getWidth();
            int h = src.getHeight();
            int targetW = w;
            int targetH = h;
            if (w > maxDim || h > maxDim) {
                double scale = Math.min((double) maxDim / w, (double) maxDim / h);
                targetW = Math.max(1, (int) Math.round(w * scale));
                targetH = Math.max(1, (int) Math.round(h * scale));
            }
            BufferedImage rgb = new BufferedImage(targetW, targetH, BufferedImage.TYPE_INT_RGB);
            Graphics2D g = rgb.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.drawImage(src, 0, 0, targetW, targetH, null);
            g.dispose();

            ByteArrayOutputStream out = new ByteArrayOutputStream();
            if (!ImageIO.write(rgb, "jpg", out)) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_IMAGE", "Could not encode image.");
            }
            return Base64.getEncoder().encodeToString(out.toByteArray());
        } catch (ApiException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_IMAGE", "The uploaded file is not a valid image.");
        }
    }

    /**
     * Converts image bytes to a JPEG data URL, or falls back to original WebP bytes if the JVM lacks a WebP ImageIO plugin.
     */
    public String toImageDataUrl(byte[] bytes, String contentType, int maxDim, int maxBytes) {
        if ("image/webp".equalsIgnoreCase(contentType)) {
            try {
                return "data:image/jpeg;base64," + normalizeImageToJpegBase64(bytes, maxDim, maxBytes);
            } catch (ApiException ex) {
                if (bytes != null && bytes.length > 0 && bytes.length <= maxBytes && isWebpSignature(bytes)) {
                    return "data:image/webp;base64," + Base64.getEncoder().encodeToString(bytes);
                }
                throw ex;
            }
        }
        return "data:image/jpeg;base64," + normalizeImageToJpegBase64(bytes, maxDim, maxBytes);
    }

    private static boolean isWebpSignature(byte[] b) {
        return b.length >= 12
                && b[0] == 'R' && b[1] == 'I' && b[2] == 'F' && b[3] == 'F'
                && b[8] == 'W' && b[9] == 'E' && b[10] == 'B' && b[11] == 'P';
    }

    public String completeOpenRouter(String model, List<Map<String, Object>> messages,
                                     int maxTokens, double temperature, boolean jsonMode) {
        String key = properties.getAi().getEffectiveOpenRouterKey();
        if (key.isBlank()) {
            throw new ServiceUnavailableException("OPENROUTER_API_KEY is not configured on the server.");
        }
        return callChatCompletions(
                OPENROUTER_URL,
                key,
                Map.of("HTTP-Referer", "https://krishi-ai.vercel.app", "X-Title", "Krishi-AI"),
                model, messages, maxTokens, temperature, jsonMode
        );
    }

    public String completeGroq(String model, List<Map<String, Object>> messages,
                               int maxTokens, double temperature, boolean jsonMode) {
        String key = properties.getAi().getGroqApiKey();
        if (key.isBlank()) {
            throw new ServiceUnavailableException("GROQ_API_KEY is not configured on the server.");
        }
        return callChatCompletions(GROQ_URL, key, Map.of(), model, messages, maxTokens, temperature, jsonMode);
    }

    public String completeOpenAi(String model, List<Map<String, Object>> messages,
                                 int maxTokens, double temperature, boolean jsonMode) {
        String key = properties.getAi().getOpenaiApiKey();
        if (key.isBlank()) {
            throw new ServiceUnavailableException("OPENAI_API_KEY is not configured on the server.");
        }
        return callChatCompletions(OPENAI_URL, key, Map.of(), model, messages, maxTokens, temperature, jsonMode);
    }

    public String completeOpenRouterWithFallback(List<String> models, List<Map<String, Object>> messages,
                                                 int maxTokens, double temperature, boolean jsonMode) {
        if (!hasOpenRouter()) {
            throw new ServiceUnavailableException("OPENROUTER_API_KEY is not configured on the server.");
        }
        boolean paymentRequired = false;
        for (String model : models) {
            try {
                String reply = completeOpenRouter(model, messages, maxTokens, temperature, jsonMode);
                if (reply != null && !reply.isBlank()) {
                    return reply.trim();
                }
            } catch (HttpClientErrorException ex) {
                if (ex.getStatusCode().value() == 402) {
                    paymentRequired = true;
                } else if (ex.getStatusCode().value() == 400 && jsonMode) {
                    // Some OpenRouter free models reject response_format=json_object
                    try {
                        String reply = completeOpenRouter(model, messages, maxTokens, temperature, false);
                        if (reply != null && !reply.isBlank()) {
                            return reply.trim();
                        }
                    } catch (Exception retryEx) {
                        log.warn("OpenRouter model {} retry without jsonMode failed: {}", model, retryEx.getMessage());
                    }
                }
                log.warn("OpenRouter model {} failed with status {}", model, ex.getStatusCode().value());
            } catch (Exception ex) {
                log.warn("OpenRouter model {} failed: {}", model, ex.getMessage());
            }
        }
        if (paymentRequired) {
            throw new ServiceUnavailableException(
                    "Image/AI analysis needs more OpenRouter credits. Add credits or configure another provider.");
        }
        throw new ServiceUnavailableException("AI service is temporarily unavailable. Please try again later.");
    }

    public List<Map<String, Object>> visionMessage(String prompt, String imageBase64OrDataUrl) {
        String url = imageBase64OrDataUrl != null && imageBase64OrDataUrl.startsWith("data:")
                ? imageBase64OrDataUrl
                : "data:image/jpeg;base64," + imageBase64OrDataUrl;
        return List.of(Map.of(
                "role", "user",
                "content", List.of(
                        Map.of("type", "text", "text", prompt),
                        Map.of("type", "image_url", "image_url", Map.of("url", url))
                )
        ));
    }

    public Map<String, Object> parseJsonObject(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException("Empty AI JSON response");
        }
        String cleaned = raw.trim();
        if (cleaned.startsWith("```")) {
            int firstNewline = cleaned.indexOf('\n');
            int lastFence = cleaned.lastIndexOf("```");
            if (firstNewline > 0 && lastFence > firstNewline) {
                cleaned = cleaned.substring(firstNewline + 1, lastFence).trim();
            }
        }
        int start = cleaned.indexOf('{');
        int end = cleaned.lastIndexOf('}');
        if (start >= 0 && end > start) {
            cleaned = cleaned.substring(start, end + 1);
        }
        try {
            return objectMapper.readValue(cleaned, new TypeReference<>() {});
        } catch (Exception ex) {
            throw new IllegalArgumentException("Invalid JSON returned by AI provider", ex);
        }
    }

    public List<Map<String, Object>> parseJsonArray(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException("Empty AI JSON response");
        }
        int start = raw.indexOf('[');
        int end = raw.lastIndexOf(']');
        if (start < 0 || end <= start) {
            throw new IllegalArgumentException("No JSON array found in AI response");
        }
        try {
            return objectMapper.readValue(raw.substring(start, end + 1), new TypeReference<>() {});
        } catch (Exception ex) {
            throw new IllegalArgumentException("Invalid JSON array returned by AI provider", ex);
        }
    }

    private String callChatCompletions(String url, String apiKey, Map<String, String> extraHeaders,
                                       String model, List<Map<String, Object>> messages,
                                       int maxTokens, double temperature, boolean jsonMode) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", model);
        body.put("messages", messages);
        body.put("max_tokens", maxTokens);
        body.put("temperature", temperature);
        if (jsonMode) {
            body.put("response_format", Map.of("type", "json_object"));
        }

        RestClient.RequestBodySpec spec = restClient.post()
                .uri(url)
                .contentType(MediaType.APPLICATION_JSON)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + apiKey);
        for (var e : extraHeaders.entrySet()) {
            spec = spec.header(e.getKey(), e.getValue());
        }

        String rawResponse = spec.body(body).retrieve().body(String.class);
        try {
            JsonNode root = objectMapper.readTree(rawResponse);
            JsonNode contentNode = root.path("choices").path(0).path("message").path("content");
            if (contentNode.isMissingNode() || contentNode.isNull()) {
                return "";
            }
            return contentNode.asText("");
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to parse completion response", ex);
        }
    }
}
