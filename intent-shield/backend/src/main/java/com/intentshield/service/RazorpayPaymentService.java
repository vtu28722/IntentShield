package com.intentshield.service;

import com.intentshield.model.AgentAction;
import com.intentshield.model.Payment;
import com.intentshield.repository.PaymentRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Service
public class RazorpayPaymentService {

    private final PaymentRepository paymentRepository;
    private final WebClient webClient;

    @Value("${app.razorpay.key-id}")
    private String keyId;

    @Value("${app.razorpay.key-secret}")
    private String keySecret;

    public RazorpayPaymentService(PaymentRepository paymentRepository, WebClient.Builder webClientBuilder) {
        this.paymentRepository = paymentRepository;
        this.webClient = webClientBuilder.build();
    }

    @Transactional
    public Payment processPayment(AgentAction action) {
        BigDecimal amountInInr = action.getAmount().multiply(new BigDecimal("83.0")); // USD to INR conversion
        int amountInPaise = amountInInr.multiply(new BigDecimal("100")).intValue();

        String checkoutUrl;
        String paymentLinkId;

        if (keyId == null || keyId.trim().isEmpty() || keySecret == null || keySecret.trim().isEmpty()) {
            // Fallback simulator URL
            paymentLinkId = "SIM_" + UUID.randomUUID().toString().substring(0, 8);
            checkoutUrl = "http://localhost:5173/payment-simulator?amount=" + action.getAmount() + "&id=" + paymentLinkId;
        } else {
            try {
                Map<String, Object> body = new HashMap<>();
                body.put("amount", amountInPaise);
                body.put("currency", "INR");
                body.put("accept_partial", false);
                body.put("description", "Agent spend authorization for: " + action.getDescription());

                Map<String, String> customer = new HashMap<>();
                customer.put("name", "Human Supervisor");
                customer.put("email", "supervisor@intentshield.ai");
                customer.put("contact", "+919999999999");
                body.put("customer", customer);

                body.put("callback_url", "http://localhost:5173/dashboard?status=paid");
                body.put("callback_method", "get");

                String authHeader = "Basic " + Base64.getEncoder().encodeToString(
                        (keyId + ":" + keySecret).getBytes(StandardCharsets.UTF_8)
                );

                Map<String, Object> response = webClient.post()
                        .uri("https://api.razorpay.com/v1/payment_links")
                        .header("Authorization", authHeader)
                        .contentType(MediaType.APPLICATION_JSON)
                        .bodyValue(body)
                        .retrieve()
                        .bodyToMono(Map.class)
                        .block();

                if (response != null && response.containsKey("short_url")) {
                    checkoutUrl = (String) response.get("short_url");
                    paymentLinkId = (String) response.get("id");
                } else {
                    throw new RuntimeException("Empty response from Razorpay");
                }
            } catch (Exception e) {
                paymentLinkId = "ERR_" + UUID.randomUUID().toString().substring(0, 8);
                checkoutUrl = "http://localhost:5173/payment-simulator?amount=" + action.getAmount() + "&id=" + paymentLinkId + "&error=gateway";
            }
        }

        // Store the URL inside the razorpayOrderId column separated by a pipe symbol ("id|url")
        String razorpayOrderId = paymentLinkId + "|" + checkoutUrl;

        Payment payment = new Payment(action, action.getAmount(), "PENDING", razorpayOrderId);
        return paymentRepository.save(payment);
    }
}
