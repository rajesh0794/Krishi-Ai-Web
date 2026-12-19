package com.krishiai.backend.discussions;

import com.krishiai.backend.common.error.ApiException;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/discussions")
public class DiscussionController {

    private final DiscussionPostRepository postRepo;
    private final DiscussionCommentRepository commentRepo;

    public DiscussionController(DiscussionPostRepository postRepo, DiscussionCommentRepository commentRepo) {
        this.postRepo = postRepo;
        this.commentRepo = commentRepo;
    }

    @GetMapping("/posts")
    public List<Map<String, Object>> listPosts() {
        return postRepo.findAllByOrderByCreatedAtDesc().stream().map(DiscussionPostEntity::toDto).toList();
    }

    @PostMapping("/posts")
    public ResponseEntity<Map<String, Object>> createPost(@RequestBody Map<String, Object> body) {
        String content = body.get("content") == null ? "" : String.valueOf(body.get("content")).trim();
        if (content.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "Post content is required");
        }
        DiscussionPostEntity post = new DiscussionPostEntity();
        post.setContent(content);
        post.setAuthor(body.get("author") == null ? "Farmer" : String.valueOf(body.get("author")));
        DiscussionPostEntity saved = postRepo.save(post);
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("post", saved.toDto()));
    }

    @PostMapping("/posts/{postId}/comments")
    public ResponseEntity<Map<String, Object>> addComment(@PathVariable Long postId, @RequestBody Map<String, Object> body) {
        DiscussionPostEntity post = postRepo.findById(postId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Post not found"));
        String content = body.get("content") == null ? "" : String.valueOf(body.get("content")).trim();
        if (content.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "Comment content is required");
        }
        DiscussionCommentEntity comment = new DiscussionCommentEntity();
        comment.setContent(content);
        comment.setAuthor(body.get("author") == null ? "Farmer" : String.valueOf(body.get("author")));
        comment.setPost(post);
        DiscussionCommentEntity saved = commentRepo.save(comment);
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("comment", saved.toDto()));
    }

    @DeleteMapping("/posts/{postId}/comments/{commentId}")
    public Map<String, String> deleteComment(@PathVariable Long postId, @PathVariable Long commentId) {
        commentRepo.deleteById(commentId);
        return Map.of("message", "Comment deleted");
    }
}
