package com.krishiai.backend.discussions;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Entity
@Table(name = "discussion_posts")
public class DiscussionPostEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(columnDefinition = "TEXT", nullable = false)
    private String content;

    private String author;
    private Instant createdAt = Instant.now();

    @OneToMany(mappedBy = "post", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @OrderBy("createdAt DESC")
    private List<DiscussionCommentEntity> comments = new ArrayList<>();

    public Long getId() { return id; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public String getAuthor() { return author; }
    public void setAuthor(String author) { this.author = author; }
    public Instant getCreatedAt() { return createdAt; }
    public List<DiscussionCommentEntity> getComments() { return comments; }

    public Map<String, Object> toDto() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("_id", String.valueOf(id));
        map.put("id", id);
        map.put("content", content);
        map.put("author", author);
        map.put("createdAt", createdAt.toString());
        map.put("comments", comments.stream().map(DiscussionCommentEntity::toDto).toList());
        return map;
    }
}
