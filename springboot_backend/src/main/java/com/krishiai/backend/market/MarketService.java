package com.krishiai.backend.market;

import com.google.cloud.firestore.Firestore;
import com.google.cloud.firestore.QueryDocumentSnapshot;
import com.krishiai.backend.common.error.ApiException;
import com.krishiai.backend.config.FirebaseConfig;
import com.krishiai.backend.security.JwtService;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
public class MarketService {

    private static final String USERS_COL = "market_users";
    private static final String AGENT_PROFILES_COL = "market_agent_profiles";
    private static final String FARMER_PROFILES_COL = "market_farmer_profiles";
    private static final String LIVE_PRICES_COL = "market_live_prices";
    private static final String PRICE_HISTORY_COL = "market_price_history";
    private static final String CONTRACTS_COL = "market_contracts";

    private final FirebaseConfig firebaseConfig;
    private final JwtService jwtService;

    // Thread-safe fallback stores when Firestore is not configured locally
    private final Map<String, Map<String, Object>> memUsers = new ConcurrentHashMap<>();
    private final Map<String, Map<String, Object>> memAgentProfiles = new ConcurrentHashMap<>();
    private final Map<String, Map<String, Object>> memFarmerProfiles = new ConcurrentHashMap<>();
    private final Map<String, Map<String, Object>> memLivePrices = new ConcurrentHashMap<>();
    private final List<Map<String, Object>> memPriceHistory = java.util.Collections.synchronizedList(new ArrayList<>());
    private final Map<String, Map<String, Object>> memContracts = new ConcurrentHashMap<>();

    public MarketService(FirebaseConfig firebaseConfig, JwtService jwtService) {
        this.firebaseConfig = firebaseConfig;
        this.jwtService = jwtService;
    }

    public Map<String, Object> quickAuth(String roleRaw, String name, String phone) {
        String role = (roleRaw == null || roleRaw.isBlank()) ? "farmer" : roleRaw.trim();
        String targetPhone = (phone != null && !phone.isBlank()) ? phone.trim()
                : ("agent".equals(role) ? "9876543210" : "admin".equals(role) ? "9999999999" : "9123456789");
        String targetName = (name != null && !name.isBlank()) ? name.trim()
                : ("agent".equals(role) ? "Kuppam Mandi Traders" : "admin".equals(role) ? "Head of Krishi-AI" : "Anand Shinde");

        Firestore db = firebaseConfig.firestoreOrNull();
        if (db != null) {
            try {
                var snap = db.collection(USERS_COL).whereEqualTo("phone", targetPhone).limit(1).get().get();
                String userId;
                Map<String, Object> userData;
                if (snap.isEmpty()) {
                    var ref = db.collection(USERS_COL).document();
                    userId = ref.getId();
                    userData = new LinkedHashMap<>();
                    userData.put("id", userId);
                    userData.put("name", targetName);
                    userData.put("phone", targetPhone);
                    userData.put("email", role + "@krishiai.com");
                    userData.put("role", role);
                    userData.put("verificationStatus", "approved");
                    userData.put("ratingAvg", "agent".equals(role) ? 4.8 : 5.0);
                    userData.put("createdAt", Instant.now().toString());
                    ref.set(userData).get();
                    if ("agent".equals(role)) {
                        Map<String, Object> profile = defaultAgentProfile(userId);
                        db.collection(AGENT_PROFILES_COL).document(userId).set(profile).get();
                    }
                } else {
                    var doc = snap.getDocuments().get(0);
                    userId = doc.getId();
                    userData = new LinkedHashMap<>(doc.getData());
                    userData.put("id", userId);
                }
                String token = jwtService.generateAccessToken(userId, role, String.valueOf(userData.get("name")), String.valueOf(userData.get("email")));
                return Map.of("token", token, "user", userData);
            } catch (Exception ignored) {
            }
        }

        // In-memory fallback
        Map<String, Object> existing = memUsers.values().stream()
                .filter(u -> targetPhone.equals(u.get("phone")))
                .findFirst().orElse(null);
        if (existing == null) {
            String userId = UUID.randomUUID().toString();
            existing = new LinkedHashMap<>();
            existing.put("id", userId);
            existing.put("name", targetName);
            existing.put("phone", targetPhone);
            existing.put("email", role + "@krishiai.com");
            existing.put("role", role);
            existing.put("verificationStatus", "approved");
            existing.put("ratingAvg", "agent".equals(role) ? 4.8 : 5.0);
            existing.put("createdAt", Instant.now().toString());
            memUsers.put(userId, existing);
            if ("agent".equals(role)) {
                memAgentProfiles.put(userId, defaultAgentProfile(userId));
            }
        }
        String token = jwtService.generateAccessToken(String.valueOf(existing.get("id")), role, targetName, String.valueOf(existing.get("email")));
        return Map.of("token", token, "user", existing);
    }

