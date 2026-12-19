package com.krishiai.backend;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import javax.imageio.ImageIO;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ApiCompatibilityTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    @DisplayName("Health endpoints return UP status")
    void healthEndpointReturnsOk() throws Exception {
        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ok"));

        mockMvc.perform(get("/api/cropidentification/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ok"));
    }

    @Test
    @DisplayName("T01: Pure-Java RandomForest & RBF SVM crop recommendations + model accuracy check")
    void cropRecommendationPredictAndAccuracy() throws Exception {
        // Rice input matching Crop_recommendation.csv
        mockMvc.perform(post("/api/croprecommendation/predict")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "category": "field_crops",
                                  "Nitrogen": 90,
                                  "Phosphorus": 42,
                                  "Potassium": 43,
                                  "Temperature": 21.0,
                                  "Humidity": 82.0,
                                  "ph": 6.5,
                                  "Rainfall": 203.0
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.Prediction").value("rice"))
                .andExpect(jsonPath("$.Confidence", greaterThan(50.0)))
                .andExpect(jsonPath("$.Alternatives", hasSize(3)));

        // Legacy camelCase/lowercase alias route
        mockMvc.perform(post("/api/crop/predict")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "category": "vegetables",
                                  "nitrogen": 120,
                                  "phosphorus": 60,
                                  "potassium": 60,
                                  "temperature": 25.0,
                                  "humidity": 75.0,
                                  "pH": 6.2,
                                  "rainfall": 90.0
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.Prediction").isNotEmpty())
                .andExpect(jsonPath("$.Category").value("vegetables"));

        // Invalid pH -> 400
        mockMvc.perform(post("/api/croprecommendation/predict")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "Nitrogen": 90,
                                  "Phosphorus": 42,
                                  "Potassium": 43,
                                  "Temperature": 21.0,
                                  "Humidity": 82.0,
                                  "ph": 19.0,
                                  "Rainfall": 203.0
                                }
                                """))
                .andExpect(status().isBadRequest());

        // Evaluate accuracy against full dataset
        mockMvc.perform(get("/api/croprecommendation/accuracy").param("category", "field_crops"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.overall_accuracy", greaterThan(0.95)));
    }

    @Test
    @DisplayName("T02: Commodity price overview and CART DecisionTreeRegressor forecast")
    void priceOverviewAndForecast() throws Exception {
        mockMvc.perform(get("/api/prices/overview"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.top_gainers", hasSize(5)))
                .andExpect(jsonPath("$.top_losers", hasSize(5)))
                .andExpect(jsonPath("$.six_months_forecast", hasSize(6)))
                .andExpect(jsonPath("$.commodities", hasSize(23)));

        mockMvc.perform(get("/api/priceprediction/commodities"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.commodities", hasItem("wheat")));

        mockMvc.perform(post("/api/prices/commodity")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"cropName\":\"wheat\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("wheat"))
                .andExpect(jsonPath("$.current_price", greaterThan(0.0)))
                .andExpect(jsonPath("$.forecast_values", hasSize(12)));
    }

    @Test
    @DisplayName("T03: Chatbot TF-IDF RAG fallback works cleanly when external AI keys are empty")
    void chatbotRagFallbackWorks() throws Exception {
        mockMvc.perform(post("/api/chatbot")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"prompt\":\"What can Krishi-AI help farmers with?\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.response", containsString("Krishi-AI")))
                .andExpect(jsonPath("$.has_context").value(true))
                .andExpect(jsonPath("$.sources", hasSize(greaterThan(0))));

        mockMvc.perform(post("/api/chatbot/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\":\"   \"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("T05: Strict crop rotation, ML rotation, and 3-year agronomic rotation plan")
    void cropRotationAndPlan() throws Exception {
        mockMvc.perform(post("/api/croprotationplan/generate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"previous_crop\":\"Soybean\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.previous_crop").value("Soybean"))
                .andExpect(jsonPath("$.year_plans", hasSize(3)))
                .andExpect(jsonPath("$.year_plans[0].crop", not("Soybean")));

        mockMvc.perform(post("/api/croprotation/recommend")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"previous_crop\":\"Rice\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.recommended_crop").value("Chickpea"))
                .andExpect(jsonPath("$.reason").isNotEmpty());

        mockMvc.perform(post("/api/croprotation/recommend")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"previous_crop\":\"UnknownAlienPlant\"}"))
                .andExpect(status().isUnprocessableEntity());

        mockMvc.perform(post("/api/croprecommendation/recommend")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "Previous Crop": "Wheat",
                                  "Soil Type": "Loamy",
                                  "Moisture Level": 55,
                                  "Nitrogen (N)": 70,
                                  "Phosphorus (P)": 35,
                                  "Potassium (K)": 40
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$['Recommended Crop']").isNotEmpty());
    }

    @Test
    @DisplayName("Soil test save, PDFBox OCR, soil health RF, fertilizer RF, and soil RGB image classifier")
    void soilAndFertilizerWorkflow() throws Exception {
        // 1. Save manual soil test
        mockMvc.perform(post("/api/soil-test")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nitrogen": 220,
                                  "phosphorus": 14,
                                  "potassium": 150,
                                  "ph": 6.6,
                                  "organic_carbon": 0.65,
                                  "ec": 0.42
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.message", containsString("saved")));

        // 2. Analyze soil health using latest saved record
        mockMvc.perform(post("/api/soil-health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.score", greaterThanOrEqualTo(0.0)))
                .andExpect(jsonPath("$.summary").isNotEmpty())
                .andExpect(jsonPath("$.breakdown").isArray());

        // 3. Recommend fertilizer using latest saved record
        mockMvc.perform(post("/api/fertilizer-recommendation"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fertilizers").isArray())
                .andExpect(jsonPath("$.schedule").isArray())
                .andExpect(jsonPath("$.soil_summary").isNotEmpty());

        // 4. Soil OCR with dynamically generated PDF via PDFBox
        byte[] pdfBytes;
        try (PDDocument doc = new PDDocument(); ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            PDPage page = new PDPage();
            doc.addPage(page);
            try (PDPageContentStream cs = new PDPageContentStream(doc, page)) {
                cs.beginText();
                cs.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 12);
                cs.newLineAtOffset(50, 700);
                cs.showText("Nitrogen: 215 kg/ha  Phosphorus: 18 kg/ha  Potassium: 190 kg/ha");
                cs.newLineAtOffset(0, -20);
                cs.showText("Soil pH: 6.8  Organic Carbon: 0.72 %  Electrical Conductivity: 0.45 dS/m");
                cs.endText();
            }
            doc.save(baos);
            pdfBytes = baos.toByteArray();
        }
        MockMultipartFile pdfPart = new MockMultipartFile("pdf", "soil_report.pdf", "application/pdf", pdfBytes);
        mockMvc.perform(multipart("/api/soil-test/ocr").file(pdfPart))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nitrogen").value(215.0))
                .andExpect(jsonPath("$.phosphorus").value(18.0))
                .andExpect(jsonPath("$.potassium").value(190.0))
                .andExpect(jsonPath("$.ph").value(6.8));

        // 5. Soil image analysis with synthetic RGB JPEG
        BufferedImage img = new BufferedImage(32, 32, BufferedImage.TYPE_INT_RGB);
        var g = img.createGraphics();
        g.setColor(new Color(145, 70, 50));
        g.fillRect(0, 0, 32, 32);
        g.dispose();
        ByteArrayOutputStream imgOut = new ByteArrayOutputStream();
        ImageIO.write(img, "jpg", imgOut);
        MockMultipartFile imgPart = new MockMultipartFile("image", "soil.jpg", "image/jpeg", imgOut.toByteArray());
        mockMvc.perform(multipart("/api/soil-image-analysis").file(imgPart))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.soil_type").isNotEmpty())
                .andExpect(jsonPath("$.confidence", greaterThan(0.0)));
    }

    @Test
    @DisplayName("T08: Mandi API without key and vision endpoints without keys return safe 503 without leaking secrets")
    void externalServicesMissingKeyReturn503Safely() throws Exception {
        mockMvc.perform(get("/api/prices/mandi"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.detail").isNotEmpty())
                .andExpect(jsonPath("$.detail", not(containsString("Exception"))));

        mockMvc.perform(post("/api/irrigation/predict")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"temperature\":36,\"humidity\":30,\"moisture\":18,\"nitrogen\":40,\"potassium\":30,\"phosphorous\":20}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.prediction", containsString("High Irrigation")));

        mockMvc.perform(post("/api/mushroom/predict")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"odor\":\"foul\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.prediction").value("Poisonous"));

        // Global AI rate limit (default 30/min per IP) returns 429 RATE_LIMITED on 31st request
        for (int i = 0; i < 30; i++) {
            mockMvc.perform(post("/api/disease-chatbot")
                            .header("X-Forwarded-For", "198.51.100.77")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"message\":\"leaf spots\"}"))
                    .andExpect(status().isServiceUnavailable());
        }
        mockMvc.perform(post("/api/disease-chatbot")
                        .header("X-Forwarded-For", "198.51.100.77")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\":\"leaf spots\"}"))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.code").value("RATE_LIMITED"));
    }
}
