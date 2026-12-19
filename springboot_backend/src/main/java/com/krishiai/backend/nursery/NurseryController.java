package com.krishiai.backend.nursery;

import com.krishiai.backend.common.error.ApiException;
import com.krishiai.backend.security.AuthPrincipal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/nursery")
public class NurseryController {

    private final NurseryService nurseryService;

    public NurseryController(NurseryService nurseryService) {
        this.nurseryService = nurseryService;
    }

    // ---- Public Marketplace Endpoints ----

    @GetMapping("/search")
    public Map<String, Object> search(@RequestParam(required = false) String query,
                                      @RequestParam(required = false) Double lat,
                                      @RequestParam(required = false) Double lng,
                                      @RequestParam Map<String, String> allParams) {
        return nurseryService.executeSearch(query, lat, lng, allParams);
    }

    @GetMapping("/smart-search")
    public Map<String, Object> smartSearch(@RequestParam(required = false) String query,
                                           @RequestParam(required = false) Double lat,
                                           @RequestParam(required = false) Double lng) {
        return nurseryService.executeSearch(query, lat, lng, Map.of());
    }

    @GetMapping("/suggestions")
    public Map<String, Object> suggestions(@RequestParam(required = false) String query,
                                           @RequestParam(required = false) Double lat,
                                           @RequestParam(required = false) Double lng) {
        return nurseryService.getSearchSuggestions(query, lat, lng);
    }

    @GetMapping("/home")
    public Map<String, Object> home(@RequestParam(required = false) Double lat,
                                    @RequestParam(required = false) Double lng) {
        return nurseryService.getHomeFeed(lat, lng);
    }

    @GetMapping("/categories")
    public List<Map<String, Object>> categories() {
        return nurseryService.getCategories();
    }

    @GetMapping("/crops")
    public List<Map<String, Object>> cropsByCategory(@RequestParam(required = false) String category,
                                                     @RequestParam(required = false) Double lat,
                                                     @RequestParam(required = false) Double lng) {
        return nurseryService.getCropsByCategory(category, lat, lng);
    }

    @GetMapping("/crops/{id}")
    public Map<String, Object> cropDetails(@PathVariable String id) {
        Map<String, Object> crop = nurseryService.getCropDetails(id);
        if (crop == null) throw new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Crop not found");
        return crop;
    }

    @GetMapping("/map")
    public Map<String, Object> map(@RequestParam(required = false) Double lat,
                                   @RequestParam(required = false) Double lng) {
        return nurseryService.getMapData(lat, lng);
    }

    @GetMapping("/reviews/{id}")
    public List<Map<String, Object>> reviews(@PathVariable String id) {
        return nurseryService.getReviews(id);
    }

    @GetMapping("/detail/{id}")
    public Map<String, Object> detail(@PathVariable String id) {
        Map<String, Object> n = nurseryService.getNurseryDetail(id);
        if (n == null) throw new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Nursery not found");
        return n;
    }

    @GetMapping("/plants/search")
    public List<Map<String, Object>> legacySearch(@RequestParam(required = false) String query,
                                                  @RequestParam(required = false) Double lat,
                                                  @RequestParam(required = false) Double lng) {
        return nurseryService.searchPlantsLegacy(query, lat, lng);
    }

    @PostMapping("/seed")
    public Map<String, Object> seed() {
        Map<String, Object> res = new LinkedHashMap<>(nurseryService.seedDatabase());
        res.put("message", "Database seeded successfully");
        return res;
    }

    // ---- Farmer Authenticated Endpoints ----

