package com.krishiai.backend.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "krishi")
public class AppProperties {

    private String jwtSecret = "krishi-ai-jwt-secret-dev-key-must-be-at-least-32-bytes-long";
    private String frontendUrl = "http://localhost:5173";
    private String corsOrigins = "http://localhost:5173,http://127.0.0.1:5173";
    private final Firebase firebase = new Firebase();
    private final Ai ai = new Ai();
    private final DataGov datagov = new DataGov();
    private final Chatbot chatbot = new Chatbot();

    public String getJwtSecret() { return jwtSecret; }
    public void setJwtSecret(String jwtSecret) { this.jwtSecret = jwtSecret; }
    public String getFrontendUrl() { return frontendUrl; }
    public void setFrontendUrl(String frontendUrl) { this.frontendUrl = frontendUrl; }
    public String getCorsOrigins() { return corsOrigins; }
    public void setCorsOrigins(String corsOrigins) { this.corsOrigins = corsOrigins; }
    public Firebase getFirebase() { return firebase; }
    public Ai getAi() { return ai; }
    public DataGov getDatagov() { return datagov; }
    public Chatbot getChatbot() { return chatbot; }

    public static class Firebase {
        private boolean enabled = true;
        private String credentialsPath = "";
        private String projectId = "krishi-ai-2c085";
        private String clientEmail = "";
        private String privateKey = "";

        public boolean isEnabled() { return enabled; }
        public void setEnabled(boolean enabled) { this.enabled = enabled; }

        public String getCredentialsPath() { return credentialsPath; }
        public void setCredentialsPath(String credentialsPath) { this.credentialsPath = credentialsPath; }
        public String getProjectId() { return projectId; }
        public void setProjectId(String projectId) { this.projectId = projectId; }
        public String getClientEmail() { return clientEmail; }
        public void setClientEmail(String clientEmail) { this.clientEmail = clientEmail; }
        public String getPrivateKey() { return privateKey; }
        public void setPrivateKey(String privateKey) { this.privateKey = privateKey; }
    }

    public static class Ai {
        private String openrouterApiKey = "";
        private String openrouterApiKeyBackup = "";
        private String openrouterFreeVisionModel = "google/gemma-4-26b-a4b-it:free";
        private String groqApiKey = "";
        private String openaiApiKey = "";
        private String geminiApiKey = "";
        private int aiRateLimitPerMinute = 30;

        public String getEffectiveOpenRouterKey() {
            if (openrouterApiKey != null && !openrouterApiKey.isBlank()) {
                return openrouterApiKey.trim();
            }
            return openrouterApiKeyBackup == null ? "" : openrouterApiKeyBackup.trim();
        }

        public String getOpenrouterApiKey() { return openrouterApiKey; }
        public void setOpenrouterApiKey(String openrouterApiKey) { this.openrouterApiKey = openrouterApiKey; }
        public String getOpenrouterApiKeyBackup() { return openrouterApiKeyBackup; }
        public void setOpenrouterApiKeyBackup(String openrouterApiKeyBackup) { this.openrouterApiKeyBackup = openrouterApiKeyBackup; }
        public String getOpenrouterFreeVisionModel() { return openrouterFreeVisionModel; }
        public void setOpenrouterFreeVisionModel(String openrouterFreeVisionModel) { this.openrouterFreeVisionModel = openrouterFreeVisionModel; }
        public String getGroqApiKey() { return groqApiKey == null ? "" : groqApiKey.trim(); }
        public void setGroqApiKey(String groqApiKey) { this.groqApiKey = groqApiKey; }
        public String getOpenaiApiKey() { return openaiApiKey == null ? "" : openaiApiKey.trim(); }
        public void setOpenaiApiKey(String openaiApiKey) { this.openaiApiKey = openaiApiKey; }
        public String getGeminiApiKey() { return geminiApiKey == null ? "" : geminiApiKey.trim(); }
        public void setGeminiApiKey(String geminiApiKey) { this.geminiApiKey = geminiApiKey; }
        public int getAiRateLimitPerMinute() { return aiRateLimitPerMinute; }
        public void setAiRateLimitPerMinute(int aiRateLimitPerMinute) { this.aiRateLimitPerMinute = aiRateLimitPerMinute; }
    }

    public static class DataGov {
        private String apiKey = "";
        private String mandiResourceId = "9ef84268-d588-465a-a308-a864a43d0070";

        public String getApiKey() { return apiKey == null ? "" : apiKey.trim(); }
        public void setApiKey(String apiKey) { this.apiKey = apiKey; }
        public String getMandiResourceId() { return mandiResourceId == null ? "" : mandiResourceId.trim(); }
        public void setMandiResourceId(String mandiResourceId) { this.mandiResourceId = mandiResourceId; }
    }

    public static class Chatbot {
        private int rateLimitPerMinute = 20;

        public int getRateLimitPerMinute() { return rateLimitPerMinute; }
        public void setRateLimitPerMinute(int rateLimitPerMinute) { this.rateLimitPerMinute = rateLimitPerMinute; }
    }
}
