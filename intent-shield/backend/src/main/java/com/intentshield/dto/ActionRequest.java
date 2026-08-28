package com.intentshield.dto;

import java.math.BigDecimal;

public class ActionRequest {
    private String description;
    private BigDecimal amount;
    private String category;
    private String brand;

    public ActionRequest() {}

    public ActionRequest(String description, BigDecimal amount, String category, String brand) {
        this.description = description;
        this.amount = amount;
        this.category = category;
        this.brand = brand;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getBrand() {
        return brand;
    }

    public void setBrand(String brand) {
        this.brand = brand;
    }
}
