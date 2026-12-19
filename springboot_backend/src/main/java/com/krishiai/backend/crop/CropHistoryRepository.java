package com.krishiai.backend.crop;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CropHistoryRepository extends JpaRepository<CropHistoryEntity, Long> {
    List<CropHistoryEntity> findTop20ByUserIdOrderByCreatedAtDesc(String userId);
    Optional<CropHistoryEntity> findByIdAndUserId(Long id, String userId);
}
