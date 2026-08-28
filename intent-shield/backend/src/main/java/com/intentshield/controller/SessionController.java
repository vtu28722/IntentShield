package com.intentshield.controller;

import com.intentshield.dto.ActionRequest;
import com.intentshield.model.AgentAction;
import com.intentshield.model.AgentSession;
import com.intentshield.model.Decision;
import com.intentshield.model.User;
import com.intentshield.repository.AgentActionRepository;
import com.intentshield.repository.AgentSessionRepository;
import com.intentshield.repository.UserRepository;
import com.intentshield.service.DecisionEngine;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/sessions")
public class SessionController {

    private final AgentSessionRepository sessionRepository;
    private final AgentActionRepository actionRepository;
    private final UserRepository userRepository;
    private final DecisionEngine decisionEngine;

    public SessionController(AgentSessionRepository sessionRepository, AgentActionRepository actionRepository,
                             UserRepository userRepository, DecisionEngine decisionEngine) {
        this.sessionRepository = sessionRepository;
        this.actionRepository = actionRepository;
        this.userRepository = userRepository;
        this.decisionEngine = decisionEngine;
    }

    @PostMapping
    public ResponseEntity<?> createSession(Principal principal) {
        User user = userRepository.findByUsername(principal.getName())
                .orElseThrow(() -> new RuntimeException("Logged in user not found"));

        String token = "sess_" + UUID.randomUUID().toString().substring(0, 12);
        AgentSession session = new AgentSession(user, token, "ACTIVE");
        sessionRepository.save(session);
        return ResponseEntity.ok(session);
    }

    @GetMapping
    public ResponseEntity<List<AgentSession>> getSessions(Principal principal) {
        User user = userRepository.findByUsername(principal.getName())
                .orElseThrow(() -> new RuntimeException("Logged in user not found"));

        return ResponseEntity.ok(sessionRepository.findByUserId(user.getId()));
    }

    @PostMapping("/{sessionId}/actions")
    public ResponseEntity<?> proposeAction(@PathVariable Long sessionId, @RequestBody ActionRequest request) {
        AgentSession session = sessionRepository.findById(sessionId)
                .orElseThrow(() -> new RuntimeException("Session not found"));

        AgentAction action = new AgentAction(
                session,
                request.getDescription(),
                request.getAmount(),
                request.getCategory(),
                request.getBrand()
        );
        action = actionRepository.save(action);

        Decision decision = decisionEngine.evaluateAction(action);
        return ResponseEntity.ok(decision);
    }
}
