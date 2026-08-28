package com.intentshield.repository;

import com.intentshield.model.AgentAction;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface AgentActionRepository extends JpaRepository<AgentAction, Long> {
    List<AgentAction> findBySessionId(Long sessionId);
}
