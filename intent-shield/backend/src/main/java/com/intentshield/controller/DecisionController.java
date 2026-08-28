package com.intentshield.controller;

import com.intentshield.model.Decision;
import com.intentshield.model.User;
import com.intentshield.repository.DecisionRepository;
import com.intentshield.repository.UserRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/api/decisions")
public class DecisionController {

    private final DecisionRepository decisionRepository;
    private final UserRepository userRepository;

    public DecisionController(DecisionRepository decisionRepository, UserRepository userRepository) {
        this.decisionRepository = decisionRepository;
        this.userRepository = userRepository;
    }

    @GetMapping
    public ResponseEntity<List<Decision>> getDecisions(Principal principal) {
        User user = userRepository.findByUsername(principal.getName())
                .orElseThrow(() -> new RuntimeException("Logged in user not found"));

        List<Decision> decisions = decisionRepository.findByActionSessionUserId(user.getId());
        return ResponseEntity.ok(decisions);
    }
}
