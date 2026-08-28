package com.intentshield.repository;

import com.intentshield.model.Violation;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ViolationRepository extends JpaRepository<Violation, Long> {
    List<Violation> findByDecisionId(Long decisionId);
}
