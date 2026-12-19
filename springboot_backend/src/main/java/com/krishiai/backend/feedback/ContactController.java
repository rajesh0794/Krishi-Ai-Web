package com.krishiai.backend.feedback;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ContactController {

    private final ContactMessageRepository repo;

    public ContactController(ContactMessageRepository repo) {
        this.repo = repo;
    }

    public record ContactRequest(
            @NotBlank @Size(min = 3) String name,
            @NotBlank @Email String email,
            @NotBlank @Size(min = 3) String subject,
            @NotBlank @Size(min = 10, max = 3000) String message
    ) {}

    @PostMapping("/api/contactus")
    public ResponseEntity<Map<String, Object>> submit(@Valid @RequestBody ContactRequest req) {
        ContactMessageEntity entity = new ContactMessageEntity();
        entity.setName(req.name().trim());
        entity.setEmail(req.email().trim());
        entity.setSubject(req.subject().trim());
        entity.setMessage(req.message().trim());
        ContactMessageEntity saved = repo.save(entity);
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of(
                "success", true,
                "id", saved.getId(),
                "message", "Message sent successfully!"
        ));
    }
}
