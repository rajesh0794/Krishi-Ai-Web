package com.krishiai.backend.crop;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.krishiai.backend.common.error.ApiException;
import com.krishiai.backend.security.AuthPrincipal;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
public class CropController {

    private final CropMlService cropMlService;
    private final CropRotationService rotationService;
    private final CropIdentificationService identificationService;
    private final CropHistoryRepository historyRepo;
    private final ObjectMapper mapper;

    public CropController(CropMlService cropMlService,
                          CropRotationService rotationService,
                          CropIdentificationService identificationService,
                          CropHistoryRepository historyRepo,
                          ObjectMapper mapper) {
        this.cropMlService = cropMlService;
        this.rotationService = rotationService;
        this.identificationService = identificationService;
        this.historyRepo = historyRepo;
        this.mapper = mapper;
    }

    public record CropPredictRequest(
            String category,
            @NotNull @DecimalMin("0") @JsonAlias("nitrogen") Double Nitrogen,
            @NotNull @DecimalMin("0") @JsonAlias("phosphorus") Double Phosphorus,
            @NotNull @DecimalMin("0") @JsonAlias("potassium") Double Potassium,
            @NotNull @DecimalMin("-50") @DecimalMax("60") @JsonAlias("temperature") Double Temperature,
            @NotNull @DecimalMin("0") @DecimalMax("100") @JsonAlias("humidity") Double Humidity,
            @NotNull @DecimalMin("0") @DecimalMax("14") @JsonAlias("pH") Double ph,
            @NotNull @DecimalMin("0") @JsonAlias("rainfall") Double Rainfall
    ) {}

    public record RotationRequest(
            @JsonProperty("Previous Crop") @JsonAlias("previous_crop") String previousCrop,
            @JsonProperty("Soil Type") @JsonAlias("soil_type") String soilType,
            @JsonProperty("Moisture Level") @JsonAlias("moisture_level") Double moistureLevel,
            @JsonProperty("Nitrogen (N)") @JsonAlias("nitrogen") Double nitrogen,
            @JsonProperty("Phosphorus (P)") @JsonAlias("phosphorus") Double phosphorus,
            @JsonProperty("Potassium (K)") @JsonAlias("potassium") Double potassium
    ) {}

    public record RotationPlanRequest(@NotBlank @Size(max = 80) String previous_crop) {}

    public record CropIdChatRequest(
            @NotBlank @Size(max = 2000) String message,
            @Size(max = 8000) String crop_context
    ) {}

    // ---- Crop recommendation ML endpoints ----

    @PostMapping({"/api/croprecommendation/predict", "/api/crop/predict", "/api/crop/recommend-ml"})
    public CropMlService.CropPredictResponse predict(@Valid @RequestBody CropPredictRequest req) {
        return cropMlService.predict(
                req.category(), req.Nitrogen(), req.Phosphorus(), req.Potassium(),
                req.Temperature(), req.Humidity(), req.ph(), req.Rainfall());
    }

    @GetMapping("/api/croprecommendation/accuracy")
    public CropMlService.AccuracyResponse accuracy(@RequestParam(required = false) String category) {
        return cropMlService.evaluateAccuracy(category);
    }

    @PostMapping({"/api/croprecommendation/recommend", "/api/rotation/recommend", "/api/crop/recommend"})
    public Map<String, Object> recommendLegacy(@RequestBody RotationRequest req) {
        return rotationService.recommendRotationMl(
                req.previousCrop(),
                req.soilType(),
                req.moistureLevel() != null ? req.moistureLevel() : 50.0,
                req.nitrogen() != null ? req.nitrogen() : 40.0,
                req.phosphorus() != null ? req.phosphorus() : 30.0,
                req.potassium() != null ? req.potassium() : 20.0
        );
    }

    @PostMapping("/api/croprotation/recommend")
    public Map<String, Object> recommendStrict(@RequestBody RotationRequest req) {
        return rotationService.recommendRotationStrict(req.previousCrop());
    }

    @PostMapping("/api/croprotationplan/generate")
    public Map<String, Object> generatePlan(@Valid @RequestBody RotationPlanRequest req) {
        return rotationService.generateThreeYearPlan(req.previous_crop());
    }

    // ---- Crop Identification ----

    @GetMapping("/api/cropidentification/health")
    public Map<String, String> identifyHealth() {
        return Map.of("status", "ok", "message", "Crop Identification API is running");
    }

    @PostMapping(value = "/api/cropidentification/identify", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Map<String, Object> identify(@RequestParam("image") MultipartFile image) throws Exception {
        if (image == null || image.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_IMAGE", "Image must be non-empty.");
        }
        return identificationService.identify(image.getBytes(), image.getContentType());
    }

    @PostMapping("/api/cropidentification/chat")
    public Map<String, Object> identifyChat(@Valid @RequestBody CropIdChatRequest req) {
        return identificationService.chat(req.message(), req.crop_context());
    }

    // ---- Crop History (Authenticated Express endpoints) ----

    @PostMapping("/api/crop/save")
    public ResponseEntity<Map<String, Object>> saveHistory(@AuthenticationPrincipal AuthPrincipal principal,
                                                           @RequestBody Map<String, Object> body) throws Exception {
        Object inputs = body.get("inputs");
        Object prediction = body.get("prediction");
        if (inputs == null || prediction == null || String.valueOf(prediction).isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "inputs and prediction are required");
        }
        CropHistoryEntity entity = new CropHistoryEntity();
        entity.setUserId(principal.effectiveUserId());
        entity.setInputsJson(mapper.writeValueAsString(inputs));
        entity.setPrediction(String.valueOf(prediction));
        if (body.get("confidence") instanceof Number n) {
            entity.setConfidence(n.doubleValue());
        }
        if (body.get("alternatives") != null) {
            entity.setAlternativesJson(mapper.writeValueAsString(body.get("alternatives")));
        }
        if (body.get("aiInsight") != null) {
            entity.setAiInsight(String.valueOf(body.get("aiInsight")));
        }
        CropHistoryEntity saved = historyRepo.save(entity);
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("message", "Saved", "record", saved));
    }

    @GetMapping("/api/crop/history")
    public List<CropHistoryEntity> getHistory(@AuthenticationPrincipal AuthPrincipal principal) {
        return historyRepo.findTop20ByUserIdOrderByCreatedAtDesc(principal.effectiveUserId());
    }

    @DeleteMapping("/api/crop/history/{id}")
    public Map<String, String> deleteHistory(@AuthenticationPrincipal AuthPrincipal principal,
                                             @PathVariable Long id) {
        CropHistoryEntity record = historyRepo.findByIdAndUserId(id, principal.effectiveUserId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Not found"));
        historyRepo.delete(record);
        return Map.of("message", "Deleted");
    }
}