    @PostMapping("/orders")
    @PreAuthorize("hasAnyRole('FARMER','CUSTOMER','ADMIN')")
    @SuppressWarnings("unchecked")
    public ResponseEntity<Map<String, Object>> createOrder(@AuthenticationPrincipal AuthPrincipal principal,
                                                           @RequestBody Map<String, Object> body) {
        String nurseryId = body.get("nursery_id") != null ? String.valueOf(body.get("nursery_id")) : null;
        List<Map<String, Object>> items = body.get("items") instanceof List<?> list ? (List<Map<String, Object>>) list : null;
        var order = nurseryService.createOrder(
                principal.effectiveUserId(),
                nurseryId,
                items,
                body.get("fulfillment_type") != null ? String.valueOf(body.get("fulfillment_type")) : "pickup",
                body.get("payment_method") != null ? String.valueOf(body.get("payment_method")) : "cod",
                body.get("address") != null ? String.valueOf(body.get("address")) : ""
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(order);
    }

    @GetMapping("/orders")
    public List<Map<String, Object>> orders(@AuthenticationPrincipal AuthPrincipal principal) {
        String role = principal.role() == null ? "farmer" : principal.role().toLowerCase();
        if ("farmer".equals(role) || "customer".equals(role)) {
            return nurseryService.getFarmerOrders(principal.effectiveUserId());
        }
        if ("nursery".equals(role)) {
            Map<String, Object> profile = nurseryService.getProfileByUserId(principal.effectiveUserId());
            if (profile == null) throw new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Nursery not found");
            return nurseryService.getNurseryOrders(String.valueOf(profile.get("id")));
        }
        throw new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN", "Access denied");
    }

    @PostMapping("/reviews")
    @PreAuthorize("hasAnyRole('FARMER','CUSTOMER','ADMIN')")
    public ResponseEntity<Map<String, Object>> addReview(@AuthenticationPrincipal AuthPrincipal principal,
                                                         @RequestBody Map<String, Object> body) {
        String nurseryId = body.get("nursery_id") != null ? String.valueOf(body.get("nursery_id")) : null;
        int rating = body.get("rating") instanceof Number n ? n.intValue() : 0;
        String comment = body.get("comment") != null ? String.valueOf(body.get("comment")) : "";
        return ResponseEntity.status(HttpStatus.CREATED).body(
                nurseryService.addReview(principal.effectiveUserId(), principal.name(), nurseryId, rating, comment));
    }

    @PostMapping("/wishlist")
    public Map<String, Object> toggleWishlist(@AuthenticationPrincipal AuthPrincipal principal,
                                              @RequestBody Map<String, String> body) {
        return nurseryService.toggleWishlist(principal.effectiveUserId(), body.get("type"), body.get("item_id"));
    }

    @GetMapping("/wishlist")
    public Map<String, Object> getWishlist(@AuthenticationPrincipal AuthPrincipal principal,
                                           @RequestParam(required = false) Double lat,
                                           @RequestParam(required = false) Double lng) {
        return nurseryService.getWishlist(principal.effectiveUserId(), lat, lng);
    }

    @GetMapping("/recommendations")
    @PreAuthorize("hasAnyRole('FARMER','CUSTOMER','ADMIN')")
    public Map<String, Object> recommendations(@AuthenticationPrincipal AuthPrincipal principal,
                                               @RequestParam(defaultValue = "6") int limit) {
        return nurseryService.getAIRecommendations(principal.effectiveUserId(), limit);
    }

    @PostMapping("/chat")
    public Map<String, Object> getOrCreateChat(@AuthenticationPrincipal AuthPrincipal principal,
                                               @RequestBody Map<String, String> body) {
        return nurseryService.getOrCreateChat(principal.effectiveUserId(), body.get("nursery_id"));
    }

    @PostMapping("/chat/{id}/message")
    public ResponseEntity<List<Map<String, Object>>> sendMessage(@AuthenticationPrincipal AuthPrincipal principal,
                                                                 @PathVariable String id,
                                                                 @RequestBody Map<String, String> body) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(nurseryService.sendChatMessage(id, principal.effectiveUserId(), body.get("text")));
    }

    // ---- Nursery Owner Endpoints ----

