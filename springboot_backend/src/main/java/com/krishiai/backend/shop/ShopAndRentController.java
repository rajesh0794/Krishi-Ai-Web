package com.krishiai.backend.shop;

import com.krishiai.backend.common.error.ApiException;
import com.krishiai.backend.security.AuthPrincipal;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ShopAndRentController {

    public record RentProduct(int id, String name, int pricePerDay, boolean available, String category) {}
    public record RentOrderRequest(Integer productId, Integer days) {}

    private static final List<RentProduct> RENT_PRODUCTS = List.of(
            new RentProduct(1, "Tractor", 1500, true, "heavy"),
            new RentProduct(2, "Seed Drill", 600, true, "seeding"),
            new RentProduct(3, "Sprayer", 400, true, "spraying"),
            new RentProduct(4, "Power Tiller", 800, true, "heavy"),
            new RentProduct(5, "Harvester", 2000, true, "heavy")
    );

    private final ShopProductRepository shopRepo;
    private final RentOrderRepository rentOrderRepo;

    public ShopAndRentController(ShopProductRepository shopRepo, RentOrderRepository rentOrderRepo) {
        this.shopRepo = shopRepo;
        this.rentOrderRepo = rentOrderRepo;
        seedShopIfEmpty();
    }

    private void seedShopIfEmpty() {
        if (shopRepo.count() == 0) {
            saveSeed("Organic NPK Bio-Fertilizer (25kg)", "Balanced microbial bio-fertilizer for cereals and vegetables.", 650, "Fertilizers", "KrishiGreen");
            saveSeed("Knapsack Battery Sprayer 16L", "12V rechargeable agricultural sprayer with brass nozzles.", 2850, "Equipment", "AgroTech");
            saveSeed("Drip Irrigation Kit (1 Acre)", "Complete inline drip tubing and emitters for row crops.", 8900, "Irrigation", "JalFlow");
            saveSeed("Hybrid Tomato Seeds (F1)", "High-yield disease-tolerant tomato seeds.", 420, "Seeds", "KisanSeeds");
            saveSeed("Digital Soil pH & Moisture Meter", "3-in-1 soil tester for field pH, moisture, and light.", 980, "Sensors", "AgriSense");
        }
    }

    private void saveSeed(String name, String desc, double price, String cat, String brand) {
        ShopProductEntity p = new ShopProductEntity();
        p.setName(name);
        p.setDescription(desc);
        p.setPrice(price);
        p.setCategory(cat);
        p.setBrand(brand);
        p.setAvailable(true);
        shopRepo.save(p);
    }

    @GetMapping("/api/rent/products")
    public List<RentProduct> rentProducts() {
        return RENT_PRODUCTS.stream().filter(RentProduct::available).toList();
    }

    @PostMapping("/api/rent/order")
    public ResponseEntity<Map<String, Object>> placeRentOrder(@AuthenticationPrincipal AuthPrincipal principal,
                                                              @RequestBody RentOrderRequest req) {
        if (req.productId() == null || req.days() == null || req.days() <= 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "productId and positive days are required");
        }
        RentProduct product = RENT_PRODUCTS.stream()
                .filter(p -> p.id() == req.productId())
                .findFirst()
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "NOT_FOUND", "Product not found"));
        if (!product.available()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "UNAVAILABLE", "Product not available");
        }
        RentOrderEntity order = new RentOrderEntity();
        order.setUserId(principal.effectiveUserId());
        order.setProductId(product.id());
        order.setProductName(product.name());
        order.setDays(req.days());
        order.setTotalCost(product.pricePerDay() * req.days());
        order.setStatus("confirmed");
        RentOrderEntity saved = rentOrderRepo.save(order);
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("message", "Order placed", "order", saved));
    }

    @GetMapping("/api/shop/products")
    public Map<String, Object> listProducts(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int limit,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) Double minPrice,
            @RequestParam(required = false) Double maxPrice,
            @RequestParam(defaultValue = "latest") String sort) {
        String q = search == null ? "" : search.trim().toLowerCase(Locale.ROOT);
        List<ShopProductEntity> filtered = shopRepo.findAll().stream()
                .filter(ShopProductEntity::isAvailable)
                .filter(p -> q.isEmpty()
                        || p.getName().toLowerCase(Locale.ROOT).contains(q)
                        || (p.getDescription() != null && p.getDescription().toLowerCase(Locale.ROOT).contains(q)))
                .filter(p -> category == null || category.isBlank() || category.equalsIgnoreCase(p.getCategory()))
                .filter(p -> minPrice == null || p.getPrice() >= minPrice)
                .filter(p -> maxPrice == null || p.getPrice() <= maxPrice)
                .sorted((a, b) -> switch (sort) {
                    case "price_asc" -> Double.compare(a.getPrice(), b.getPrice());
                    case "price_desc" -> Double.compare(b.getPrice(), a.getPrice());
                    default -> Long.compare(b.getId(), a.getId());
                })
                .toList();

        int safePage = Math.max(1, page);
        int safeLimit = Math.max(1, Math.min(100, limit));
        int from = Math.min((safePage - 1) * safeLimit, filtered.size());
        int to = Math.min(from + safeLimit, filtered.size());
        int pages = (int) Math.ceil((double) filtered.size() / safeLimit);

        return Map.of(
                "products", filtered.subList(from, to),
                "total", filtered.size(),
                "page", safePage,
                "pages", pages
        );
    }

    @GetMapping("/api/shop/products/search")
    public Map<String, Object> searchProducts(
            @RequestParam(defaultValue = "") String q,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int limit,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) Double minPrice,
            @RequestParam(required = false) Double maxPrice,
            @RequestParam(defaultValue = "latest") String sort) {
        return listProducts(page, limit, q, category, minPrice, maxPrice, sort);
    }

    @GetMapping("/api/shop/products/{id}")
    public ShopProductEntity getProduct(@PathVariable Long id) {
        return shopRepo.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Product not found"));
    }
}
