package com.intentshield.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "constraints")
public class Constraint {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "intent_id", nullable = false)
    private Intent intent;

    @Column(name = "limit_amount", nullable = false)
    private BigDecimal limitAmount;

    @Column(name = "allowed_brands")
    private String allowedBrands;

    @Column(name = "allowed_categories")
    private String allowedCategories;

    @Column(name = "expiry_date")
    private LocalDateTime expiryDate;

    public Constraint() {}

    public Constraint(Intent intent, BigDecimal limitAmount, String allowedBrands, String allowedCategories, LocalDateTime expiryDate) {
        this.intent = intent;
        this.limitAmount = limitAmount;
        this.allowedBrands = allowedBrands;
        this.allowedCategories = allowedCategories;
        this.expiryDate = expiryDate;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Intent getIntent() {
        return intent;
    }

    public void setIntent(Intent intent) {
        this.intent = intent;
    }

    public BigDecimal getLimitAmount() {
        return limitAmount;
    }

    public void setLimitAmount(BigDecimal limitAmount) {
        this.limitAmount = limitAmount;
    }

    public String getAllowedBrands() {
        return allowedBrands;
    }

    public void setAllowedBrands(String allowedBrands) {
        this.allowedBrands = allowedBrands;
    }

    public String getAllowedCategories() {
        return allowedCategories;
    }

    public void setAllowedCategories(String allowedCategories) {
        this.allowedCategories = allowedCategories;
    }

    public LocalDateTime getExpiryDate() {
        return expiryDate;
    }

    public void setExpiryDate(LocalDateTime expiryDate) {
        this.expiryDate = expiryDate;
    }
}
