package com.intentshield.repository;

import com.intentshield.model.AgentSession;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
import java.util.List;

public interface AgentSessionRepository extends JpaRepository<AgentSession, Long> {
    Optional<AgentSession> findBySessionToken(String sessionToken);
    List<AgentSession> findByUserId(Long userId);
}