    @PostMapping("/register")
    @PreAuthorize("hasAnyRole('NURSERY','ADMIN')")
    public ResponseEntity<Map<String, Object>> register(@AuthenticationPrincipal AuthPrincipal principal,
                                                        @RequestBody Map<String, Object> body) {
        Map<String, Object> nursery = nurseryService.registerNursery(principal.effectiveUserId(), body);
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("message", "Nursery registered successfully", "nursery", nursery));
    }

    @GetMapping("/profile")
    @PreAuthorize("hasAnyRole('NURSERY','ADMIN')")
    public Map<String, Object> getProfile(@AuthenticationPrincipal AuthPrincipal principal) {
        Map<String, Object> p = nurseryService.getProfileByUserId(principal.effectiveUserId());
        if (p == null) throw new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Nursery profile not found. Please register first.");
        return p;
    }

    @PutMapping({"/profile", "/profile/extended"})
    @PreAuthorize("hasAnyRole('NURSERY','ADMIN')")
    public Map<String, Object> updateProfile(@AuthenticationPrincipal AuthPrincipal principal,
                                             @RequestBody Map<String, Object> body) {
        return Map.of("message", "Profile updated", "nursery", nurseryService.updateProfile(principal.effectiveUserId(), body));
    }

    @GetMapping("/plants")
    @PreAuthorize("hasAnyRole('NURSERY','ADMIN')")
    public List<Map<String, Object>> myPlants(@AuthenticationPrincipal AuthPrincipal principal) {
        Map<String, Object> p = nurseryService.getProfileByUserId(principal.effectiveUserId());
        if (p == null) throw new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Nursery not found. Please register first.");
        return nurseryService.getNurseryPlants(String.valueOf(p.get("id")));
    }

    @PostMapping({"/plants", "/crops"})
    @PreAuthorize("hasAnyRole('NURSERY','ADMIN')")
    public ResponseEntity<Map<String, Object>> addPlant(@AuthenticationPrincipal AuthPrincipal principal,
                                                        @RequestBody Map<String, Object> body) {
        Map<String, Object> p = nurseryService.getProfileByUserId(principal.effectiveUserId());
        if (p == null) throw new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Nursery not found. Please register first.");
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(nurseryService.addPlant(String.valueOf(p.get("id")), body));
    }

    @PutMapping("/plants/{id}")
    @PreAuthorize("hasAnyRole('NURSERY','ADMIN')")
    public Map<String, Object> updatePlant(@AuthenticationPrincipal AuthPrincipal principal,
                                           @PathVariable String id,
                                           @RequestBody Map<String, Object> body) {
        Map<String, Object> p = nurseryService.getProfileByUserId(principal.effectiveUserId());
        if (p == null) throw new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Nursery not found");
        return nurseryService.updatePlant(id, String.valueOf(p.get("id")), body);
    }

    @DeleteMapping("/plants/{id}")
    @PreAuthorize("hasAnyRole('NURSERY','ADMIN')")
    public Map<String, String> deletePlant(@AuthenticationPrincipal AuthPrincipal principal,
                                           @PathVariable String id) {
        Map<String, Object> p = nurseryService.getProfileByUserId(principal.effectiveUserId());
        if (p == null) throw new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Nursery not found");
        nurseryService.deletePlant(id, String.valueOf(p.get("id")));
        return Map.of("message", "Plant deleted");
    }

    @PutMapping("/orders/{id}")
    @PreAuthorize("hasAnyRole('NURSERY','ADMIN')")
    public Map<String, Object> updateOrder(@AuthenticationPrincipal AuthPrincipal principal,
                                           @PathVariable String id,
                                           @RequestBody Map<String, String> body) {
        Map<String, Object> p = nurseryService.getProfileByUserId(principal.effectiveUserId());
        if (p == null) throw new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Nursery not found");
        return nurseryService.updateOrderStatus(id, String.valueOf(p.get("id")), body.get("status"));
    }

    @GetMapping("/dashboard-summary")
    @PreAuthorize("hasAnyRole('NURSERY','ADMIN')")
    public Map<String, Object> dashboardSummary(@AuthenticationPrincipal AuthPrincipal principal) {
        Map<String, Object> p = nurseryService.getProfileByUserId(principal.effectiveUserId());
        if (p == null) throw new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Nursery not found");
        return nurseryService.getDashboardSummary(String.valueOf(p.get("id")));
    }

    // ---- Admin Endpoints ----

    @GetMapping("/admin/nurseries")
    @PreAuthorize("hasRole('ADMIN')")
    public List<Map<String, Object>> adminNurseries() {
        return nurseryService.getAllNurseries();
    }

    @GetMapping("/admin/orders")
    @PreAuthorize("hasRole('ADMIN')")
    public List<Map<String, Object>> adminOrders() {
        return nurseryService.getAllOrders();
    }

    @PutMapping("/admin/nurseries/{id}/status")
    @PreAuthorize("hasRole('ADMIN')")
    public Map<String, Object> adminNurseryStatus(@PathVariable String id, @RequestBody Map<String, String> body) {
        return nurseryService.updateNurseryStatus(id, body.get("status"));
    }
}
