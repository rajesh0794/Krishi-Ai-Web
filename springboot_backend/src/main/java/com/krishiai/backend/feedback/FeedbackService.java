package com.krishiai.backend.feedback;

import com.krishiai.backend.common.error.ApiException;
import com.krishiai.backend.common.error.ServiceUnavailableException;
import com.krishiai.backend.config.FirebaseConfig;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
public class FeedbackService {

    private static final Logger log = LoggerFactory.getLogger(FeedbackService.class);
    private static final Set<String> TYPES = Set.of("rating", "suggestion", "bug");

    private final FirebaseConfig firebaseConfig;

    public FeedbackService(FirebaseConfig firebaseConfig) {
        this.firebaseConfig = firebaseConfig;
    }

    public String saveFeedback(String userId, String type, Integer rating, String message, String page) {
        if (type == null || !TYPES.contains(type)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "Choose a valid feedback type.");
        }
        if ("rating".equals(type) && (rating == null || rating < 1 || rating > 5)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "Select a rating from 1 to 5.");
        }
        String trimmedMsg = message == null ? "" : message.trim();
        if (message == null || message.length() > 2000 || (!"rating".equals(type) && trimmedMsg.isEmpty())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "Enter a description of up to 2,000 characters.");
        }
        if (page != null && (page.length() > 500 || !page.startsWith("/") || page.startsWith("//"))) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "Invalid page path.");
        }

        try {
            Map<String, Object> doc = new HashMap<>();
            doc.put("userId", userId);
            doc.put("type", type);
            doc.put("rating", "rating".equals(type) ? rating : null);
            doc.put("message", trimmedMsg);
            doc.put("page", (page == null || page.isBlank()) ? "/" : page);
            String id = firebaseConfig.addServerDocument("platformFeedback", doc);
            if (id == null) {
                throw new ServiceUnavailableException("Feedback could not be saved. Please try again later.");
            }
            return id;
        } catch (ServiceUnavailableException ex) {
            throw ex;
        } catch (Exception ex) {
            log.error("Feedback save failed: {}", ex.getMessage());
            throw new ServiceUnavailableException("Feedback could not be saved. Please try again later.");
        }
    }
}
