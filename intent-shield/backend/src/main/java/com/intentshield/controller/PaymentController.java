package com.intentshield.controller;

import com.intentshield.model.AgentAction;
import com.intentshield.model.Decision;
import com.intentshield.model.Payment;
import com.intentshield.repository.AgentActionRepository;
import com.intentshield.repository.DecisionRepository;
import com.intentshield.repository.PaymentRepository;
import com.intentshield.service.RazorpayPaymentService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    private final RazorpayPaymentService paymentService;
    private final AgentActionRepository actionRepository;
    private final PaymentRepository paymentRepository;
    private final DecisionRepository decisionRepository;

    public PaymentController(RazorpayPaymentService paymentService,
                             AgentActionRepository actionRepository,
                             PaymentRepository paymentRepository,
                             DecisionRepository decisionRepository) {
        this.paymentService = paymentService;
        this.actionRepository = actionRepository;
        this.paymentRepository = paymentRepository;
        this.decisionRepository = decisionRepository;
    }

    @PostMapping("/process/{actionId}")
    public ResponseEntity<?> processPayment(@PathVariable Long actionId) {
        AgentAction action = actionRepository.findById(actionId)
                .orElseThrow(() -> new RuntimeException("Action not found"));

        // If payment already exists, return it
        Optional<Payment> existing = paymentRepository.findByActionId(actionId);
        if (existing.isPresent()) {
            return ResponseEntity.ok(existing.get());
        }

        Payment payment = paymentService.processPayment(action);
        return ResponseEntity.ok(payment);
    }

    @PostMapping("/simulate-callback")
    public ResponseEntity<?> simulateCallback(@RequestBody Map<String, String> payload) {
        String paymentLinkId = payload.get("id"); // e.g. SIM_1234
        String status = payload.get("status"); // PAID or FAILED

        Payment payment = paymentRepository.findAll().stream()
                .filter(p -> p.getRazorpayOrderId().startsWith(paymentLinkId + "|"))
                .findFirst()
                .orElseThrow(() -> new RuntimeException("Payment not found"));

        payment.setStatus(status);
        paymentRepository.save(payment);

        if ("PAID".equalsIgnoreCase(status)) {
            // Also update the decision to APPROVED
            Optional<Decision> decisionOpt = decisionRepository.findByActionId(payment.getAction().getId());
            if (decisionOpt.isPresent()) {
                Decision decision = decisionOpt.get();
                decision.setStatus("APPROVED");
                decisionRepository.save(decision);
            }
        }

        Map<String, String> response = new HashMap<>();
        response.put("message", "Payment status updated to " + status);
        return ResponseEntity.ok(response);
    }
}
