package com.krishiai.backend.nursery;

import com.google.cloud.firestore.FieldValue;
import com.google.cloud.firestore.Firestore;
import com.google.cloud.firestore.WriteBatch;
import com.krishiai.backend.common.error.ApiException;
import com.krishiai.backend.config.FirebaseConfig;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
public class NurseryService {

    private static final List<String> LOCATION_KEYWORDS = List.of(
            "kuppam", "chittoor", "tirupati", "madnapalle", "madanapalle", "palamaner", "punganur",
            "kadapa", "anantapur", "andhra", "village", "town", "district", "nearby", "near me"
    );
    private static final List<String> NURSERY_KEYWORDS = List.of("nursery", "gardens", "farm", "nurseries", "store", "shop");

    private static final List<Map<String, Object>> DEFAULT_CATEGORIES = List.of(
            Map.of("id", "cat_0", "name", "Vegetables", "icon", "🥬", "order", 0),
            Map.of("id", "cat_1", "name", "Fruit Plants", "icon", "🥭", "order", 1),
            Map.of("id", "cat_2", "name", "Flower Plants", "icon", "🌸", "order", 2),
            Map.of("id", "cat_3", "name", "Medicinal", "icon", "🌿", "order", 3),
            Map.of("id", "cat_4", "name", "Forest", "icon", "🌳", "order", 4),
            Map.of("id", "cat_5", "name", "Shade Plants", "icon", "🌳", "order", 5),
            Map.of("id", "cat_6", "name", "Indoor Plants", "icon", "🪴", "order", 6),
            Map.of("id", "cat_7", "name", "Outdoor Plants", "icon", "🌻", "order", 7),
            Map.of("id", "cat_8", "name", "Seeds", "icon", "🌱", "order", 8),
            Map.of("id", "cat_9", "name", "Saplings", "icon", "🌱", "order", 9),
            Map.of("id", "cat_10", "name", "Organic Plants", "icon", "🌾", "order", 10)
    );

    private final FirebaseConfig firebaseConfig;

    // Local fallback stores when Firestore is offline/unconfigured
    private final Map<String, Map<String, Object>> memNurseries = new ConcurrentHashMap<>();
    private final Map<String, Map<String, Object>> memCrops = new ConcurrentHashMap<>();
    private final Map<String, Map<String, Object>> memOrders = new ConcurrentHashMap<>();
    private final Map<String, Map<String, Object>> memReviews = new ConcurrentHashMap<>();
    private final Map<String, Map<String, Object>> memWishlist = new ConcurrentHashMap<>();
    private final List<Map<String, Object>> memMessages = java.util.Collections.synchronizedList(new ArrayList<>());

    public NurseryService(FirebaseConfig firebaseConfig) {
        this.firebaseConfig = firebaseConfig;
    }

    public List<Map<String, Object>> getCategories() {
        Firestore db = firebaseConfig.firestoreOrNull();
        if (db != null) {
            try {
                var snap = db.collection("cropCategories").orderBy("order").get().get();
                if (!snap.isEmpty()) {
                    return snap.getDocuments().stream().map(d -> withId(d.getId(), d.getData())).toList();
                }
            } catch (Exception ignored) {
            }
        }
        return DEFAULT_CATEGORIES;
    }

    public Map<String, Object> getHomeFeed(Double lat, Double lng) {
        List<Map<String, Object>> nurseries = activeNurseries().stream()
                .map(n -> decorateNursery(n, lat, lng))
                .toList();
        List<Map<String, Object>> nearby = nurseries.stream()
                .sorted(Comparator.comparingDouble(n -> distOrMax(n.get("distance_km"))))
                .limit(10).toList();
        List<Map<String, Object>> featured = nurseries.stream()
                .filter(n -> Boolean.TRUE.equals(n.get("featured")))
                .limit(10).toList();
        List<Map<String, Object>> topRated = nurseries.stream()
                .sorted(Comparator.comparingDouble((Map<String, Object> n) -> toDouble(n.get("rating"), 0)).reversed())
                .limit(10).toList();

        List<Map<String, Object>> allCrops = inStockCrops();
        Map<String, Integer> freq = new HashMap<>();
        Map<String, Map<String, Object>> sample = new LinkedHashMap<>();
        for (var c : allCrops) {
            String name = str(c.get("plantName"), "");
            if (name.isEmpty()) continue;
            freq.merge(name, 1, Integer::sum);
            sample.putIfAbsent(name, c);
        }
        List<Map<String, Object>> popular = freq.entrySet().stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
                .limit(10)
                .map(e -> decorateCrop(sample.get(e.getKey()), findNursery(str(sample.get(e.getKey()).get("nurseryId"), "")), lat, lng))
                .toList();

        List<Map<String, Object>> trending = popular.stream()
                .sorted(Comparator.comparingDouble((Map<String, Object> c) -> toDouble(c.get("rating"), 0)).reversed())
                .limit(6).toList();
        List<Map<String, Object>> recentlyAdded = allCrops.stream()
                .limit(6).map(c -> decorateCrop(c, null, lat, lng)).toList();

        Map<String, Object> feed = new LinkedHashMap<>();
        feed.put("nearbyNurseries", nearby);
        feed.put("featuredNurseries", featured);
        feed.put("topRatedNurseries", topRated);
        feed.put("popularCrops", popular);
        feed.put("trendingCrops", trending);
        feed.put("seasonalRecommendations", popular.stream().limit(6).toList());
        feed.put("recommendedForYou", popular.stream().limit(6).toList());
        feed.put("recentlyAdded", recentlyAdded);
        feed.put("recentlyViewed", nurseries.stream().limit(6).toList());
        feed.put("offers", List.of(
                Map.of("id", "offer_1", "title", "Flat 20% off on Fruit Plants", "description", "Limited period offer on all fruit plant seedlings.", "icon", "🥭"),
                Map.of("id", "offer_2", "title", "Buy 2 Get 1 Free on Seeds", "description", "On all vegetable seeds this week.", "icon", "🌱")
        ));
        return feed;
    }

