package com.intentshield.dto;

public class OverrideRequest {
    private Long decisionId;
    private String status; // APPROVED, REJECTED
    private String notes;

    public OverrideRequest() {}

    public OverrideRequest(Long decisionId, String status, String notes) {
        this.decisionId = decisionId;
        this.status = status;
        this.notes = notes;
    }

    public Long getDecisionId() {
        return decisionId;
    }

    public void setDecisionId(Long decisionId) {
        this.decisionId = decisionId;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }
}
