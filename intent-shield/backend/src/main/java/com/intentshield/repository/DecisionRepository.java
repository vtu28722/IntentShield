package com.intentshield.repository;

import com.intentshield.model.Decision;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface DecisionRepository extends JpaRepository<Decision, Long> {
    Optional<Decision> findByActionId(Long actionId);
    List<Decision> findByActionSessionUserId(Long userId);
}
