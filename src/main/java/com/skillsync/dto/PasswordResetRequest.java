package com.skillsync.dto;

public class PasswordResetRequest {
    private String email;
    private String baseUrl; // optional, e.g. http://localhost:8081

    public PasswordResetRequest() { }

    public PasswordResetRequest(String email, String baseUrl) {
        this.email = email;
        this.baseUrl = baseUrl;
    }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getBaseUrl() { return baseUrl; }
    public void setBaseUrl(String baseUrl) { this.baseUrl = baseUrl; }
}
