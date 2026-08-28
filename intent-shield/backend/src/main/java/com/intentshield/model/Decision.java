package com.intentshield.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "decisions")
public class Decision {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "action_id", nullable = false)
    private AgentAction action;

    @Column(nullable = false)
    private String status;

    @Column(name = "risk_score", nullable = false)
    private double riskScore;

    @Column(columnDefinition = "TEXT")
    private String critique;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    public Decision() {
        this.createdAt = LocalDateTime.now();
    }

    public Decision(AgentAction action, String status, double riskScore, String critique) {
        this.action = action;
        this.status = status;
        this.riskScore = riskScore;
        this.critique = critique;
        this.createdAt = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public AgentAction getAction() {
        return action;
    }

    public void setAction(AgentAction action) {
        this.action = action;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public double getRiskScore() {
        return riskScore;
    }

    public void setRiskScore(double riskScore) {
        this.riskScore = riskScore;
    }

    public String getCritique() {
        return critique;
    }

    public void setCritique(String critique) {
        this.critique = critique;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
