package com.intentshield.controller;

import com.intentshield.dto.OverrideRequest;
import com.intentshield.model.*;
import com.intentshield.repository.DecisionRepository;
import com.intentshield.repository.HumanApprovalRepository;
import com.intentshield.repository.UserRepository;
import com.intentshield.service.RazorpayPaymentService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;

@RestController
@RequestMapping("/api/approvals")
public class HumanApprovalController {

    private final HumanApprovalRepository humanApprovalRepository;
    private final DecisionRepository decisionRepository;
    private final UserRepository userRepository;
    private final RazorpayPaymentService paymentService;

    public HumanApprovalController(HumanApprovalRepository humanApprovalRepository,
                                   DecisionRepository decisionRepository,
                                   UserRepository userRepository,
                                   RazorpayPaymentService paymentService) {
        this.humanApprovalRepository = humanApprovalRepository;
        this.decisionRepository = decisionRepository;
        this.userRepository = userRepository;
        this.paymentService = paymentService;
    }

    @PostMapping
    public ResponseEntity<?> approveDecision(@RequestBody OverrideRequest request, Principal principal) {
        User user = userRepository.findByUsername(principal.getName())
                .orElseThrow(() -> new RuntimeException("Supervisor user not found"));

        Decision decision = decisionRepository.findById(request.getDecisionId())
                .orElseThrow(() -> new RuntimeException("Decision not found"));

        HumanApproval approval = new HumanApproval(decision, user, request.getStatus(), request.getNotes());
        humanApprovalRepository.save(approval);

        decision.setStatus(request.getStatus());
        decisionRepository.save(decision);

        // If approved by human supervisor, auto-generate payment checkout link
        if ("APPROVED".equalsIgnoreCase(request.getStatus())) {
            Payment payment = paymentService.processPayment(decision.getAction());
            return ResponseEntity.ok(payment);
        }

        return ResponseEntity.ok(approval);
    }
}
