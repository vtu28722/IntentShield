package com.intentshield.repository;

import com.intentshield.model.Intent;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface IntentRepository extends JpaRepository<Intent, Long> {
    List<Intent> findByUserId(Long userId);
}
