package com.krishiai.backend.disease;

import com.krishiai.backend.common.error.ApiException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
public class DiseaseController {

    private final DiseaseService diseaseService;

    public DiseaseController(DiseaseService diseaseService) {
        this.diseaseService = diseaseService;
    }

    public record TreatmentRequest(String plant, String crop, @NotBlank String disease, String severity) {}
    public record PreventionRequest(String plant, String crop, String disease, String season, String region) {}
    public record ChatbotRequest(@NotBlank String message, String crop, Map<String, Object> context) {}

    @PostMapping(value = "/api/plant-identification", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Map<String, Object> identifyPlant(@RequestParam("images") List<MultipartFile> images) throws Exception {
        if (images == null || images.isEmpty() || images.get(0).isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_IMAGE", "Please upload at least one image.");
        }
        MultipartFile image = images.get(0);
        return diseaseService.identifyPlant(image.getBytes(), image.getContentType(), "");
    }

    @PostMapping(value = "/api/disease-detection", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Map<String, Object> detectDisease(
            @RequestParam("image") MultipartFile image,
            @RequestParam(value = "plant", defaultValue = "") String plant) throws Exception {
        if (image == null || image.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_IMAGE", "Image must be non-empty.");
        }
        return diseaseService.detectDisease(image.getBytes(), image.getContentType(), plant);
    }

    @PostMapping(value = "/api/disease-severity", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Map<String, Object> assessSeverity(
            @RequestParam("image") MultipartFile image,
            @RequestParam(value = "disease", required = false) String disease,
            @RequestParam(value = "plant", required = false) String plant) throws Exception {
        if (image == null || image.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_IMAGE", "Image must be non-empty.");
        }
        return diseaseService.assessSeverity(image.getBytes(), image.getContentType(), disease, plant);
    }

    @PostMapping("/api/treatment-recommendation")
    public Map<String, Object> treatment(@Valid @RequestBody TreatmentRequest req) {
        String plant = req.plant() != null && !req.plant().isBlank() ? req.plant() : req.crop();
        return diseaseService.getTreatment(plant, req.disease());
    }

    @PostMapping("/api/disease-prevention")
    public Map<String, Object> prevention(@RequestBody PreventionRequest req) {
        String disease = req.disease() != null && !req.disease().isBlank() ? req.disease() : "general";
        return diseaseService.getPrevention(disease);
    }

    @PostMapping("/api/disease-chatbot")
    public Map<String, String> chatbot(@Valid @RequestBody ChatbotRequest req) {
        Map<String, Object> ctx = req.context() != null ? new java.util.HashMap<>(req.context()) : new java.util.HashMap<>();
        if (req.crop() != null && !req.crop().isBlank()) {
            ctx.putIfAbsent("plant", req.crop());
        }
        return Map.of("reply", diseaseService.chatWithPlantDoctor(req.message(), ctx));
    }

    @GetMapping("/api/disease-report/pdf")
    public Map<String, String> reportPdf(
            @RequestParam(required = false) String plant,
            @RequestParam(required = false) String disease,
            @RequestParam(required = false) String severity,
            @RequestParam(required = false) String treatment,
            @RequestParam(required = false) Double confidence) {
        return diseaseService.generateDiseaseReportPdf(plant, disease, severity, treatment, confidence);
    }

    @GetMapping("/api/disease-history")
    public Map<String, Object> history() {
        return diseaseService.getDiseaseHistory();
    }

    // Legacy compatibility endpoints
    @PostMapping(value = {"/api/disease/predict", "/api/paddy/predict", "/api/sugarcane/predict"},
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Map<String, Object> legacyPredict(@RequestParam("image") MultipartFile image) throws Exception {
        if (image == null || image.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_IMAGE", "No image file provided");
        }
        Map<String, Object> result = diseaseService.detectDisease(image.getBytes(), image.getContentType(), "");
        return Map.of("prediction", result.get("disease"), "details", result);
    }
}