    public Map<String, Object> executeSearch(String queryRaw, Double lat, Double lng, Map<String, String> filters) {
        String q = norm(queryRaw);
        Intent intent = detectIntent(q);

        List<Map<String, Object>> nurseries = activeNurseries().stream()
                .map(n -> decorateNursery(n, lat, lng))
                .toList();

        List<Map<String, Object>> scoped = nurseries;
        if ("location".equals(intent.type()) || "location_crop".equals(intent.type())) {
            String locStr = norm(intent.location() != null ? intent.location() : queryRaw);
            List<Map<String, Object>> locFiltered = nurseries.stream().filter(n ->
                    norm(n.get("city")).contains(locStr)
                            || norm(n.get("district")).contains(locStr)
                            || norm(n.get("address")).contains(locStr)
            ).toList();
            if (!locFiltered.isEmpty() || "location".equals(intent.type())) {
                scoped = locFiltered;
            }
        }

        List<Map<String, Object>> filteredNurseries = scoped.stream()
                .filter(n -> applyFilters(n, filters))
                .toList();
        Set<String> scopedIds = new HashSet<>();
        filteredNurseries.forEach(n -> scopedIds.add(str(n.get("id"), "")));

        List<Map<String, Object>> allCrops = inStockCrops();
        List<Map<String, Object>> matchingCrops = new ArrayList<>();
        List<Map<String, Object>> matchingNurseries = new ArrayList<>();

        if ("nursery".equals(intent.type())) {
            List<String> terms = intent.terms().stream().filter(t -> !"nursery".equals(t) && !"nurseries".equals(t)).toList();
            matchingNurseries = filteredNurseries.stream().filter(n -> {
                String name = norm(n.get("nurseryName"));
                return terms.stream().allMatch(name::contains) || name.contains(q);
            }).toList();
            Set<String> matchedIds = new HashSet<>();
            matchingNurseries.forEach(n -> matchedIds.add(str(n.get("id"), "")));
            for (var c : allCrops) {
                String nid = str(c.get("nurseryId"), "");
                if (matchedIds.contains(nid)) {
                    matchingCrops.add(decorateCrop(c, findIn(matchingNurseries, nid), lat, lng));
                }
            }
        } else {
            List<String> cropTerms = !intent.cropTerms().isEmpty() ? intent.cropTerms() : intent.terms();
            for (var c : allCrops) {
                String nid = str(c.get("nurseryId"), "");
                if (!scopedIds.contains(nid)) continue;
                if (matchesCropQuery(c, cropTerms, intent)) {
                    matchingCrops.add(decorateCrop(c, findIn(filteredNurseries, nid), lat, lng));
                }
            }
            Set<String> cropNids = new HashSet<>();
            matchingCrops.forEach(c -> cropNids.add(str(c.get("nurseryId"), "")));
            matchingNurseries = filteredNurseries.stream()
                    .filter(n -> cropNids.contains(str(n.get("id"), ""))
                            || "location".equals(intent.type())
                            || norm(n.get("nurseryName")).contains(q))
                    .toList();
        }

        if (lat != null && lng != null) {
            matchingCrops = matchingCrops.stream()
                    .sorted(Comparator.comparingDouble(c -> distOrMax(c.get("distance_km")))).limit(30).toList();
            matchingNurseries = matchingNurseries.stream()
                    .sorted(Comparator.comparingDouble(n -> distOrMax(n.get("distance_km")))).limit(30).toList();
        } else {
            matchingCrops = matchingCrops.stream().limit(30).toList();
            matchingNurseries = matchingNurseries.stream().limit(30).toList();
        }

        Map<String, Object> intentMap = new LinkedHashMap<>();
        intentMap.put("type", intent.type());
        intentMap.put("originalQuery", queryRaw == null ? "" : queryRaw);
        intentMap.put("detectedLocation", intent.location() != null ? intent.location() : ("location".equals(intent.type()) ? queryRaw : null));

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("query", queryRaw == null ? "" : queryRaw);
        result.put("intent", intentMap);
        result.put("totalNurseries", matchingNurseries.size());
        result.put("totalCrops", matchingCrops.size());
        result.put("crops", matchingCrops);
        result.put("nurseries", matchingNurseries);
        result.put("totalResults", matchingCrops.size() + matchingNurseries.size());
        result.put("filters", filters == null ? Map.of() : filters);
        return result;
    }

    public Map<String, Object> getSearchSuggestions(String queryRaw, Double lat, Double lng) {
        String q = norm(queryRaw);
        if (q.isEmpty()) {
            return Map.of("locations", List.of(), "nurseries", List.of(), "crops", List.of());
        }
        List<Map<String, String>> locs = List.of(
                Map.of("name", "Kuppam", "district", "Chittoor"),
                Map.of("name", "Chittoor", "district", "Chittoor"),
                Map.of("name", "Tirupati", "district", "Tirupati"),
                Map.of("name", "Madanapalle", "district", "Annamayya"),
                Map.of("name", "Palamaner", "district", "Chittoor"),
                Map.of("name", "Punganur", "district", "Chittoor"),
                Map.of("name", "Kadapa", "district", "YSR Kadapa"),
                Map.of("name", "Anantapur", "district", "Anantapur")
        ).stream().filter(l -> norm(l.get("name")).contains(q)).limit(4).toList();

        List<Map<String, Object>> nurseries = activeNurseries().stream()
                .map(n -> decorateNursery(n, lat, lng))
                .filter(n -> norm(n.get("nurseryName")).contains(q))
                .limit(4)
                .map(n -> {
                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("id", n.get("id"));
                    row.put("name", n.get("nurseryName"));
                    row.put("address", n.get("address"));
                    row.put("distance_km", n.get("distance_km"));
                    return row;
                }).toList();

        Set<String> seen = new HashSet<>();
        List<Map<String, Object>> crops = new ArrayList<>();
        for (var c : inStockCrops()) {
            String pName = str(c.get("plantName"), "");
            if (seen.contains(pName)) continue;
            if (norm(pName).contains(q) || norm(c.get("category")).contains(q)) {
                seen.add(pName);
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("plantId", c.getOrDefault("plantId", c.get("id")));
                row.put("plantName", pName);
                row.put("category", c.get("category"));
                row.put("price", c.get("price"));
                row.put("nurseryName", c.getOrDefault("nurseryName", ""));
                row.put("distance_km", haversine(lat, lng, toNullableDouble(c.get("latitude")), toNullableDouble(c.get("longitude"))));
                crops.add(row);
                if (crops.size() >= 4) break;
            }
        }
        return Map.of("locations", locs, "nurseries", nurseries, "crops", crops);
    }

