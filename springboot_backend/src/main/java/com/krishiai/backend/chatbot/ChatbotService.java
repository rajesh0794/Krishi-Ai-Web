package com.krishiai.backend.chatbot;

import com.krishiai.backend.ai.LlmVisionClient;
import com.krishiai.backend.config.AppProperties;
import com.krishiai.backend.ml.RagKnowledgeBaseService;
import java.time.Instant;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedDeque;
import org.springframework.stereotype.Service;

@Service
public class ChatbotService {

    private final RagKnowledgeBaseService rag;
    private final LlmVisionClient llmClient;
    private final AppProperties properties;
    private final Map<String, Deque<Long>> rateWindows = new ConcurrentHashMap<>();

    public ChatbotService(RagKnowledgeBaseService rag, LlmVisionClient llmClient, AppProperties properties) {
        this.rag = rag;
        this.llmClient = llmClient;
        this.properties = properties;
    }

    public boolean isRateLimited(String ip) {
        int limit = Math.max(1, properties.getChatbot().getRateLimitPerMinute());
        long now = Instant.now().toEpochMilli();
        long cutoff = now - 60_000L;
        Deque<Long> q = rateWindows.computeIfAbsent(ip == null ? "unknown" : ip, k -> new ConcurrentLinkedDeque<>());
        synchronized (q) {
            while (!q.isEmpty() && q.peekFirst() < cutoff) {
                q.pollFirst();
            }
            if (q.size() >= limit) {
                return true;
            }
            q.addLast(now);
            return false;
        }
    }

    public Map<String, Object> ask(String prompt) {
        var retrieved = rag.retrieve(prompt, 3);
        boolean hasContext = !retrieved.sources().isEmpty();
        String systemPrompt = buildSystemPrompt(retrieved.context(), hasContext);

        List<Map<String, Object>> messages = List.of(
                Map.of("role", "system", "content", systemPrompt),
                Map.of("role", "user", "content", prompt)
        );

        if (llmClient.hasOpenRouter()) {
            try {
                String reply = llmClient.completeOpenRouterWithFallback(
                        List.of("openai/gpt-4o-mini", "meta-llama/llama-3.3-70b-instruct", "mistralai/mistral-small-3.1-24b-instruct:free"),
                        messages, 1024, 0.7, false);
                return Map.of("response", reply, "sources", retrieved.sources(), "has_context", hasContext);
            } catch (Exception ignored) {
            }
        }

        if (llmClient.hasGroq()) {
            try {
                String reply = llmClient.completeGroq("llama-3.1-8b-instant", messages, 1024, 0.7, false);
                if (reply != null && !reply.isBlank()) {
                    return Map.of("response", reply.trim(), "sources", retrieved.sources(), "has_context", hasContext);
                }
            } catch (Exception ignored) {
            }
        }

        // Local knowledge-base fallback
        String fallback;
        if (retrieved.context() != null && !retrieved.context().isBlank()) {
            String snippet = retrieved.context().length() > 1800
                    ? retrieved.context().substring(0, 1800)
                    : retrieved.context();
            fallback = "I couldn't reach the live AI provider right now, but I found the most relevant information from the Krishi-AI knowledge base:\n\n" + snippet;
        } else {
            fallback = "I couldn't reach the live AI provider and couldn't find a relevant answer in the local knowledge base. Please try again later.";
        }
        return Map.of("response", fallback, "sources", retrieved.sources(), "has_context", hasContext);
    }

    private String buildSystemPrompt(String context, boolean hasContext) {
        String base = "You are Krishi-AI, an intelligent agricultural assistant for the Krishi-AI platform. "
                + "Answer only questions related to agriculture, farming, crops, soil, irrigation, agricultural markets, and Krishi-AI features. "
                + "For unrelated questions, politely decline and invite a farming question. "
                + "1. Be helpful, concise, and farmer-friendly. "
                + "2. Provide specific, actionable advice. "
                + "3. Prioritize safe and sustainable methods. "
                + "4. Do not invent current prices, weather, diagnoses, or local conditions.";
        if (hasContext && context != null && !context.isBlank()) {
            base += "\n\n--- RELEVANT KNOWLEDGE BASE CONTEXT ---\n" + context + "\n--- END OF CONTEXT ---";
        }
        return base;
    }
}
