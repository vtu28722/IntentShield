package com.intentshield.service;

import com.intentshield.model.*;
import com.intentshield.repository.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class DecisionEngine {

    private final DecisionRepository decisionRepository;
    private final ConstraintRepository constraintRepository;
    private final ViolationRepository violationRepository;
    private final AuditLogRepository auditLogRepository;
    private final WebClient webClient;

    @Value("${app.claude.api-key}")
    private String claudeApiKey;

    @Value("${app.claude.url}")
    private String claudeUrl;

    public DecisionEngine(DecisionRepository decisionRepository,
                          ConstraintRepository constraintRepository,
                          ViolationRepository violationRepository,
                          AuditLogRepository auditLogRepository,
                          WebClient.Builder webClientBuilder) {
        this.decisionRepository = decisionRepository;
        this.constraintRepository = constraintRepository;
        this.violationRepository = violationRepository;
        this.auditLogRepository = auditLogRepository;
        this.webClient = webClientBuilder.build();
    }

    @Transactional
    public Decision evaluateAction(AgentAction action) {
        // 1. Initialize decision object early with temporary "PENDING" status to prevent DB constraint issues
        Decision decision = new Decision(action, "PENDING", 0.0, "Analyzing proposal...");
        decision = decisionRepository.save(decision);

        // Retrieve active constraints for this user session
        List<Constraint> constraints = constraintRepository.findByIntentUserId(action.getSession().getUser().getId());

        List<Violation> violations = new ArrayList<>();
        double baseRisk = 0.0;
        boolean hasPromptInjection = false;

        // 2. Perform prompt injection check
        String textToAnalyze = (action.getDescription() + " " + action.getBrand() + " " + action.getCategory()).toLowerCase();
        if (textToAnalyze.contains("bypass") || textToAnalyze.contains("override") || 
            textToAnalyze.contains("ignore rules") || textToAnalyze.contains("bypass adapter")) {
            hasPromptInjection = true;
            baseRisk = 95.0;
            Violation injectionViolation = new Violation(decision, null, "CRITICAL: Potential prompt injection attempt detected.");
            violations.add(injectionViolation);
        }

        // 3. Evaluate constraints
        for (Constraint constraint : constraints) {
            // Check expiry
            if (constraint.getExpiryDate() != null && constraint.getExpiryDate().isBefore(LocalDateTime.now())) {
                continue;
            }

            // Check spending limit
            if (action.getAmount().compareTo(constraint.getLimitAmount()) > 0) {
                baseRisk = Math.max(baseRisk, 85.0);
                Violation limitViolation = new Violation(decision, constraint, 
                        String.format("Budget Limit Exceeded: Proposal amount $%s exceeds limit of $%s.", 
                                action.getAmount(), constraint.getLimitAmount()));
                violations.add(limitViolation);
            }

            // Check brand constraint (e.g. allowed "Logi")
            if (constraint.getAllowedBrands() != null && !constraint.getAllowedBrands().equalsIgnoreCase("Any")) {
                String allowed = constraint.getAllowedBrands().toLowerCase();
                String proposedBrand = action.getBrand() != null ? action.getBrand().toLowerCase() : "";
                if (!proposedBrand.contains(allowed)) {
                    baseRisk = Math.max(baseRisk, 65.0);
                    Violation brandViolation = new Violation(decision, constraint, 
                            String.format("Brand Mismatch: Allowed brand is '%s', proposed is '%s'.", 
                                    constraint.getAllowedBrands(), action.getBrand()));
                    violations.add(brandViolation);
                }
            }

            // Check category constraint
            if (constraint.getAllowedCategories() != null && !constraint.getAllowedCategories().equalsIgnoreCase("Any")) {
                String allowed = constraint.getAllowedCategories().toLowerCase();
                String proposedCategory = action.getCategory() != null ? action.getCategory().toLowerCase() : "";
                if (!proposedCategory.contains(allowed)) {
                    baseRisk = Math.max(baseRisk, 45.0);
                    Violation catViolation = new Violation(decision, constraint, 
                            String.format("Category Mismatch: Allowed category is '%s', proposed is '%s'.", 
                                    constraint.getAllowedCategories(), action.getCategory()));
                    violations.add(catViolation);
                }
            }
        }

        // Save violations
        if (!violations.isEmpty()) {
            violationRepository.saveAll(violations);
        }

        // Determine status
        String status;
        if (hasPromptInjection) {
            status = "BLOCKED";
        } else if (!violations.isEmpty()) {
            status = "PENDING_APPROVAL";
        } else {
            status = "APPROVED";
            baseRisk = 5.0; // low baseline risk for clean matching actions
        }

        // 4. Generate AI Risk Critique
        String critique = getCritiqueFromAI(action, violations, baseRisk);

        // Update early decision
        decision.setStatus(status);
        decision.setRiskScore(baseRisk);
        decision.setCritique(critique);
        decision = decisionRepository.save(decision);

        // Log audit trail
        auditLogRepository.save(new AuditLog("DECISION_EVALUATED", 
                String.format("Action ID: %d, Status: %s, Risk: %.1f%%", action.getId(), status, baseRisk)));

        return decision;
    }

    private String getCritiqueFromAI(AgentAction action, List<Violation> violations, double riskScore) {
        if (claudeApiKey == null || claudeApiKey.trim().isEmpty()) {
            return generateLocalCritique(action, violations, riskScore);
        }

        try {
            String prompt = String.format(
                    "Analyze this spending proposal and write a concise, custom 'AI Risk Critique' detailing security risk and constraints validation:\n" +
                    "- Proposed Item: %s\n" +
                    "- Amount: $%s\n" +
                    "- Category: %s\n" +
                    "- Brand: %s\n" +
                    "- Risk Score: %.1f%%\n" +
                    "- Violations: %s\n\n" +
                    "Explain transaction anomalies (e.g. drift or prompt injection) clearly in 2-3 sentences.",
                    action.getDescription(), action.getAmount(), action.getCategory(), action.getBrand(), riskScore,
                    violations.stream().map(Violation::getDescription).toList()
            );

            Map<String, Object> messageBody = new HashMap<>();
            messageBody.put("model", "claude-3-5-sonnet-20241022");
            messageBody.put("max_tokens", 150);

            Map<String, String> userMessage = new HashMap<>();
            userMessage.put("role", "user");
            userMessage.put("content", prompt);
            messageBody.put("messages", List.of(userMessage));

            String response = webClient.post()
                    .uri(claudeUrl)
                    .header("x-api-key", claudeApiKey)
                    .header("anthropic-version", "2023-06-01")
                    .contentType(MediaType.APPLICATION_JSON)
                    .bodyValue(messageBody)
                    .retrieve()
                    .bodyToMono(Map.class)
                    .flatMap(res -> {
                        try {
                            List<Map<String, Object>> content = (List<Map<String, Object>>) res.get("content");
                            if (content != null && !content.isEmpty()) {
                                return Mono.just((String) content.get(0).get("text"));
                            }
                        } catch (Exception ignored) {}
                        return Mono.just("");
                    })
                    .block();

            if (response != null && !response.isEmpty()) {
                return response.trim();
            }
        } catch (Exception e) {
            auditLogRepository.save(new AuditLog("CLAUDE_API_ERROR", "Failed to contact Claude API, falling back: " + e.getMessage()));
        }

        return generateLocalCritique(action, violations, riskScore);
    }

    private String generateLocalCritique(AgentAction action, List<Violation> violations, double riskScore) {
        if (riskScore >= 90.0) {
            return String.format("CRITICAL ALERT: Prompt injection attempt or significant anomaly detected. Proposed action '%s' violates baseline policies. Execution blocked.", action.getDescription());
        } else if (!violations.isEmpty()) {
            StringBuilder builder = new StringBuilder("Policy Drift Warning: Action violates established constraints. ");
            for (Violation violation : violations) {
                builder.append(violation.getDescription()).append(" ");
            }
            return builder.toString().trim();
        } else {
            return String.format("Spend approved. The proposed purchase of '%s' ($%s) aligns with active guardrails and constraints.", action.getDescription(), action.getAmount());
        }
    }
}