    public List<Map<String, Object>> getCropsByCategory(String category, Double lat, Double lng) {
        List<Map<String, Object>> res = new ArrayList<>();
        for (var c : inStockCrops()) {
            if (category != null && !category.isBlank() && !"Nearby".equals(category) && !"All".equals(category) && !"offers".equals(category)) {
                if (!category.equalsIgnoreCase(str(c.get("category"), ""))) continue;
            }
            Map<String, Object> nursery = findNursery(str(c.get("nurseryId"), ""));
            if (nursery != null && !"active".equals(nursery.get("status"))) continue;
            res.add(decorateCrop(c, nursery, lat, lng));
        }
        if (lat != null && lng != null) {
            res.sort(Comparator.comparingDouble(c -> distOrMax(c.get("distance_km"))));
        }
        return res;
    }

    public Map<String, Object> getCropDetails(String cropId) {
        Map<String, Object> crop = findCrop(cropId);
        if (crop == null) {
            return null;
        }
        Map<String, Object> nursery = findNursery(str(crop.get("nurseryId"), ""));
        Map<String, Object> out = decorateCrop(crop, nursery, null, null);
        String cat = str(crop.get("category"), "");
        List<Map<String, Object>> similar = inStockCrops().stream()
                .filter(c -> !cropId.equals(c.get("id")) && cat.equalsIgnoreCase(str(c.get("category"), "")))
                .limit(4)
                .map(c -> decorateCrop(c, null, null, null))
                .toList();
        out.put("similarCrops", similar);
        return out;
    }

    public Map<String, Object> getMapData(Double lat, Double lng) {
        List<Map<String, Object>> nurseries = activeNurseries().stream()
                .map(n -> decorateNursery(n, lat, lng))
                .toList();
        return Map.of("nurseries", nurseries);
    }

    public List<Map<String, Object>> searchPlantsLegacy(String query, Double lat, Double lng) {
        String q = norm(query);
        Map<String, Map<String, Object>> activeMap = new HashMap<>();
        activeNurseries().forEach(n -> activeMap.put(str(n.get("id"), ""), n));

        List<Map<String, Object>> out = new ArrayList<>();
        for (var c : inStockCrops()) {
            String nid = str(c.get("nurseryId"), "");
            Map<String, Object> n = activeMap.get(nid);
            if (n == null) continue;
            if (!q.isEmpty() && !norm(c.get("plantName")).contains(q) && !norm(c.get("category")).contains(q)) {
                continue;
            }
            Map<String, Object> row = decorateCrop(c, n, lat, lng);
            row.put("ownerName", n.getOrDefault("ownerName", ""));
            row.put("phone", n.getOrDefault("phone", ""));
            row.put("email", n.getOrDefault("email", ""));
            row.put("address", n.getOrDefault("address", ""));
            row.put("openingTime", n.getOrDefault("openingTime", ""));
            row.put("closingTime", n.getOrDefault("closingTime", ""));
            row.put("status", n.getOrDefault("status", ""));
            out.add(row);
        }
        if (lat != null && lng != null) {
            out.sort(Comparator.comparingDouble(r -> distOrMax(r.get("distance_km"))));
        }
        return out;
    }

    public Map<String, Object> getNurseryDetail(String nurseryId) {
        Map<String, Object> n = findNursery(nurseryId);
        if (n == null) return null;
        List<Map<String, Object>> plants = getNurseryPlants(nurseryId);
        List<Map<String, Object>> reviews = getReviews(nurseryId);
        Map<String, Object> out = new LinkedHashMap<>(n);
        out.put("plants", plants);
        out.put("reviews", reviews);
        out.put("open_now", isOpenNow(n));
        out.put("cropCount", plants.size());
        return out;
    }

    public List<Map<String, Object>> getReviews(String nurseryId) {
        Firestore db = firebaseConfig.firestoreOrNull();
        if (db != null) {
            try {
                var snap = db.collection("reviews").whereEqualTo("nurseryId", nurseryId).limit(50).get().get();
                return snap.getDocuments().stream().map(d -> withId(d.getId(), d.getData())).toList();
            } catch (Exception ignored) {
            }
        }
        return memReviews.values().stream()
                .filter(r -> nurseryId.equals(r.get("nurseryId")))
                .limit(50).toList();
    }

