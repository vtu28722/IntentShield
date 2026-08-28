package com.intentshield.repository;

import com.intentshield.model.Payment;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
import java.util.List;

public interface PaymentRepository extends JpaRepository<Payment, Long> {
    Optional<Payment> findByActionId(Long actionId);
    List<Payment> findByActionSessionUserId(Long userId);
}
