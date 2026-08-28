package com.intentshield.controller;

import com.intentshield.dto.IntentRequest;
import com.intentshield.model.Intent;
import com.intentshield.model.User;
import com.intentshield.repository.UserRepository;
import com.intentshield.service.IntentService;
import com.intentshield.repository.IntentRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/api/intents")
public class IntentController {

    private final IntentService intentService;
    private final IntentRepository intentRepository;
    private final UserRepository userRepository;

    public IntentController(IntentService intentService, IntentRepository intentRepository, UserRepository userRepository) {
        this.intentService = intentService;
        this.intentRepository = intentRepository;
        this.userRepository = userRepository;
    }

    @PostMapping
    public ResponseEntity<?> createIntent(@RequestBody IntentRequest request, Principal principal) {
        User user = userRepository.findByUsername(principal.getName())
                .orElseThrow(() -> new RuntimeException("Logged in user not found"));

        Intent intent = intentService.createIntent(user, request.getRawText());
        return ResponseEntity.ok(intent);
    }

    @GetMapping
    public ResponseEntity<List<Intent>> getIntents(Principal principal) {
        User user = userRepository.findByUsername(principal.getName())
                .orElseThrow(() -> new RuntimeException("Logged in user not found"));

        List<Intent> intents = intentRepository.findByUserId(user.getId());
        return ResponseEntity.ok(intents);
    }
}