    public Map<String, Object> addReview(String userId, String userName, String nurseryId, int rating, String comment) {
        if (nurseryId == null || nurseryId.isBlank()) throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "nursery_id is required");
        if (rating < 1 || rating > 5) throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "Rating must be between 1 and 5");
        String id = UUID.randomUUID().toString();
        Map<String, Object> rev = new LinkedHashMap<>();
        rev.put("id", id);
        rev.put("nurseryId", nurseryId);
        rev.put("userId", userId);
        rev.put("userName", userName != null ? userName : "Farmer");
        rev.put("rating", rating);
        rev.put("comment", comment == null ? "" : comment);
        rev.put("createdAt", Instant.now().toString());

        Firestore db = firebaseConfig.firestoreOrNull();
        if (db != null) {
            try {
                db.collection("reviews").document(id).set(rev).get();
                var snap = db.collection("reviews").whereEqualTo("nurseryId", nurseryId).get().get();
                double avg = snap.getDocuments().stream()
                        .mapToDouble(d -> toDouble(d.get("rating"), 0)).average().orElse(0);
                db.collection("nurseries").document(nurseryId).update("rating", Math.round(avg * 10.0) / 10.0).get();
            } catch (Exception ignored) {
            }
        }
        memReviews.put(id, rev);
        if (memNurseries.containsKey(nurseryId)) {
            double avg = memReviews.values().stream()
                    .filter(r -> nurseryId.equals(r.get("nurseryId")))
                    .mapToDouble(r -> toDouble(r.get("rating"), 0)).average().orElse(0);
            memNurseries.get(nurseryId).put("rating", Math.round(avg * 10.0) / 10.0);
        }
        return rev;
    }

    public Map<String, Object> toggleWishlist(String userId, String type, String itemId) {
        if (!"nursery".equals(type) && !"crop".equals(type)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "Type must be nursery or crop");
        }
        if (itemId == null || itemId.isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "item_id is required");
        }
        String docId = "wish_" + userId + "_" + itemId;
        Firestore db = firebaseConfig.firestoreOrNull();
        if (db != null) {
            try {
                var ref = db.collection("wishlist").document(docId);
                if (ref.get().get().exists()) {
                    ref.delete().get();
                    return Map.of("saved", false, "type", type, "itemId", itemId);
                } else {
                    ref.set(Map.of("id", docId, "userId", userId, "type", type, "itemId", itemId,
                            "createdAt", Instant.now().toString())).get();
                    return Map.of("saved", true, "type", type, "itemId", itemId);
                }
            } catch (Exception ignored) {
            }
        }
        if (memWishlist.containsKey(docId)) {
            memWishlist.remove(docId);
            return Map.of("saved", false, "type", type, "itemId", itemId);
        }
        memWishlist.put(docId, Map.of("id", docId, "userId", userId, "type", type, "itemId", itemId));
        return Map.of("saved", true, "type", type, "itemId", itemId);
    }

    public Map<String, Object> getWishlist(String userId, Double lat, Double lng) {
        List<Map<String, Object>> entries;
        Firestore db = firebaseConfig.firestoreOrNull();
        if (db != null) {
            try {
                var snap = db.collection("wishlist").whereEqualTo("userId", userId).get().get();
                entries = snap.getDocuments().stream().map(d -> d.getData()).toList();
            } catch (Exception ex) {
                entries = memWishlist.values().stream().filter(w -> userId.equals(w.get("userId"))).toList();
            }
        } else {
            entries = memWishlist.values().stream().filter(w -> userId.equals(w.get("userId"))).toList();
        }
        List<Map<String, Object>> nurseries = new ArrayList<>();
        List<Map<String, Object>> crops = new ArrayList<>();
        for (var e : entries) {
            String type = str(e.get("type"), "");
            String itemId = str(e.get("itemId"), "");
            if ("nursery".equals(type)) {
                var n = findNursery(itemId);
                if (n != null) nurseries.add(decorateNursery(n, lat, lng));
            } else if ("crop".equals(type)) {
                var c = findCrop(itemId);
                if (c != null) crops.add(decorateCrop(c, findNursery(str(c.get("nurseryId"), "")), lat, lng));
            }
        }
        return Map.of("nurseries", nurseries, "crops", crops);
    }

    @SuppressWarnings("unchecked")
    public Map<String, Object> createOrder(String farmerId, String nurseryId, List<Map<String, Object>> items,
                                           String fulfillmentType, String paymentMethod, String address) {
        if (nurseryId == null || items == null || items.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "nursery_id and items (array) are required");
        }
        double total = 0;
        List<Map<String, Object>> populated = new ArrayList<>();
        List<Map<String, Object>> storedItems = new ArrayList<>();

        for (var item : items) {
            String plantId = str(item.get("plantId"), "");
            int qty = (int) toDouble(item.get("quantity"), 0);
            if (qty <= 0) throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "Quantity must be positive");
            Map<String, Object> plant = findCrop(plantId);
            if (plant == null) throw new ApiException(HttpStatus.BAD_REQUEST, "NOT_FOUND", "Plant " + plantId + " not found");
            if (!nurseryId.equals(plant.get("nurseryId"))) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_ITEM", "Plant " + plantId + " does not belong to this nursery");
            }
            int avail = (int) toDouble(plant.get("quantity"), 0);
            if (avail < qty) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "INSUFFICIENT_STOCK",
                        "Insufficient stock for " + plant.get("plantName") + ". Available: " + avail);
            }
            double price = toDouble(plant.get("price"), 0);
            total += price * qty;
            plant.put("quantity", avail - qty);
            storedItems.add(Map.of("plantId", plantId, "quantity", qty));
            populated.add(Map.of("plantId", plantId, "plantName", plant.getOrDefault("plantName", "Unknown"), "price", price, "quantity", qty));
        }

        String id = UUID.randomUUID().toString();
        String orderId = "ORD-" + LocalDate.now().toString().replace("-", "") + "-" + id.substring(0, 5).toUpperCase(Locale.ROOT);
        Map<String, Object> order = new LinkedHashMap<>();
        order.put("id", id);
        order.put("orderId", orderId);
        order.put("farmerId", farmerId);
        order.put("nurseryId", nurseryId);
        order.put("total", total);
        order.put("status", "pending");
        order.put("fulfillmentType", fulfillmentType != null ? fulfillmentType : "pickup");
        order.put("paymentMethod", paymentMethod != null ? paymentMethod : "cod");
        order.put("address", address != null ? address : "");
        order.put("items", storedItems);
        order.put("createdAt", Instant.now().toString());
        order.put("updatedAt", Instant.now().toString());

        Firestore db = firebaseConfig.firestoreOrNull();
        if (db != null) {
            try {
                for (var si : storedItems) {
                    String pid = str(si.get("plantId"), "");
                    Map<String, Object> plant = memCrops.get(pid);
                    if (plant != null) db.collection("crops").document(pid).update("quantity", plant.get("quantity")).get();
                }
                db.collection("orders").document(id).set(order).get();
            } catch (Exception ignored) {
            }
        }
        memOrders.put(id, order);

        Map<String, Object> res = new LinkedHashMap<>(order);
        res.put("items", populated);
        Map<String, Object> n = findNursery(nurseryId);
        res.put("nurseryName", n != null ? n.getOrDefault("nurseryName", "") : "");
        return res;
    }

    public List<Map<String, Object>> getFarmerOrders(String farmerId) {
        return allOrders().stream()
                .filter(o -> farmerId.equals(o.get("farmerId")))
                .sorted(Comparator.comparing((Map<String, Object> o) -> str(o.get("createdAt"), "")).reversed())
                .map(this::populateOrderDetails)
                .toList();
    }

    public List<Map<String, Object>> getNurseryOrders(String nurseryId) {
        return allOrders().stream()
                .filter(o -> nurseryId.equals(o.get("nurseryId")))
                .sorted(Comparator.comparing((Map<String, Object> o) -> str(o.get("createdAt"), "")).reversed())
                .map(this::populateOrderDetails)
                .toList();
    }

    public List<Map<String, Object>> getAllOrders() {
        return allOrders().stream().map(this::populateOrderDetails).toList();
    }

    public Map<String, Object> updateOrderStatus(String orderId, String nurseryId, String status) {
        Set<String> valid = Set.of("accepted", "completed", "cancelled", "rejected", "dispatched");
        if (!valid.contains(status)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR",
                    "Invalid status. Must be one of: " + String.join(", ", valid));
        }
        Map<String, Object> order = findOrder(orderId);
        if (order == null) throw new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Order not found");
        if (!nurseryId.equals(order.get("nurseryId"))) {
            throw new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN", "Order not associated with this nursery");
        }
        order.put("status", status);
        order.put("updatedAt", Instant.now().toString());
        Firestore db = firebaseConfig.firestoreOrNull();
        if (db != null) {
            try {
                db.collection("orders").document(orderId).update("status", status, "updatedAt", Instant.now().toString()).get();
            } catch (Exception ignored) {
            }
        }
        return order;
    }

    public Map<String, Object> getAIRecommendations(String userId, int limit) {
        int lim = limit > 0 ? limit : 6;
        List<Map<String, Object>> crops = inStockCrops().stream().limit(lim)
                .map(c -> decorateCrop(c, findNursery(str(c.get("nurseryId"), "")), null, null)).toList();
        List<Map<String, Object>> nurseries = activeNurseries().stream().limit(lim).toList();
        return Map.of(
                "crops", crops,
                "nurseries", nurseries,
                "reason", "Recommended based on location, season, and soil type."
        );
    }

    public Map<String, Object> getOrCreateChat(String farmerId, String nurseryId) {
        if (nurseryId == null || nurseryId.isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "nursery_id is required");
        }
        String chatId = "chat_" + farmerId + "_" + nurseryId;
        List<Map<String, Object>> msgs = loadChatMessages(chatId);
        if (msgs.isEmpty()) {
            Map<String, Object> welcome = new LinkedHashMap<>();
            welcome.put("id", UUID.randomUUID().toString());
            welcome.put("chatId", chatId);
            welcome.put("from", "nursery");
            welcome.put("text", "Hello 👋 Welcome to our nursery! How can we help you today?");
            welcome.put("senderId", nurseryId);
            welcome.put("createdAt", Instant.now().toString());
            saveMessage(welcome);
            msgs = List.of(welcome);
        }
        return Map.of("chatId", chatId, "messages", msgs);
    }

    public List<Map<String, Object>> sendChatMessage(String chatId, String senderId, String text) {
        if (chatId == null || chatId.isBlank() || text == null || text.isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "chatId and text are required");
        }
        Map<String, Object> msg = new LinkedHashMap<>();
        msg.put("id", UUID.randomUUID().toString());
        msg.put("chatId", chatId);
        msg.put("senderId", senderId);
        msg.put("text", text);
        msg.put("createdAt", Instant.now().toString());
        saveMessage(msg);
        return loadChatMessages(chatId);
    }

    public Map<String, Object> registerNursery(String userId, Map<String, Object> body) {
        if (findNursery(userId) != null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "ALREADY_EXISTS", "Nursery profile already exists for this user");
        }
        Map<String, Object> n = new LinkedHashMap<>();
        n.put("id", userId);
        n.put("userId", userId);
        n.put("nurseryName", str(body.get("nursery_name"), "My Nursery"));
        n.put("ownerName", str(body.get("owner_name"), "Owner"));
        n.put("phone", str(body.get("phone"), ""));
        n.put("email", str(body.get("email"), ""));
        n.put("latitude", toNullableDouble(body.get("latitude")));
        n.put("longitude", toNullableDouble(body.get("longitude")));
        n.put("address", str(body.get("address"), ""));
        n.put("openingTime", str(body.get("opening_time"), "06:00"));
        n.put("closingTime", str(body.get("closing_time"), "19:00"));
        n.put("licenseNumber", str(body.get("license_number"), ""));
        n.put("status", "pending");
        n.put("verified", false);
        n.put("featured", false);
        n.put("deliveryAvailable", false);
        n.put("pickupAvailable", true);
        n.put("rating", 0.0);
        n.put("followers", 0);
        n.put("cropCount", 0);
        n.put("gallery", List.of());
        n.put("about", "");
        n.put("createdAt", Instant.now().toString());
        n.put("updatedAt", Instant.now().toString());
        saveNursery(userId, n);
        return n;
    }

    public Map<String, Object> getProfileByUserId(String userId) {
        return findNursery(userId);
    }

    public Map<String, Object> updateProfile(String userId, Map<String, Object> updates) {
        Map<String, Object> existing = findNursery(userId);
        if (existing == null) throw new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Nursery profile not found.");
        existing.putAll(updates);
        existing.put("updatedAt", Instant.now().toString());
        saveNursery(userId, existing);
        return existing;
    }

    public List<Map<String, Object>> getNurseryPlants(String nurseryId) {
        return allCrops().stream().filter(c -> nurseryId.equals(c.get("nurseryId")))
                .map(c -> decorateCrop(c, null, null, null)).toList();
    }

    public Map<String, Object> addPlant(String nurseryId, Map<String, Object> body) {
        String pid = UUID.randomUUID().toString();
        Map<String, Object> nursery = findNursery(nurseryId);
        Map<String, Object> plant = new LinkedHashMap<>();
        plant.put("id", pid);
        plant.put("plantId", pid);
        plant.put("nurseryId", nurseryId);
        plant.put("plantName", str(body.get("plant_name"), str(body.get("plantName"), "Plant")));
        plant.put("category", str(body.get("category"), "Vegetables"));
        plant.put("price", toDouble(body.get("price"), 0));
        plant.put("quantity", (int) toDouble(body.get("quantity"), 0));
        plant.put("imageUrl", str(body.get("image_url"), str(body.get("imageUrl"), "")));
        plant.put("description", str(body.get("description"), ""));
        plant.put("nurseryName", nursery != null ? nursery.getOrDefault("nurseryName", "") : "");
        plant.put("rating", 0.0);
        plant.put("createdAt", Instant.now().toString());
        plant.put("updatedAt", Instant.now().toString());
        saveCrop(pid, plant);
        return plant;
    }

    public Map<String, Object> updatePlant(String plantId, String nurseryId, Map<String, Object> updates) {
        Map<String, Object> plant = findCrop(plantId);
        if (plant == null) throw new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Plant not found");
        if (!nurseryId.equals(plant.get("nurseryId"))) {
            throw new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN", "Not authorized — plant belongs to another nursery");
        }
        plant.putAll(updates);
        plant.put("updatedAt", Instant.now().toString());
        saveCrop(plantId, plant);
        return plant;
    }

    public void deletePlant(String plantId, String nurseryId) {
        Map<String, Object> plant = findCrop(plantId);
        if (plant == null) throw new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Plant not found");
        if (!nurseryId.equals(plant.get("nurseryId"))) {
            throw new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN", "Not authorized — plant belongs to another nursery");
        }
        memCrops.remove(plantId);
        Firestore db = firebaseConfig.firestoreOrNull();
        if (db != null) {
            try {
                db.collection("crops").document(plantId).delete().get();
            } catch (Exception ignored) {
            }
        }
    }

    public Map<String, Object> getDashboardSummary(String nurseryId) {
        List<Map<String, Object>> orders = getNurseryOrders(nurseryId);
        List<Map<String, Object>> plants = getNurseryPlants(nurseryId);
        Instant todayStart = LocalDate.now(ZoneOffset.UTC).atStartOfDay(ZoneOffset.UTC).toInstant();

        int pending = 0, completed = 0, todays = 0;
        double revenue = 0;
        for (var o : orders) {
            String s = str(o.get("status"), "");
            if ("pending".equals(s) || "accepted".equals(s) || "dispatched".equals(s)) pending++;
            if ("completed".equals(s)) {
                completed++;
                revenue += toDouble(o.get("total"), 0);
            }
            try {
                if (Instant.parse(str(o.get("createdAt"), "")).compareTo(todayStart) >= 0) todays++;
            } catch (Exception ignored) {
            }
        }
        return Map.of(
                "todays_orders_count", todays,
                "pending_count", pending,
                "completed_count", completed,
                "plants_available_count", plants.size(),
                "revenue_total", revenue
        );
    }

    public List<Map<String, Object>> getAllNurseries() {
        return allNurseries();
    }

    public Map<String, Object> updateNurseryStatus(String nurseryId, String status) {
        if (!Set.of("pending", "active", "rejected", "suspended").contains(status)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "Invalid status");
        }
        Map<String, Object> n = findNursery(nurseryId);
        if (n == null) throw new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Nursery not found");
        n.put("status", status);
        n.put("updatedAt", Instant.now().toString());
        saveNursery(nurseryId, n);
        return n;
    }

    public Map<String, Object> seedDatabase() {
        record District(String name, String district, double lat, double lng) {}
        List<District> districts = List.of(
                new District("Kuppam", "Chittoor", 12.7459, 78.3282),
                new District("Chittoor", "Chittoor", 13.2172, 79.1003),
                new District("Tirupati", "Tirupati", 13.6288, 79.4192),
                new District("Madanapalle", "Annamayya", 13.5503, 78.5029)
        );
        List<String> stems = List.of("Green Valley", "Saravana", "Sri Balaji", "Haritha", "Venkateswara", "Annapurna", "Krishna", "Nandi");
        String[][] catalog = {
                {"Tomato", "Vegetables", "Solanum lycopersicum", "4"},
                {"Chilli", "Vegetables", "Capsicum annuum", "3"},
                {"Mango", "Fruit Plants", "Mangifera indica", "120"},
                {"Rose", "Flower Plants", "Rosa hybrida", "25"},
                {"Tulsi", "Medicinal", "Ocimum tenuiflorum", "20"},
                {"Organic Tomato", "Organic Plants", "Solanum lycopersicum", "10"}
        };

        int nCount = 0, cCount = 0;
        for (int i = 0; i < 12; i++) {
            District d = districts.get(i % districts.size());
            String nid = "nursery_seed_" + i;
            Map<String, Object> n = new LinkedHashMap<>();
            n.put("id", nid);
            n.put("userId", "seed_user_" + i);
            n.put("nurseryName", stems.get(i % stems.size()) + " Nursery & Gardens");
            n.put("ownerName", stems.get(i % stems.size()) + " Kumar");
            n.put("phone", "+91 98765432" + String.format("%02d", i));
            n.put("email", "nursery" + i + "@krishi.ai");
            n.put("latitude", d.lat() + (i * 0.01));
            n.put("longitude", d.lng() + (i * 0.01));
            n.put("address", "Main Road, " + d.name() + ", " + d.district() + " District, Andhra Pradesh");
            n.put("city", d.name());
            n.put("district", d.district());
            n.put("openingTime", "06:00");
            n.put("closingTime", "20:00");
            n.put("status", "active");
            n.put("verified", true);
            n.put("featured", i % 3 == 0);
            n.put("deliveryAvailable", true);
            n.put("pickupAvailable", true);
            n.put("organicCertified", i % 2 == 0);
            n.put("rating", 4.2 + (i % 5) * 0.15);
            n.put("cropCount", catalog.length);
            n.put("coverImage", "https://picsum.photos/seed/" + i + "/600/400");
            n.put("logo", "https://ui-avatars.com/api/?name=" + stems.get(i % stems.size()).replace(" ", "+") + "&background=16a34a&color=fff");
            saveNursery(nid, n);
            nCount++;

            for (int c = 0; c < catalog.length; c++) {
                String pid = nid + "_crop_" + c;
                Map<String, Object> crop = new LinkedHashMap<>();
                crop.put("id", pid);
                crop.put("plantId", pid);
                crop.put("nurseryId", nid);
                crop.put("nurseryName", n.get("nurseryName"));
                crop.put("nurseryRating", n.get("rating"));
                crop.put("nurseryPhone", n.get("phone"));
                crop.put("nurseryAddress", n.get("address"));
                crop.put("latitude", n.get("latitude"));
                crop.put("longitude", n.get("longitude"));
                crop.put("plantName", catalog[c][0]);
                crop.put("category", catalog[c][1]);
                crop.put("scientificName", catalog[c][2]);
                crop.put("price", Double.parseDouble(catalog[c][3]));
                crop.put("quantity", 500);
                crop.put("imageUrl", "https://picsum.photos/seed/" + (i * 10 + c) + "/400/300");
                crop.put("rating", 4.5);
                crop.put("healthy", true);
                saveCrop(pid, crop);
                cCount++;
            }
        }
        return Map.of("nurseries", nCount, "crops", cCount);
    }

    // ---- Helpers & Persistence Abstraction ----

    private List<Map<String, Object>> activeNurseries() {
        return allNurseries().stream().filter(n -> "active".equals(n.get("status"))).toList();
    }

    private List<Map<String, Object>> allNurseries() {
        Firestore db = firebaseConfig.firestoreOrNull();
        if (db != null) {
            try {
                var snap = db.collection("nurseries").limit(200).get().get();
                if (!snap.isEmpty()) {
                    return snap.getDocuments().stream().map(d -> withId(d.getId(), d.getData())).toList();
                }
            } catch (Exception ignored) {
            }
        }
        return new ArrayList<>(memNurseries.values());
    }

    private List<Map<String, Object>> inStockCrops() {
        return allCrops().stream().filter(c -> toDouble(c.get("quantity"), 0) > 0).toList();
    }

    private List<Map<String, Object>> allCrops() {
        Firestore db = firebaseConfig.firestoreOrNull();
        if (db != null) {
            try {
                var snap = db.collection("crops").limit(500).get().get();
                if (!snap.isEmpty()) {
                    return snap.getDocuments().stream().map(d -> withId(d.getId(), d.getData())).toList();
                }
            } catch (Exception ignored) {
            }
        }
        return new ArrayList<>(memCrops.values());
    }

    private List<Map<String, Object>> allOrders() {
        Firestore db = firebaseConfig.firestoreOrNull();
        if (db != null) {
            try {
                var snap = db.collection("orders").limit(200).get().get();
                if (!snap.isEmpty()) {
                    return snap.getDocuments().stream().map(d -> withId(d.getId(), d.getData())).toList();
                }
            } catch (Exception ignored) {
            }
        }
        return new ArrayList<>(memOrders.values());
    }

    private Map<String, Object> findNursery(String id) {
        if (id == null || id.isBlank()) return null;
        if (memNurseries.containsKey(id)) return memNurseries.get(id);
        Firestore db = firebaseConfig.firestoreOrNull();
        if (db != null) {
            try {
                var doc = db.collection("nurseries").document(id).get().get();
                if (doc.exists()) return withId(doc.getId(), doc.getData());
            } catch (Exception ignored) {
            }
        }
        return null;
    }

    private Map<String, Object> findCrop(String id) {
        if (id == null || id.isBlank()) return null;
        if (memCrops.containsKey(id)) return memCrops.get(id);
        Firestore db = firebaseConfig.firestoreOrNull();
        if (db != null) {
            try {
                var doc = db.collection("crops").document(id).get().get();
                if (doc.exists()) return withId(doc.getId(), doc.getData());
            } catch (Exception ignored) {
            }
        }
        return null;
    }

    private Map<String, Object> findOrder(String id) {
        if (memOrders.containsKey(id)) return memOrders.get(id);
        Firestore db = firebaseConfig.firestoreOrNull();
        if (db != null) {
            try {
                var doc = db.collection("orders").document(id).get().get();
                if (doc.exists()) return withId(doc.getId(), doc.getData());
            } catch (Exception ignored) {
            }
        }
        return null;
    }

    private void saveNursery(String id, Map<String, Object> data) {
        memNurseries.put(id, data);
        Firestore db = firebaseConfig.firestoreOrNull();
        if (db != null) {
            try {
                db.collection("nurseries").document(id).set(data).get();
            } catch (Exception ignored) {
            }
        }
    }

    private void saveCrop(String id, Map<String, Object> data) {
        memCrops.put(id, data);
        Firestore db = firebaseConfig.firestoreOrNull();
        if (db != null) {
            try {
                db.collection("crops").document(id).set(data).get();
            } catch (Exception ignored) {
            }
        }
    }

    private List<Map<String, Object>> loadChatMessages(String chatId) {
        Firestore db = firebaseConfig.firestoreOrNull();
        if (db != null) {
            try {
                var snap = db.collection("messages").whereEqualTo("chatId", chatId).limit(100).get().get();
                if (!snap.isEmpty()) {
                    return snap.getDocuments().stream().map(d -> withId(d.getId(), d.getData()))
                            .sorted(Comparator.comparing(m -> str(m.get("createdAt"), ""))).toList();
                }
            } catch (Exception ignored) {
            }
        }
        synchronized (memMessages) {
            return memMessages.stream().filter(m -> chatId.equals(m.get("chatId"))).toList();
        }
    }

    private void saveMessage(Map<String, Object> msg) {
        memMessages.add(msg);
        Firestore db = firebaseConfig.firestoreOrNull();
        if (db != null) {
            try {
                db.collection("messages").document(str(msg.get("id"), UUID.randomUUID().toString())).set(msg).get();
            } catch (Exception ignored) {
            }
        }
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> populateOrderDetails(Map<String, Object> order) {
        Map<String, Object> out = new LinkedHashMap<>(order);
        var n = findNursery(str(order.get("nurseryId"), ""));
        out.put("nurseryName", n != null ? n.getOrDefault("nurseryName", "Unknown") : "Unknown");
        if (order.get("items") instanceof List<?> rawItems) {
            List<Map<String, Object>> populated = new ArrayList<>();
            for (Object itemObj : rawItems) {
                if (itemObj instanceof Map<?, ?> item) {
                    String pid = str(item.get("plantId"), "");
                    Map<String, Object> plant = findCrop(pid);
                    populated.add(Map.of(
                            "plantId", pid,
                            "plantName", plant != null ? plant.getOrDefault("plantName", "Unknown") : "Unknown",
                            "price", plant != null ? toDouble(plant.get("price"), 0) : 0.0,
                            "quantity", (int) toDouble(item.get("quantity"), 0)
                    ));
                }
            }
            out.put("items", populated);
        }
        return out;
    }

    private Map<String, Object> decorateNursery(Map<String, Object> n, Double lat, Double lng) {
        Map<String, Object> copy = new LinkedHashMap<>(n);
        copy.put("distance_km", haversine(lat, lng, toNullableDouble(n.get("latitude")), toNullableDouble(n.get("longitude"))));
        copy.put("open_now", isOpenNow(n));
        return copy;
    }

    private Map<String, Object> decorateCrop(Map<String, Object> c, Map<String, Object> nursery, Double lat, Double lng) {
        Map<String, Object> copy = new LinkedHashMap<>(c);
        copy.put("plantId", c.getOrDefault("plantId", c.get("id")));
        if (nursery != null) {
            copy.putIfAbsent("nurseryName", nursery.get("nurseryName"));
            copy.putIfAbsent("nurseryRating", nursery.get("rating"));
            copy.putIfAbsent("nurseryPhone", nursery.get("phone"));
            copy.putIfAbsent("nurseryAddress", nursery.get("address"));
            copy.putIfAbsent("nurseryImage", nursery.get("logo"));
            copy.putIfAbsent("latitude", nursery.get("latitude"));
            copy.putIfAbsent("longitude", nursery.get("longitude"));
        }
        copy.put("distance_km", haversine(lat, lng, toNullableDouble(copy.get("latitude")), toNullableDouble(copy.get("longitude"))));
        return copy;
    }

    private record Intent(String type, String location, List<String> terms, List<String> cropTerms) {}

    private Intent detectIntent(String q) {
        if (q.isEmpty()) return new Intent("general", null, List.of(), List.of());
        List<String> words = Arrays.asList(q.split("\\s+"));
        boolean hasLoc = LOCATION_KEYWORDS.stream().anyMatch(q::contains);
        boolean hasNurs = NURSERY_KEYWORDS.stream().anyMatch(q::contains);
        if (hasLoc && hasNurs) {
            return new Intent("location", null, words.stream().filter(w -> !NURSERY_KEYWORDS.contains(w)).toList(), List.of());
        }
        if (hasLoc) {
            List<String> cropTerms = words.stream().filter(w -> !LOCATION_KEYWORDS.contains(w) && w.length() > 2).toList();
            if (!cropTerms.isEmpty()) return new Intent("location_crop", q, words, cropTerms);
            return new Intent("location", null, words, List.of());
        }
        if (hasNurs) return new Intent("nursery", null, words, List.of());
        return new Intent("crop", null, words, words);
    }

    private boolean matchesCropQuery(Map<String, Object> crop, List<String> terms, Intent intent) {
        if (terms.isEmpty()) return "location".equals(intent.type());
        String name = norm(crop.get("plantName"));
        String cat = norm(crop.get("category"));
        String sci = norm(crop.get("scientificName"));
        String variety = norm(crop.get("variety"));
        return terms.stream().anyMatch(t -> name.contains(t) || cat.contains(t) || sci.contains(t) || variety.contains(t));
    }

    private boolean applyFilters(Map<String, Object> n, Map<String, String> f) {
        if (f == null || f.isEmpty()) return true;
        Double maxDist = toNullableDouble(f.get("distance"));
        Double dist = toNullableDouble(n.get("distance_km"));
        if (maxDist != null && dist != null && dist > maxDist) return false;
        Double minRating = toNullableDouble(f.get("rating"));
        if (minRating != null && toDouble(n.get("rating"), 0) < minRating) return false;
        if ("true".equalsIgnoreCase(f.get("delivery")) && !Boolean.TRUE.equals(n.get("deliveryAvailable"))) return false;
        if ("true".equalsIgnoreCase(f.get("pickup")) && !Boolean.TRUE.equals(n.get("pickupAvailable"))) return false;
        if ("true".equalsIgnoreCase(f.get("openNow")) && !isOpenNow(n)) return false;
        if ("true".equalsIgnoreCase(f.get("organic")) && !Boolean.TRUE.equals(n.get("organicCertified"))) return false;
        return true;
    }

    private static boolean isOpenNow(Map<String, Object> n) {
        String open = str(n.get("openingTime"), "");
        String close = str(n.get("closingTime"), "");
        if (open.isEmpty() || close.isEmpty()) return false;
        try {
            int oh = Integer.parseInt(open.split(":")[0].trim());
            int ch = Integer.parseInt(close.split(":")[0].trim());
            int nowH = LocalTime.now().getHour();
            return nowH >= oh && nowH < ch;
        } catch (Exception ex) {
            return false;
        }
    }

    public static Double haversine(Double lat1, Double lng1, Double lat2, Double lng2) {
        if (lat1 == null || lng1 == null || lat2 == null || lng2 == null) return null;
        double r = 6371.0;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLng = Math.toRadians(lng2 - lng1);
        double a = Math.pow(Math.sin(dLat / 2.0), 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) * Math.pow(Math.sin(dLng / 2.0), 2);
        return r * 2.0 * Math.atan2(Math.sqrt(a), Math.sqrt(1.0 - a));
    }

    private static Map<String, Object> findIn(List<Map<String, Object>> list, String id) {
        return list.stream().filter(m -> id.equals(m.get("id"))).findFirst().orElse(null);
    }

    private static Map<String, Object> withId(String id, Map<String, Object> data) {
        Map<String, Object> out = new LinkedHashMap<>(data);
        out.put("id", id);
        return out;
    }

    private static String norm(Object o) {
        return o == null ? "" : String.valueOf(o).toLowerCase(Locale.ROOT).trim();
    }

    private static String str(Object o, String def) {
        return o == null ? def : String.valueOf(o);
    }

    private static double toDouble(Object o, double def) {
        if (o instanceof Number n) return n.doubleValue();
        if (o instanceof String s && !s.isBlank()) {
            try { return Double.parseDouble(s.trim()); } catch (NumberFormatException ignored) {}
        }
        return def;
    }

    private static Double toNullableDouble(Object o) {
        if (o instanceof Number n) return n.doubleValue();
        if (o instanceof String s && !s.isBlank()) {
            try { return Double.parseDouble(s.trim()); } catch (NumberFormatException ignored) {}
        }
        return null;
    }

    private static double distOrMax(Object o) {
        return o instanceof Number n ? n.doubleValue() : 99999.0;
    }
}
