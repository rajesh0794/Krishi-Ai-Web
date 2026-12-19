package com.krishiai.backend.disease;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DiseaseHistoryRepository extends JpaRepository<DiseaseHistoryEntity, Long> {
    List<DiseaseHistoryEntity> findTop30ByOrderByIdDesc();
}
