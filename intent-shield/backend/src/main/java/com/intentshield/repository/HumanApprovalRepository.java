package com.intentshield.repository;

import com.intentshield.model.HumanApproval;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
import java.util.List;

public interface HumanApprovalRepository extends JpaRepository<HumanApproval, Long> {
    Optional<HumanApproval> findByDecisionId(Long decisionId);
    List<HumanApproval> findByDecisionActionSessionUserId(Long userId);
}
