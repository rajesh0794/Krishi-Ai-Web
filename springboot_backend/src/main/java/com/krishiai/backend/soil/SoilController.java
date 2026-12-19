package com.krishiai.backend.soil;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
public class SoilController {

    private final SoilAnalysisService soilService;
    private final SoilOcrService ocrService;
    private final FertilizerService fertilizerService;
    private final SoilVisionService soilVisionService;

    public SoilController(SoilAnalysisService soilService, SoilOcrService ocrService,
                          FertilizerService fertilizerService, SoilVisionService soilVisionService) {
        this.soilService = soilService;
        this.ocrService = ocrService;
        this.fertilizerService = fertilizerService;
        this.soilVisionService = soilVisionService;
    }

    public record SoilAnalyzeRequest(
            @NotBlank String soil_type,
            @NotNull @DecimalMin("0") @JsonProperty("N") Double n,
            @NotNull @DecimalMin("0") @JsonProperty("P") Double p,
            @NotNull @DecimalMin("0") @JsonProperty("K") Double k,
            @NotNull @DecimalMin("0") @DecimalMax("14") @JsonProperty("pH") Double ph,
            @NotNull @DecimalMin("0") @JsonProperty("EC") Double ec,
            @NotNull @DecimalMin("0") @JsonProperty("OC") Double oc
    ) {}

    public record SoilQualityLegacyRequest(
            @NotNull @JsonProperty("N") Double n,
            @NotNull @JsonProperty("P") Double p,
            @NotNull @JsonProperty("K") Double k,
            @NotNull @JsonProperty("pH") Double ph,
            @NotNull @JsonProperty("EC") Double ec,
            @NotNull @JsonProperty("OC") Double oc
    ) {}

    public record SoilTestRequest(
            @NotNull @DecimalMin("0") @DecimalMax("500") Double nitrogen,
            @NotNull @DecimalMin("0") @DecimalMax("300") Double phosphorus,
            @NotNull @DecimalMin("0") @DecimalMax("500") Double potassium,
            @NotNull @DecimalMin("0") @DecimalMax("14") Double ph,
            @NotNull @DecimalMin("0") @DecimalMax("10") Double organic_carbon,
            @NotNull @DecimalMin("0") @DecimalMax("10") Double ec
    ) {}

    public record FertilizerLegacyRequest(
            @NotNull @JsonProperty("Nitrogen") Double nitrogen,
            @NotNull @JsonProperty("Phosphorus") Double phosphorus,
            @NotNull @JsonProperty("Potassium") Double potassium
    ) {}

    public record SoilVisionChatRequest(
            @NotBlank String mode,
            @NotBlank @Size(max = 2000) String message,
            @Size(max = 8000) String context
    ) {}

    @PostMapping("/api/soil/analyze")
    public Map<String, Object> analyze(@Valid @RequestBody SoilAnalyzeRequest req) {
        return soilService.analyzeSoil(req.soil_type(), req.n(), req.p(), req.k(), req.ph(), req.ec(), req.oc());
    }

    @PostMapping("/api/soil/quality")
    public Map<String, String> qualityLegacy(@Valid @RequestBody SoilQualityLegacyRequest req) {
        Map<String, Object> analyzed = soilService.analyzeSoil("Loamy", req.n(), req.p(), req.k(), req.ph(), req.ec(), req.oc());
        return Map.of("prediction", String.valueOf(analyzed.get("soil_quality")));
    }

    @PostMapping("/api/soil-test")
    public Map<String, Object> saveSoilTest(@Valid @RequestBody SoilTestRequest req) {
        SoilTestRecordEntity saved = soilService.saveSoilTest(
                req.nitrogen(), req.phosphorus(), req.potassium(), req.ph(), req.organic_carbon(), req.ec());
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("id", saved.getId());
        res.put("message", "Soil test values saved successfully.");
        res.put("nitrogen", saved.getNitrogen());
        res.put("phosphorus", saved.getPhosphorus());
        res.put("potassium", saved.getPotassium());
        res.put("ph", saved.getPh());
        res.put("organic_carbon", saved.getOrganicCarbon());
        res.put("ec", saved.getEc());
        return res;
    }

    @PostMapping(value = "/api/soil-test/ocr", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Map<String, Object> ocr(@RequestParam("pdf") MultipartFile pdf) throws Exception {
        return ocrService.extractFromPdf(pdf.getBytes(), pdf.getContentType());
    }

    @PostMapping("/api/soil-health")
    public Map<String, Object> health() {
        return soilService.analyzeLatestSoilHealth();
    }

    @PostMapping(value = "/api/soil-image-analysis", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Map<String, Object> imageAnalysis(@RequestParam("image") MultipartFile image) throws Exception {
        return soilService.analyzeSoilImage(image.getBytes(), image.getContentType());
    }

    @PostMapping("/api/fertilizer-recommendation")
    public Map<String, Object> fertilizerRecommend() {
        return fertilizerService.recommendFromLatestSoil();
    }

    @PostMapping(value = "/api/fertilizer-recommendation/scan", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Map<String, String> fertilizerScan(
            @RequestParam("image") MultipartFile image,
            @RequestParam(value = "crop", defaultValue = "") String crop,
            @RequestParam(value = "soil", defaultValue = "") String soil) throws Exception {
        return fertilizerService.scanLabel(image.getBytes(), image.getContentType(), crop, soil);
    }

    @PostMapping("/api/fertilizer/predict")
    public Map<String, String> fertilizerLegacy(@Valid @RequestBody FertilizerLegacyRequest req) {
        return Map.of("Prediction", fertilizerService.predictBestFertilizerName(req.nitrogen(), req.phosphorus(), req.potassium()));
    }

    @PostMapping(value = "/api/soil-vision/analyze", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Map<String, String> visionAnalyze(
            @RequestParam(value = "mode", defaultValue = "detection") String mode,
            @RequestParam("image") MultipartFile image) throws Exception {
        return soilVisionService.analyze(image.getBytes(), image.getContentType(), mode);
    }

    @PostMapping("/api/soil-vision/chat")
    public Map<String, String> visionChat(@Valid @RequestBody SoilVisionChatRequest req) {
        return soilVisionService.chat(req.mode(), req.message(), req.context() != null ? req.context() : "");
    }

    @PostMapping(value = "/api/soil-quality/observe", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Map<String, String> qualityObserve(@RequestParam("image") MultipartFile image) throws Exception {
        return soilVisionService.observeQuality(image.getBytes(), image.getContentType());
    }
}
