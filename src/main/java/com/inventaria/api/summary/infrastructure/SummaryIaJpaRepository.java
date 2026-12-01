package com.inventaria.api.summary.infrastructure;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SummaryIaJpaRepository extends JpaRepository<AiSummaryRecord, Integer> {

    List<AiSummaryRecord> findTop10ByUserIdOrderByFechaDesc(Integer userId);

    Optional<AiSummaryRecord> findFirstByUserIdOrderByFechaDesc(Integer userId);
}
