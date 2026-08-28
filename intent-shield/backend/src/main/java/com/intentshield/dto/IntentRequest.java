package com.intentshield.dto;

public class IntentRequest {
    private String rawText;

    public IntentRequest() {}

    public IntentRequest(String rawText) {
        this.rawText = rawText;
    }

    public String getRawText() {
        return rawText;
    }

    public void setRawText(String rawText) {
        this.rawText = rawText;
    }
}
