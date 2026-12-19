package com.krishiai.backend.prices;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import java.util.Map;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Validated
public class PriceController {

    private final MandiPriceService mandiService;
    private final PriceForecastEngine forecastEngine;

    public PriceController(MandiPriceService mandiService, PriceForecastEngine forecastEngine) {
        this.mandiService = mandiService;
        this.forecastEngine = forecastEngine;
    }

    public record CommodityRequest(String cropName, String crop_name) {}

    @GetMapping("/api/prices/mandi")
    public Map<String, Object> mandiPrices(
            @RequestParam(defaultValue = "0") @Min(0) int offset,
            @RequestParam(defaultValue = "100") @Min(1) @Max(100) int limit,
            @RequestParam(defaultValue = "") @Size(max = 100) String commodity,
            @RequestParam(defaultValue = "") @Size(max = 100) String state) {
        return mandiService.fetchMandiPrices(offset, limit, commodity, state);
    }

    @GetMapping({"/api/prices/overview", "/api/priceprediction/overview"})
    public Map<String, Object> overview() {
        return forecastEngine.getOverview();
    }

    @PostMapping({"/api/prices/commodity", "/api/priceprediction/detail"})
    public Map<String, Object> detail(@RequestBody CommodityRequest req) {
        String name = (req.cropName() != null && !req.cropName().isBlank()) ? req.cropName() : req.crop_name();
        return forecastEngine.getCommodityDetail(name);
    }

    @GetMapping("/api/priceprediction/commodities")
    public Map<String, Object> commodities() {
        return Map.of("commodities", forecastEngine.listCommodities());
    }
}
