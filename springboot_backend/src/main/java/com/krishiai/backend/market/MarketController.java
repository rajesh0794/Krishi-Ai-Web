package com.krishiai.backend.market;

import com.krishiai.backend.common.error.ApiException;
import com.krishiai.backend.security.AuthPrincipal;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/market")
public class MarketController {

    private final MarketService marketService;

    public MarketController(MarketService marketService) {
        this.marketService = marketService;
    }

    @PostMapping("/auth/quick-login")
    public Map<String, Object> quickLogin(@RequestBody Map<String, String> body) {
        Map<String, Object> res = marketService.quickAuth(body.get("role"), body.get("name"), body.get("phone"));
        @SuppressWarnings("unchecked")
        Map<String, Object> user = (Map<String, Object>) res.get("user");
        return Map.of("success", true, "message", "Authenticated as " + user.get("role"), "data", res);
    }

    @PostMapping("/auth/agent-login")
    public Map<String, Object> agentLogin(@RequestBody Map<String, String> body) {
        Map<String, Object> res = marketService.loginAgent(body.get("emailOrPhone"));
        return Map.of("success", true, "message", "Agent logged in successfully", "data", res);
    }

    @PostMapping("/auth/register-agent")
    public ResponseEntity<Map<String, Object>> registerAgent(@RequestBody Map<String, Object> body) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(Map.of("success", true, "data", marketService.registerAgent(body)));
    }

    @GetMapping("/agents")
    public Map<String, Object> agents(@RequestParam(required = false) String mandiName) {
        return Map.of("success", true, "data", marketService.getAgentsList(mandiName));
    }

    @GetMapping("/pending-agents")
    public Map<String, Object> pendingAgents() {
        return Map.of("success", true, "data", marketService.getPendingAgents());
    }

    @PostMapping("/admin/verify-agent")
    public Map<String, Object> verifyAgent(@RequestBody Map<String, String> body) {
        String agentId = body.get("agentId");
        if (agentId == null || agentId.isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "agentId is required");
        }
        return Map.of("success", true, "data", marketService.verifyAgent(agentId, body.get("action")));
    }

    @GetMapping("/prices")
    public Map<String, Object> getPrices(
            @RequestParam(required = false) String cropName,
            @RequestParam(required = false) String agentId,
            @RequestParam(required = false) String mandiName) {
        List<Map<String, Object>> prices = marketService.getLivePrices(cropName, agentId, mandiName);
        return Map.of("success", true, "count", prices.size(), "data", prices);
    }

    @PostMapping("/prices")
    public Map<String, Object> updatePrice(@AuthenticationPrincipal AuthPrincipal principal,
                                           @RequestBody Map<String, Object> body) {
        String agentId = body.get("agentId") != null ? String.valueOf(body.get("agentId"))
                : (principal != null ? principal.effectiveUserId() : null);
        String cropName = body.get("cropName") != null ? String.valueOf(body.get("cropName")) : null;
        if (agentId == null || cropName == null || !(body.get("currentPrice") instanceof Number priceNum)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR",
                    "Missing required fields: agentId, cropName, currentPrice");
        }
        double qty = body.get("availableQtyKg") instanceof Number q ? q.doubleValue() : 1000.0;
        String category = body.get("category") != null ? String.valueOf(body.get("category")) : "Vegetables";
        String trend = body.get("trend") != null ? String.valueOf(body.get("trend")) : "stable";
        String mandiName = body.get("mandiName") != null ? String.valueOf(body.get("mandiName")) : "Kuppam Market";

        var priceDoc = marketService.updateLivePrice(agentId, cropName, priceNum.doubleValue(), qty, category, trend, mandiName);
        return Map.of("success", true, "message", "Price updated successfully", "data", priceDoc);
    }

    @GetMapping("/history")
    public Map<String, Object> getHistory(@RequestParam(required = false) String cropName,
                                          @RequestParam(required = false) String mandiName) {
        return Map.of("success", true, "data", marketService.getPriceHistory(cropName, mandiName));
    }

    @GetMapping("/contracts")
    public Map<String, Object> getContracts(@AuthenticationPrincipal AuthPrincipal principal,
                                            @RequestParam(required = false) String userId,
                                            @RequestParam(required = false) String role) {
        String uid = (userId != null && !userId.isBlank()) ? userId : (principal != null ? principal.effectiveUserId() : null);
        String r = (role != null && !role.isBlank()) ? role : (principal != null ? principal.role() : "farmer");
        if (uid == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "userId query param or authenticated user required");
        }
        return Map.of("success", true, "data", marketService.getContracts(uid, r));
    }

    @PostMapping("/contracts")
    public ResponseEntity<Map<String, Object>> createContract(@AuthenticationPrincipal AuthPrincipal principal,
                                                              @RequestBody Map<String, Object> body) {
        String farmerId = body.get("farmerId") != null ? String.valueOf(body.get("farmerId"))
                : (principal != null ? principal.effectiveUserId() : null);
        String agentId = body.get("agentId") != null ? String.valueOf(body.get("agentId")) : null;
        String cropName = body.get("cropName") != null ? String.valueOf(body.get("cropName")) : null;
        if (farmerId == null || agentId == null || cropName == null
                || !(body.get("quantityKg") instanceof Number qtyNum)
                || !(body.get("lockedPricePerKg") instanceof Number priceNum)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR",
                    "Missing required contract fields (farmerId, agentId, cropName, quantityKg, lockedPricePerKg)");
        }
        String mandiName = body.get("mandiName") != null ? String.valueOf(body.get("mandiName")) : "Kuppam Market";
        String notes = body.get("notes") != null ? String.valueOf(body.get("notes")) : "";
        var contract = marketService.createContract(
                farmerId, agentId, cropName, qtyNum.doubleValue(), priceNum.doubleValue(), mandiName, notes);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(Map.of("success", true, "message", "Contract booked successfully", "data", contract));
    }

    @PatchMapping("/contracts/{id}")
    public Map<String, Object> updateContractStatus(@PathVariable String id, @RequestBody Map<String, String> body) {
        String status = body.get("status");
        if (status == null || status.isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "Status field is required");
        }
        var updated = marketService.updateContractStatus(id, status, body.get("notes"));
        return Map.of("success", true, "message", "Contract updated to " + status, "data", updated);
    }

    @PostMapping("/seed")
    public Map<String, Object> seed() {
        Map<String, Object> res = new java.util.LinkedHashMap<>(marketService.seedMarketData());
        res.put("success", true);
        return res;
    }
}
