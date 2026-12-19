package com.krishiai.backend.chatbot;

import com.krishiai.backend.common.error.ApiException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.constraints.Size;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ChatbotController {

    private final ChatbotService chatbotService;

    public ChatbotController(ChatbotService chatbotService) {
        this.chatbotService = chatbotService;
    }

    public record ChatRequest(
            @Size(max = 2000) String prompt,
            @Size(max = 2000) String message,
            String user_id
    ) {}

    @PostMapping({"/api/chatbot", "/api/chatbot/chat"})
    public Map<String, Object> chat(HttpServletRequest request, @RequestBody ChatRequest req) {
        String text = (req.prompt() != null && !req.prompt().isBlank()) ? req.prompt() : req.message();
        if (text == null || text.isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "Either 'prompt' or 'message' must be provided");
        }
        if (chatbotService.isRateLimited(request.getRemoteAddr())) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "RATE_LIMITED", "Rate limit exceeded. Please wait and try again.");
        }
        return chatbotService.ask(text.trim());
    }
}