    public Map<String, Object> loginAgent(String emailOrPhone) {
        if (emailOrPhone == null || emailOrPhone.isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "Email or Phone is required");
        }
        Firestore db = firebaseConfig.firestoreOrNull();
        if (db != null) {
            try {
                var snap = db.collection(USERS_COL).whereEqualTo("phone", emailOrPhone).whereEqualTo("role", "agent").limit(1).get().get();
                if (snap.isEmpty()) {
                    snap = db.collection(USERS_COL).whereEqualTo("email", emailOrPhone).whereEqualTo("role", "agent").limit(1).get().get();
                }
                if (snap.isEmpty()) {
                    return quickAuth("agent", "Kuppam Mandi Traders", emailOrPhone);
                }
                var doc = snap.getDocuments().get(0);
                Map<String, Object> user = new LinkedHashMap<>(doc.getData());
                user.put("id", doc.getId());
                var profSnap = db.collection(AGENT_PROFILES_COL).document(doc.getId()).get().get();
                Map<String, Object> profile = profSnap.exists() ? profSnap.getData() : defaultAgentProfile(doc.getId());
                String token = jwtService.generateAccessToken(doc.getId(), "agent", String.valueOf(user.get("name")), String.valueOf(user.get("email")));
                return Map.of("token", token, "user", user, "profile", profile);
            } catch (Exception ignored) {
            }
        }
        return quickAuth("agent", "Kuppam Mandi Traders", emailOrPhone);
    }

    public Map<String, Object> registerAgent(Map<String, Object> body) {
        String name = str(body.get("name"), "Mandi Agent");
        String phone = str(body.get("phone"), "");
        String email = str(body.get("email"), phone + "@mandi.krishiai.com");
        String shopName = str(body.get("shopName"), name + " Mandi Shop");
        String mandiName = str(body.get("mandiName"), "Kuppam Market");
        String licenseNo = str(body.get("licenseNo"), "PENDING-LICENSE");
        String proofDoc = str(body.get("proofDoc"), "APMC Mandi Registration Document submitted");
        String storageCapacity = str(body.get("storageCapacity"), "50 Tons Storage");
        String operatingHours = str(body.get("operatingHours"), "06:00 AM - 07:00 PM");
        Object cropsDealt = body.get("cropsDealt") != null ? body.get("cropsDealt") : List.of("Tomato", "Onion", "Wheat", "Green Chilli");

        String userId = UUID.randomUUID().toString();
        Map<String, Object> newUser = new LinkedHashMap<>();
        newUser.put("id", userId);
        newUser.put("name", name);
        newUser.put("phone", phone);
        newUser.put("email", email);
        newUser.put("role", "agent");
        newUser.put("verificationStatus", "pending");
        newUser.put("ratingAvg", 4.5);
        newUser.put("createdAt", Instant.now().toString());

        Map<String, Object> profile = new LinkedHashMap<>();
        profile.put("userId", userId);
        profile.put("shopName", shopName);
        profile.put("mandiName", mandiName);
        profile.put("licenseNo", licenseNo);
        profile.put("shopId", licenseNo);
        profile.put("proofDoc", proofDoc);
        profile.put("verificationStatus", "pending");
        profile.put("storageCapacity", storageCapacity);
        profile.put("operatingHours", operatingHours);
        profile.put("cropsDealt", cropsDealt);
        profile.put("registeredAt", Instant.now().toString());

        Firestore db = firebaseConfig.firestoreOrNull();
        if (db != null) {
            try {
                var existing = db.collection(USERS_COL).whereEqualTo("phone", phone).limit(1).get().get();
                if (!existing.isEmpty()) {
                    throw new ApiException(HttpStatus.BAD_REQUEST, "DUPLICATE_PHONE",
                            "An account with this phone number already exists.");
                }
                db.collection(USERS_COL).document(userId).set(newUser).get();
                db.collection(AGENT_PROFILES_COL).document(userId).set(profile).get();
            } catch (ApiException ex) {
                throw ex;
            } catch (Exception ignored) {
            }
        }
        memUsers.put(userId, newUser);
        memAgentProfiles.put(userId, profile);
        String token = jwtService.generateAccessToken(userId, "agent", name, email);
        return Map.of(
                "token", token,
                "user", newUser,
                "profile", profile,
                "message", "Registration submitted successfully! Pending Head of Krishi-AI Admin verification."
        );
    }

    public List<Map<String, Object>> getPendingAgents() {
        Firestore db = firebaseConfig.firestoreOrNull();
        if (db != null) {
            try {
                var snap = db.collection(AGENT_PROFILES_COL).whereEqualTo("verificationStatus", "pending").get().get();
                List<Map<String, Object>> list = new ArrayList<>();
                for (QueryDocumentSnapshot doc : snap.getDocuments()) {
                    Map<String, Object> row = new LinkedHashMap<>(doc.getData());
                    String uid = str(row.get("userId"), "");
                    var userDoc = db.collection(USERS_COL).document(uid).get().get();
                    if (userDoc.exists()) {
                        row.put("agentName", userDoc.getString("name"));
                        row.put("phone", userDoc.getString("phone"));
                        row.put("email", userDoc.getString("email"));
                    }
                    list.add(row);
                }
                return list;
            } catch (Exception ignored) {
            }
        }
        return memAgentProfiles.values().stream()
                .filter(p -> "pending".equals(p.get("verificationStatus")))
                .map(p -> {
                    Map<String, Object> row = new LinkedHashMap<>(p);
                    var u = memUsers.getOrDefault(str(p.get("userId"), ""), Map.of());
                    row.put("agentName", u.get("name"));
                    row.put("phone", u.get("phone"));
                    row.put("email", u.get("email"));
                    return row;
                }).toList();
    }

    public Map<String, Object> verifyAgent(String agentId, String actionRaw) {
        String action = (actionRaw == null || actionRaw.isBlank()) ? "approved" : actionRaw.trim();
        Firestore db = firebaseConfig.firestoreOrNull();
        if (db != null) {
            try {
                db.collection(USERS_COL).document(agentId).update("verificationStatus", action).get();
                db.collection(AGENT_PROFILES_COL).document(agentId).update("verificationStatus", action).get();
            } catch (Exception ignored) {
            }
        }
        if (memUsers.containsKey(agentId)) memUsers.get(agentId).put("verificationStatus", action);
        if (memAgentProfiles.containsKey(agentId)) memAgentProfiles.get(agentId).put("verificationStatus", action);
        return Map.of(
                "agentId", agentId,
                "verificationStatus", action,
                "message", "approved".equals(action)
                        ? "Agent approved and pushed to live Mandi Shops!"
                        : "Agent registration rejected."
        );
    }

    public List<Map<String, Object>> getAgentsList(String mandiName) {
        Firestore db = firebaseConfig.firestoreOrNull();
        if (db != null) {
            try {
                var query = (mandiName != null && !mandiName.isBlank())
                        ? db.collection(AGENT_PROFILES_COL).whereEqualTo("mandiName", mandiName)
                        : db.collection(AGENT_PROFILES_COL);
                var snap = query.get().get();
                List<Map<String, Object>> list = new ArrayList<>();
                for (var doc : snap.getDocuments()) {
                    Map<String, Object> row = new LinkedHashMap<>(doc.getData());
                    String uid = str(row.get("userId"), doc.getId());
                    row.put("id", uid);
                    var userDoc = db.collection(USERS_COL).document(uid).get().get();
                    if (userDoc.exists()) {
                        row.put("agentName", userDoc.getString("name"));
                        row.put("phone", userDoc.getString("phone"));
                        row.put("email", userDoc.getString("email"));
                        row.put("ratingAvg", userDoc.get("ratingAvg") != null ? userDoc.get("ratingAvg") : 4.8);
                    }
                    list.add(row);
                }
                return list;
            } catch (Exception ignored) {
            }
        }
        return memAgentProfiles.values().stream()
                .filter(p -> mandiName == null || mandiName.isBlank() || mandiName.equals(p.get("mandiName")))
                .map(p -> {
                    Map<String, Object> row = new LinkedHashMap<>(p);
                    String uid = str(p.get("userId"), "");
                    row.put("id", uid);
                    var u = memUsers.getOrDefault(uid, Map.of());
                    row.put("agentName", u.get("name"));
                    row.put("phone", u.get("phone"));
                    row.put("email", u.get("email"));
                    row.put("ratingAvg", u.getOrDefault("ratingAvg", 4.8));
                    return row;
                }).toList();
    }

    public List<Map<String, Object>> getLivePrices(String cropName, String agentId, String mandiName) {
        Firestore db = firebaseConfig.firestoreOrNull();
        if (db != null) {
            try {
                com.google.cloud.firestore.Query q = db.collection(LIVE_PRICES_COL);
                if (mandiName != null && !mandiName.isBlank()) q = q.whereEqualTo("mandiName", mandiName);
                if (cropName != null && !cropName.isBlank()) q = q.whereEqualTo("cropName", cropName);
                if (agentId != null && !agentId.isBlank()) q = q.whereEqualTo("agentId", agentId);
                var snap = q.get().get();
                List<Map<String, Object>> list = new ArrayList<>();
                for (var doc : snap.getDocuments()) {
                    Map<String, Object> row = new LinkedHashMap<>(doc.getData());
                    row.put("id", doc.getId());
                    list.add(row);
                }
                list.sort(Comparator.comparing((Map<String, Object> m) -> str(m.get("lastUpdatedAt"), "")).reversed());
                return list;
            } catch (Exception ignored) {
            }
        }
        return memLivePrices.values().stream()
                .filter(p -> mandiName == null || mandiName.isBlank() || mandiName.equals(p.get("mandiName")))
                .filter(p -> cropName == null || cropName.isBlank() || cropName.equals(p.get("cropName")))
                .filter(p -> agentId == null || agentId.isBlank() || agentId.equals(p.get("agentId")))
                .sorted(Comparator.comparing((Map<String, Object> m) -> str(m.get("lastUpdatedAt"), "")).reversed())
                .toList();
    }

    public Map<String, Object> updateLivePrice(String agentId, String cropName, double currentPrice,
                                              double availableQtyKg, String category, String trend, String mandiName) {
        String nowStr = Instant.now().toString();
        String agentName = "Mandi Agent";
        String shopName = "Mandi Procurement Center";
        String licenseNo = "APMC-VERIFIED";
        String targetMandi = (mandiName != null && !mandiName.isBlank()) ? mandiName : "Kuppam Market";
        String targetCat = (category != null && !category.isBlank()) ? category : "Vegetables";

        Firestore db = firebaseConfig.firestoreOrNull();
        if (db != null) {
            try {
                var userDoc = db.collection(USERS_COL).document(agentId).get().get();
                if (userDoc.exists()) agentName = str(userDoc.getString("name"), agentName);
                var profDoc = db.collection(AGENT_PROFILES_COL).document(agentId).get().get();
                if (profDoc.exists()) {
                    shopName = str(profDoc.getString("shopName"), shopName);
                    licenseNo = str(profDoc.getString("licenseNo"), licenseNo);
                    if (mandiName == null || mandiName.isBlank()) {
                        targetMandi = str(profDoc.getString("mandiName"), targetMandi);
                    }
                }
                var existing = db.collection(LIVE_PRICES_COL)
                        .whereEqualTo("agentId", agentId)
                        .whereEqualTo("cropName", cropName)
                        .limit(1).get().get();
                Map<String, Object> priceData = new LinkedHashMap<>();
                String priceId;
                String computedTrend = trend != null ? trend : "stable";
                if (existing.isEmpty()) {
                    var ref = db.collection(LIVE_PRICES_COL).document();
                    priceId = ref.getId();
                } else {
                    var doc = existing.getDocuments().get(0);
                    priceId = doc.getId();
                    Double oldPrice = doc.getDouble("currentPrice");
                    if (oldPrice != null) {
                        computedTrend = currentPrice > oldPrice ? "up" : currentPrice < oldPrice ? "down" : computedTrend;
                    }
                }
                priceData.put("id", priceId);
                priceData.put("agentId", agentId);
                priceData.put("agentName", agentName);
                priceData.put("shopName", shopName);
                priceData.put("licenseNo", licenseNo);
                priceData.put("cropName", cropName);
                priceData.put("category", targetCat);
                priceData.put("mandiName", targetMandi);
                priceData.put("currentPrice", currentPrice);
                priceData.put("availableQtyKg", availableQtyKg);
                priceData.put("trend", computedTrend);
                priceData.put("lastUpdatedAt", nowStr);
                db.collection(LIVE_PRICES_COL).document(priceId).set(priceData).get();
                db.collection(PRICE_HISTORY_COL).add(Map.of(
                        "agentId", agentId, "agentName", agentName, "cropName", cropName,
                        "category", targetCat, "mandiName", targetMandi, "price", currentPrice, "recordedAt", nowStr
                )).get();
                return priceData;
            } catch (Exception ignored) {
            }
        }

        if (memUsers.containsKey(agentId)) agentName = str(memUsers.get(agentId).get("name"), agentName);
        if (memAgentProfiles.containsKey(agentId)) {
            var p = memAgentProfiles.get(agentId);
            shopName = str(p.get("shopName"), shopName);
            licenseNo = str(p.get("licenseNo"), licenseNo);
        }
        String key = agentId + "::" + cropName;
        Map<String, Object> existing = memLivePrices.get(key);
        String priceId = existing != null ? str(existing.get("id"), key) : UUID.randomUUID().toString();
        String computedTrend = trend != null ? trend : "stable";
        if (existing != null && existing.get("currentPrice") instanceof Number oldN) {
            computedTrend = currentPrice > oldN.doubleValue() ? "up" : currentPrice < oldN.doubleValue() ? "down" : computedTrend;
        }
        Map<String, Object> priceData = new LinkedHashMap<>();
        priceData.put("id", priceId);
        priceData.put("agentId", agentId);
        priceData.put("agentName", agentName);
        priceData.put("shopName", shopName);
        priceData.put("licenseNo", licenseNo);
        priceData.put("cropName", cropName);
        priceData.put("category", targetCat);
        priceData.put("mandiName", targetMandi);
        priceData.put("currentPrice", currentPrice);
        priceData.put("availableQtyKg", availableQtyKg);
        priceData.put("trend", computedTrend);
        priceData.put("lastUpdatedAt", nowStr);
        memLivePrices.put(key, priceData);
        memPriceHistory.add(Map.of(
                "id", UUID.randomUUID().toString(),
                "agentId", agentId, "agentName", agentName, "cropName", cropName,
                "category", targetCat, "mandiName", targetMandi, "price", currentPrice, "recordedAt", nowStr
        ));
        return priceData;
    }

    public List<Map<String, Object>> getPriceHistory(String cropName, String mandiName) {
        Firestore db = firebaseConfig.firestoreOrNull();
        if (db != null) {
            try {
                com.google.cloud.firestore.Query q = db.collection(PRICE_HISTORY_COL);
                if (cropName != null && !cropName.isBlank()) q = q.whereEqualTo("cropName", cropName);
                if (mandiName != null && !mandiName.isBlank()) q = q.whereEqualTo("mandiName", mandiName);
                var snap = q.get().get();
                List<Map<String, Object>> list = new ArrayList<>();
                for (var doc : snap.getDocuments()) {
                    Map<String, Object> row = new LinkedHashMap<>(doc.getData());
                    row.put("id", doc.getId());
                    list.add(row);
                }
                list.sort(Comparator.comparing(m -> str(m.get("recordedAt"), "")));
                return list;
            } catch (Exception ignored) {
            }
        }
        synchronized (memPriceHistory) {
            return memPriceHistory.stream()
                    .filter(p -> cropName == null || cropName.isBlank() || cropName.equals(p.get("cropName")))
                    .filter(p -> mandiName == null || mandiName.isBlank() || mandiName.equals(p.get("mandiName")))
                    .sorted(Comparator.comparing(m -> str(m.get("recordedAt"), "")))
                    .toList();
        }
    }

    public List<Map<String, Object>> getContracts(String userId, String role) {
        Firestore db = firebaseConfig.firestoreOrNull();
        if (db != null) {
            try {
                com.google.cloud.firestore.Query q = db.collection(CONTRACTS_COL);
                if ("farmer".equals(role)) q = q.whereEqualTo("farmerId", userId);
                else if ("agent".equals(role)) q = q.whereEqualTo("agentId", userId);
                var snap = q.get().get();
                List<Map<String, Object>> list = new ArrayList<>();
                for (var doc : snap.getDocuments()) {
                    Map<String, Object> row = new LinkedHashMap<>(doc.getData());
                    row.put("id", doc.getId());
                    list.add(row);
                }
                list.sort(Comparator.comparing((Map<String, Object> m) -> str(m.get("bookedAt"), "")).reversed());
                return list;
            } catch (Exception ignored) {
            }
        }
        return memContracts.values().stream()
                .filter(c -> ("farmer".equals(role) && userId.equals(c.get("farmerId")))
                        || ("agent".equals(role) && userId.equals(c.get("agentId")))
                        || (!"farmer".equals(role) && !"agent".equals(role)))
                .sorted(Comparator.comparing((Map<String, Object> m) -> str(m.get("bookedAt"), "")).reversed())
                .toList();
    }

    public Map<String, Object> createContract(String farmerId, String agentId, String cropName,
                                              double quantityKg, double lockedPricePerKg, String mandiName, String notes) {
        String id = UUID.randomUUID().toString();
        Instant now = Instant.now();
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("id", id);
        data.put("farmerId", farmerId);
        data.put("farmerName", memUsers.containsKey(farmerId) ? memUsers.get(farmerId).get("name") : "Farmer");
        data.put("agentId", agentId);
        data.put("agentName", memUsers.containsKey(agentId) ? memUsers.get(agentId).get("name") : "Agent");
        data.put("mandiName", (mandiName != null && !mandiName.isBlank()) ? mandiName : "Kuppam Market");
        data.put("cropName", cropName);
        data.put("quantityKg", quantityKg);
        data.put("lockedPricePerKg", lockedPricePerKg);
        data.put("totalValue", quantityKg * lockedPricePerKg);
        data.put("bookedAt", now.toString());
        data.put("expiryTime", now.plus(24, ChronoUnit.HOURS).toString());
        data.put("status", "booked");
        data.put("notes", notes == null ? "" : notes);

        Firestore db = firebaseConfig.firestoreOrNull();
        if (db != null) {
            try {
                var fDoc = db.collection(USERS_COL).document(farmerId).get().get();
                if (fDoc.exists()) data.put("farmerName", fDoc.getString("name"));
                var aDoc = db.collection(USERS_COL).document(agentId).get().get();
                if (aDoc.exists()) data.put("agentName", aDoc.getString("name"));
                db.collection(CONTRACTS_COL).document(id).set(data).get();
            } catch (Exception ignored) {
            }
        }
        memContracts.put(id, data);
        return data;
    }

    public Map<String, Object> updateContractStatus(String contractId, String status, String notes) {
        Firestore db = firebaseConfig.firestoreOrNull();
        if (db != null) {
            try {
                var ref = db.collection(CONTRACTS_COL).document(contractId);
                var doc = ref.get().get();
                if (doc.exists()) {
                    Map<String, Object> updates = new LinkedHashMap<>();
                    updates.put("status", status);
                    updates.put("updatedAt", Instant.now().toString());
                    if (notes != null) updates.put("notes", notes);
                    ref.update(updates).get();
                    var updated = ref.get().get();
                    Map<String, Object> res = new LinkedHashMap<>(updated.getData());
                    res.put("id", updated.getId());
                    return res;
                }
            } catch (Exception ignored) {
            }
        }
        Map<String, Object> local = memContracts.get(contractId);
        if (local == null) {
            throw new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Contract not found");
        }
        local.put("status", status);
        local.put("updatedAt", Instant.now().toString());
        if (notes != null) local.put("notes", notes);
        return local;
    }

    public Map<String, Object> seedMarketData() {
        List<String> agentIds = List.of(
                ensureSeedAgent("9876543210", "kuppam.agent@krishiai.com", "Kuppam Mandi Traders",
                        "Kuppam Farmers Procurement Center #01", "Kuppam Market", "APMC-KUP-2024-101",
                        List.of("Tomato", "Onion", "Marigold Flowers", "Rice (Paddy)", "Green Chilli")),
                ensureSeedAgent("9876543211", "gudupalle.agent@krishiai.com", "Gudupalle Agro Shop",
                        "Gudupalle Co-op Procurement Yard", "Gudupalle Market", "APMC-GDP-2024-202",
                        List.of("Tomato", "Mango", "Potato", "Jasmine Flowers", "Groundnut")),
                ensureSeedAgent("9876543212", "nashik.agent@krishiai.com", "Ramesh Nashik Traders",
                        "Ramesh Mandi Shop #12", "Nashik APMC Market", "APMC-NSK-2024-884",
                        List.of("Grapes", "Onion", "Wheat", "Sugarcane"))
        );

        updateLivePrice(agentIds.get(0), "Tomato", 24, 1500, "Vegetables", "up", "Kuppam Market");
        updateLivePrice(agentIds.get(0), "Onion", 38, 2000, "Vegetables", "up", "Kuppam Market");
        updateLivePrice(agentIds.get(0), "Marigold Flowers", 60, 500, "Flowers", "up", "Kuppam Market");
        updateLivePrice(agentIds.get(0), "Rice (Paddy)", 34, 3000, "Grains & Cereals", "stable", "Kuppam Market");
        updateLivePrice(agentIds.get(0), "Green Chilli", 45, 800, "Vegetables", "up", "Kuppam Market");

        updateLivePrice(agentIds.get(1), "Tomato", 22, 1200, "Vegetables", "stable", "Gudupalle Market");
        updateLivePrice(agentIds.get(1), "Mango", 80, 600, "Fruits", "down", "Gudupalle Market");
        updateLivePrice(agentIds.get(1), "Potato", 20, 2500, "Vegetables", "stable", "Gudupalle Market");
        updateLivePrice(agentIds.get(1), "Jasmine Flowers", 120, 300, "Flowers", "up", "Gudupalle Market");
        updateLivePrice(agentIds.get(1), "Groundnut", 65, 1800, "Cash Crops", "up", "Gudupalle Market");

        updateLivePrice(agentIds.get(2), "Grapes", 65, 4000, "Fruits", "up", "Nashik APMC Market");
        updateLivePrice(agentIds.get(2), "Onion", 35, 5000, "Vegetables", "up", "Nashik APMC Market");
        updateLivePrice(agentIds.get(2), "Wheat", 28, 6000, "Grains & Cereals", "down", "Nashik APMC Market");

        return Map.of("message", "Seeded location-based Mandi markets (Kuppam, Gudupalle, Nashik) successfully!");
    }

    private String ensureSeedAgent(String phone, String email, String name, String shopName,
                                   String mandiName, String licenseNo, List<String> crops) {
        Firestore db = firebaseConfig.firestoreOrNull();
        if (db != null) {
            try {
                var snap = db.collection(USERS_COL).whereEqualTo("phone", phone).limit(1).get().get();
                if (!snap.isEmpty()) {
                    return snap.getDocuments().get(0).getId();
                }
                String aid = db.collection(USERS_COL).document().getId();
                db.collection(USERS_COL).document(aid).set(Map.of(
                        "id", aid, "name", name, "phone", phone, "email", email,
                        "role", "agent", "verificationStatus", "approved", "ratingAvg", 4.8,
                        "createdAt", Instant.now().toString()
                )).get();
                db.collection(AGENT_PROFILES_COL).document(aid).set(Map.of(
                        "userId", aid, "shopName", shopName, "mandiName", mandiName,
                        "licenseNo", licenseNo, "shopId", licenseNo,
                        "verificationStatus", "approved", "operatingHours", "05:00 AM - 08:00 PM",
                        "storageCapacity", "100 Tons Storage", "cropsDealt", crops
                )).get();
                return aid;
            } catch (Exception ignored) {
            }
        }
        String aid = "seed_agent_" + phone;
        memUsers.putIfAbsent(aid, new LinkedHashMap<>(Map.of(
                "id", aid, "name", name, "phone", phone, "email", email,
                "role", "agent", "verificationStatus", "approved", "ratingAvg", 4.8
        )));
        memAgentProfiles.putIfAbsent(aid, new LinkedHashMap<>(Map.of(
                "userId", aid, "shopName", shopName, "mandiName", mandiName,
                "licenseNo", licenseNo, "shopId", licenseNo,
                "verificationStatus", "approved", "operatingHours", "05:00 AM - 08:00 PM",
                "storageCapacity", "100 Tons Storage", "cropsDealt", crops
        )));
        return aid;
    }

    private Map<String, Object> defaultAgentProfile(String userId) {
        Map<String, Object> p = new LinkedHashMap<>();
        p.put("userId", userId);
        p.put("shopName", "Kuppam Farmers Procurement Center #01");
        p.put("mandiName", "Kuppam Market");
        p.put("licenseNo", "APMC-KUP-2024-101");
        p.put("shopId", "APMC-KUP-2024-101");
        p.put("proofDoc", "Kuppam Mandi License Certificate #KUP-101");
        p.put("verificationStatus", "approved");
        p.put("operatingHours", "05:00 AM - 08:00 PM");
        p.put("storageCapacity", "100 Tons Storage");
        p.put("cropsDealt", List.of("Tomato", "Onion", "Marigold Flowers", "Rice (Paddy)", "Green Chilli"));
        return p;
    }

    private static String str(Object o, String def) {
        return o == null ? def : String.valueOf(o);
    }
}
