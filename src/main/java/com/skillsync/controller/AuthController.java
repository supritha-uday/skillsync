package com.skillsync.controller;

import com.skillsync.dto.LoginRequest;
import com.skillsync.dto.LoginResponse;
import com.skillsync.dto.RefreshRequest;
import com.skillsync.dto.SignupRequest;
import com.skillsync.service.AuthService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
// spring imports
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * AuthController - handles signup/login/refresh/logout and email verification.
 * Make sure this file is in package `com.skillsync.controller` so component scanning picks it up.
 */
@RestController
@RequestMapping("/auth")
public class AuthController {

    private static final Logger log = LoggerFactory.getLogger(AuthController.class);

    @Autowired
    private AuthService authService;

    @PostMapping("/signup")
    public ResponseEntity<?> signup(@RequestBody SignupRequest req,
                                    @RequestParam(value = "baseUrl", required = false) String baseUrl) {
        if (baseUrl == null || baseUrl.isBlank()) {
            baseUrl = "http://localhost:8081"; // default for local dev
        }
        try {
            authService.signup(req, baseUrl);
            return ResponseEntity.ok(Map.of("message", "user created, verification email sent"));
        } catch (Exception ex) {
            log.error("Error in signup", ex);
            return ResponseEntity.status(500).body(Map.of("error", "internal_error", "message", ex.getMessage()));
        }
    }

    @GetMapping("/verify")
    public ResponseEntity<?> verifyEmail(@RequestParam("token") String token) {
        try {
            authService.verifyEmailToken(token);
            return ResponseEntity.ok(Map.of("message", "email verified successfully"));
        } catch (AuthService.TokenNotFoundException ex) {
            return ResponseEntity.status(404).body(Map.of("error", "token_not_found", "message", ex.getMessage()));
        } catch (AuthService.TokenExpiredException ex) {
            return ResponseEntity.status(400).body(Map.of("error", "token_expired", "message", ex.getMessage()));
        } catch (Exception ex) {
            log.error("Error verifying email token", ex);
            return ResponseEntity.status(500).body(Map.of("error", "internal_error", "message", ex.getMessage()));
        }
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody LoginRequest req) {
        try {
            LoginResponse resp = authService.login(req);
            return ResponseEntity.ok(resp);
        } catch (Exception ex) {
            log.warn("Login failed for {}", req.getEmail(), ex);
            return ResponseEntity.status(401).body(Map.of("error", "invalid_credentials"));
        }
    }

    @PostMapping("/refresh")
    public ResponseEntity<?> refresh(@RequestBody RefreshRequest req) {
        try {
            return ResponseEntity.ok(authService.refresh(req.getRefreshToken()));
        } catch (Exception ex) {
            log.warn("Refresh failed", ex);
            return ResponseEntity.status(401).body(Map.of("error", "invalid_refresh_token"));
        }
    }

    @PostMapping("/logout")
    public ResponseEntity<?> logout(@RequestBody RefreshRequest req) {
        try {
            authService.logout(req.getRefreshToken());
            return ResponseEntity.ok(Map.of("message", "logged out"));
        } catch (Exception ex) {
            log.warn("Logout failure", ex);
            return ResponseEntity.status(500).body(Map.of("error", "internal_error"));
        }
    }
}
