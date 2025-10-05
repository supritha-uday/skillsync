package com.skillsync.controller;

import com.skillsync.dto.PasswordResetRequest;
import com.skillsync.dto.ResetPasswordRequest;
import com.skillsync.service.AuthService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

@RestController
@RequestMapping("/auth")
public class PasswordController {
    private static final Logger log = LoggerFactory.getLogger(PasswordController.class);

    private final AuthService authService;

    @Autowired
    public PasswordController(AuthService authService) {
        this.authService = authService;
    }

    /**
     * Request a password reset. Body: { "email": "...", "baseUrl": "http://localhost:8081" }
     * baseUrl optional; will be used to build the reset link sent via email.
     */
    @PostMapping("/request-password-reset")
    public ResponseEntity<?> requestPasswordReset(@RequestBody PasswordResetRequest req) {
        try {
            String baseUrl = req.getBaseUrl();
            if (baseUrl == null || baseUrl.isBlank()) baseUrl = "http://localhost:8081";
            authService.requestPasswordReset(req.getEmail(), baseUrl);
            return ResponseEntity.ok(Map.of("message", "password_reset_requested"));
        } catch (Exception ex) {
            log.error("Error requesting password reset", ex);
            return ResponseEntity.status(500).body(Map.of("error", "internal_error", "message", ex.getMessage()));
        }
    }

    /**
     * Reset password. Body: { "token": "...", "newPassword": "NewP@ss123" }
     */
    @PostMapping("/reset-password")
    public ResponseEntity<?> resetPassword(@RequestBody ResetPasswordRequest req) {
        try {
            authService.resetPassword(req.getToken(), req.getNewPassword());
            return ResponseEntity.ok(Map.of("message", "password_reset_success"));
        } catch (Exception ex) {
            log.error("Error resetting password", ex);
            return ResponseEntity.status(400).body(Map.of("error", "invalid_token_or_request", "message", ex.getMessage()));
        }
    }
}
