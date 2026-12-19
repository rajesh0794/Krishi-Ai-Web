package com.krishiai.backend;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.krishiai.backend.auth.UserEntity;
import com.krishiai.backend.auth.UserRepository;
import com.krishiai.backend.config.AppProperties;
import com.krishiai.backend.config.FirebaseConfig;
import com.krishiai.backend.security.AuthPrincipal;
import com.krishiai.backend.security.FirebaseTokenVerifier;
import com.krishiai.backend.security.JwtService;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SecurityAndMarketplaceTest {

    @TestConfiguration
    static class FirebaseTestDoubles {
        static final AtomicBoolean SIMULATE_FIRESTORE_UP = new AtomicBoolean(false);

        @Bean
        @Primary
        FirebaseConfig testFirebaseConfig(AppProperties props) {
            return new FirebaseConfig(props) {
                @Override
                public void init() {
                }

                @Override
                public boolean isReady() {
                    return SIMULATE_FIRESTORE_UP.get();
                }

                @Override
                public String addServerDocument(String collection, Map<String, Object> fields) {
                    return SIMULATE_FIRESTORE_UP.get() ? "fb_doc_999" : null;
                }
            };
        }

        @Bean
        @Primary
        FirebaseTokenVerifier testFirebaseTokenVerifier(FirebaseConfig cfg) {
            return new FirebaseTokenVerifier(cfg) {
                @Override
                public AuthPrincipal verify(String idToken) {
                    if ("valid-fb-token".equals(idToken)) {
                        return new AuthPrincipal("fb-uid-1", null, "f@krishi.ai", "Farmer", "farmer", "firebase");
                    }
                    throw new IllegalArgumentException("Not a Firebase token in test");
                }
            };
        }
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper mapper;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @BeforeEach
    void init() {
        FirebaseTestDoubles.SIMULATE_FIRESTORE_UP.set(false);
    }

    @Test
    @DisplayName("Auth signup -> signin -> user profile + admin RBAC enforcement + crop history CRUD")
    void authUserAdminAndCropHistoryFlow() throws Exception {
        String email = "farmer_" + System.nanoTime() + "@krishi.ai";
        mockMvc.perform(post("/api/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "firstName": "Ravi",
                                  "lastName": "Kumar",
                                  "email": "%s",
                                  "password": "password123"
                                }
                                """.formatted(email)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.message", containsString("Registration successful")));

        MvcResult loginRes = mockMvc.perform(post("/api/auth/signin")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "%s",
                                  "password": "password123"
                                }
                                """.formatted(email)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.user.email").value(email))
                .andReturn();

        String userToken = mapper.readTree(loginRes.getResponse().getContentAsString()).get("accessToken").asText();

        // Anonymous profile -> 401
        mockMvc.perform(get("/api/user/profile"))
                .andExpect(status().isUnauthorized());

        // Authenticated profile -> 200
        mockMvc.perform(get("/api/user/profile").header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(email));

        // Regular user accessing admin route -> 403
        mockMvc.perform(get("/api/admin/users").header("Authorization", "Bearer " + userToken))
                .andExpect(status().isForbidden());

        // Create admin user & token -> 200 on admin route
        UserEntity admin = new UserEntity();
        admin.setFirstName("Admin");
        admin.setLastName("Root");
        admin.setEmail("admin_" + System.nanoTime() + "@krishi.ai");
        admin.setUsername("admin_" + System.nanoTime());
        admin.setPassword(passwordEncoder.encode("secret123"));
        admin.setRole("admin");
        admin.setVerified(true);
        UserEntity savedAdmin = userRepository.save(admin);
        String adminToken = jwtService.generateAccessToken(
                String.valueOf(savedAdmin.getId()), "admin", "Admin", savedAdmin.getEmail());

        mockMvc.perform(get("/api/admin/users").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.users", hasSize(greaterThan(0))));

        // Crop history CRUD
        MvcResult savedHist = mockMvc.perform(post("/api/crop/save")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"inputs\":{\"N\":90,\"P\":42},\"prediction\":\"rice\",\"confidence\":96.5}"))
                .andExpect(status().isCreated())
                .andReturn();
        long histId = mapper.readTree(savedHist.getResponse().getContentAsString()).get("record").get("id").asLong();

        mockMvc.perform(get("/api/crop/history").header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].prediction").value("rice"));

        mockMvc.perform(delete("/api/crop/history/" + histId).header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("T04: Feedback auth, validation, 503 when Firestore unavailable, 201 when Firestore succeeds")
    void feedbackAuthAndFirestoreContract() throws Exception {
        // 1. Unauthenticated -> 401
        mockMvc.perform(post("/api/feedback")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"type\":\"suggestion\",\"message\":\"Great tool\"}"))
                .andExpect(status().isUnauthorized());

        // 2. Validation -> 400
        mockMvc.perform(post("/api/feedback")
                        .header("Authorization", "Bearer valid-fb-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"type\":\"invalid_type\",\"message\":\"hello\"}"))
                .andExpect(status().isBadRequest());

        // 3. Firestore unavailable -> 503 exact message
        mockMvc.perform(post("/api/feedback")
                        .header("Authorization", "Bearer valid-fb-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"type\":\"rating\",\"rating\":5,\"message\":\"Awesome!\"}"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.detail").value("Feedback could not be saved. Please try again later."));

        // 4. Simulated Firestore success -> 201 Created with id
        FirebaseTestDoubles.SIMULATE_FIRESTORE_UP.set(true);
        mockMvc.perform(post("/api/feedback")
                        .header("Authorization", "Bearer valid-fb-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"type\":\"bug\",\"message\":\"Button misaligned\",\"page\":\"/crop\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value("fb_doc_999"));
    }

    @Test
    @DisplayName("T06: Nursery seed, search, and authenticated order creation with stock decrement")
    void nurserySeedSearchAndOrder() throws Exception {
        mockMvc.perform(post("/api/nursery/seed"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nurseries").value(12))
                .andExpect(jsonPath("$.crops").value(72));

        mockMvc.perform(get("/api/nursery/search").param("query", "Tomato"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.crops", hasSize(greaterThan(0))));

        String farmerToken = jwtService.generateAccessToken("farmer_101", "farmer", "Ramesh", "ramesh@krishi.ai");
        mockMvc.perform(post("/api/nursery/orders")
                        .header("Authorization", "Bearer " + farmerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nursery_id": "nursery_seed_0",
                                  "items": [{"plantId": "nursery_seed_0_crop_0", "quantity": 10}],
                                  "fulfillment_type": "pickup",
                                  "payment_method": "cod"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.total").value(40.0))
                .andExpect(jsonPath("$.status").value("pending"));

        // Verify stock decremented from 500 to 490
        mockMvc.perform(get("/api/nursery/crops/nursery_seed_0_crop_0"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.quantity").value(490));
    }

    @Test
    @DisplayName("T07: Market quick-login, live price update, and forward contract flow")
    void marketMarketplaceFlow() throws Exception {
        MvcResult farmerAuth = mockMvc.perform(post("/api/market/auth/quick-login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"role\":\"farmer\",\"name\":\"Suresh\",\"phone\":\"9876543210\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.token").isNotEmpty())
                .andReturn();
        JsonNode farmerData = mapper.readTree(farmerAuth.getResponse().getContentAsString()).get("data");
        String farmerId = farmerData.get("user").get("id").asText();

        MvcResult agentAuth = mockMvc.perform(post("/api/market/auth/quick-login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"role\":\"agent\",\"name\":\"MandiAgent\",\"phone\":\"9123456780\"}"))
                .andExpect(status().isOk())
                .andReturn();
        String agentId = mapper.readTree(agentAuth.getResponse().getContentAsString())
                .get("data").get("user").get("id").asText();

        mockMvc.perform(post("/api/market/prices")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "agentId": "%s",
                                  "cropName": "Tomato",
                                  "currentPrice": 32.5,
                                  "availableQtyKg": 1200,
                                  "category": "Vegetables",
                                  "trend": "up",
                                  "mandiName": "Kuppam Market"
                                }
                                """.formatted(agentId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        mockMvc.perform(post("/api/market/contracts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "farmerId": "%s",
                                  "agentId": "%s",
                                  "cropName": "Tomato",
                                  "quantityKg": 200,
                                  "lockedPricePerKg": 32.5,
                                  "mandiName": "Kuppam Market"
                                }
                                """.formatted(farmerId, agentId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.totalValue").value(6500.0));

        mockMvc.perform(get("/api/market/contracts").param("userId", farmerId).param("role", "farmer"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(greaterThan(0))));
    }

    @Test
    @DisplayName("Shop, Rent, Discussions, Contact, and Disease PDF/Prevention endpoints work cleanly")
    void shopRentDiscussionsContactAndDiseaseFlow() throws Exception {
        mockMvc.perform(get("/api/shop/products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.products", hasSize(greaterThan(0))));

        mockMvc.perform(get("/api/rent/products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(5)));

        String userToken = jwtService.generateAccessToken("rent_u1", "customer", "Seetha", "seetha@krishi.ai");
        mockMvc.perform(post("/api/rent/order")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"productId\":1,\"days\":3}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.order.totalCost").value(4500));

        MvcResult postRes = mockMvc.perform(post("/api/discussions/posts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"Best paddy variety for Kharif?\",\"author\":\"FarmerA\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        long postId = mapper.readTree(postRes.getResponse().getContentAsString()).get("post").get("id").asLong();

        mockMvc.perform(post("/api/discussions/posts/" + postId + "/comments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"Try BPT 5204!\",\"author\":\"Agronomist\"}"))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/discussions/posts"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].comments", hasSize(1)));

        mockMvc.perform(post("/api/contactus")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Mahesh\",\"email\":\"mahesh@example.com\",\"subject\":\"App Support\",\"message\":\"Need help with soil report upload on mobile\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true));

        mockMvc.perform(post("/api/disease-prevention")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"plant\":\"Tomato\",\"disease\":\"Early Blight\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.prevention_steps").isArray());

        mockMvc.perform(get("/api/disease-report/pdf")
                        .param("plant", "Tomato")
                        .param("disease", "Early Blight")
                        .param("severity", "Moderate"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.base64_pdf").isNotEmpty())
                .andExpect(jsonPath("$.filename", containsString(".pdf")));

        // Vision disease detection without API keys -> 503 safely
        BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_RGB);
        var g = img.createGraphics();
        g.setColor(Color.GREEN);
        g.fillRect(0, 0, 16, 16);
        g.dispose();
        ByteArrayOutputStream imgOut = new ByteArrayOutputStream();
        ImageIO.write(img, "png", imgOut);
        MockMultipartFile leafPart = new MockMultipartFile("image", "leaf.png", "image/png", imgOut.toByteArray());
        mockMvc.perform(multipart("/api/disease-detection").file(leafPart))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.detail", containsString("vision API configuration")));
    }
}
