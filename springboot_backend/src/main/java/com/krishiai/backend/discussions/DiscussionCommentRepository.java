package com.krishiai.backend.discussions;

import org.springframework.data.jpa.repository.JpaRepository;

public interface DiscussionCommentRepository extends JpaRepository<DiscussionCommentEntity, Long> {
}
