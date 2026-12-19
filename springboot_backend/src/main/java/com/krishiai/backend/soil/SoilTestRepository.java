package com.krishiai.backend.soil;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SoilTestRepository extends JpaRepository<SoilTestRecordEntity, Long> {
    Optional<SoilTestRecordEntity> findTopByOrderByIdDesc();
}
