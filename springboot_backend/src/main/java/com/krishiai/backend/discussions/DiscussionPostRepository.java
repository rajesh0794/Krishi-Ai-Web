package com.krishiai.backend.discussions;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DiscussionPostRepository extends JpaRepository<DiscussionPostEntity, Long> {
    List<DiscussionPostEntity> findAllByOrderByCreatedAtDesc();
}
