package com.krishiai.backend.feedback;

import com.krishiai.backend.security.AuthPrincipal;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/feedback")
public class FeedbackController {

    private final FeedbackService feedbackService;

    public FeedbackController(FeedbackService feedbackService) {
        this.feedbackService = feedbackService;
    }

    public record FeedbackRequest(String type, Integer rating, String message, String page, String pagePath) {}

    @PostMapping
    public ResponseEntity<Map<String, String>> submit(@AuthenticationPrincipal AuthPrincipal principal,
                                                      @RequestBody FeedbackRequest req) {
        String page = req.page() != null ? req.page() : req.pagePath();
        String id = feedbackService.saveFeedback(
                principal.effectiveUserId(),
                req.type(),
                req.rating(),
                req.message(),
                page
        );
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(Map.of("id", id, "message", "Thank you for your feedback."));
    }
}
