package com.intentshield.repository;

import com.intentshield.model.Constraint;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ConstraintRepository extends JpaRepository<Constraint, Long> {
    List<Constraint> findByIntentId(Long intentId);
    List<Constraint> findByIntentUserId(Long userId);
}
