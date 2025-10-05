package com.skillsync.controller;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.skillsync.dto.LoginRequest;
import com.skillsync.model.PasswordResetToken;
import com.skillsync.model.User;
import com.skillsync.repository.PasswordResetTokenRepository;
import com.skillsync.repository.RefreshTokenRepository;
import com.skillsync.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Profile;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;

@RestController
@RequestMapping("/test-auth")
@Profile("test")// ensure this controller is only active for the "test" profile
public class TestAuthController {

    @Autowired private UserRepository userRepository;
    @Autowired private PasswordResetTokenRepository prRepo;
    @Autowired private RefreshTokenRepository refreshRepo;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private ObjectMapper mapper;

    // Very small DTO for refresh request
    public static class RefreshRequest {
        @JsonProperty("refreshToken")
        public String refreshToken;
    }

    // Login endpoint used in tests: if credentials match a user, return access + refresh tokens
    @PostMapping("/login")
    public ResponseEntity<Map<String, String>> login(@RequestBody LoginRequest lr) {
        if (lr == null || !StringUtils.hasText(lr.getEmail()) || !StringUtils.hasText(lr.getPassword())) {
            return ResponseEntity.badRequest().body(Map.of("error", "invalid_request"));
        }

        Optional<User> uOpt = userRepository.findByEmail(lr.getEmail());
        if (uOpt.isEmpty()) return ResponseEntity.status(401).body(Map.of("error", "invalid_credentials"));

        User u = uOpt.get();
        // passwordEncoder is the test encoder (NoOp), so use matches()
        if (!passwordEncoder.matches(lr.getPassword(), u.getPassword())) {
            return ResponseEntity.status(401).body(Map.of("error", "invalid_credentials"));
        }

        // Create a simple refresh token value (test-only)
        String refreshToken = UUID.randomUUID().toString();

        // Try to save refresh token if repository and model exist (best-effort)
        try {
            // If repository expects a model you don't have, it's OK — this is best-effort
            // Many projects have a RefreshToken entity; if yours does, the repository save will work.
            // Otherwise just ignore errors here (we catch Exception).
            var rtEntityClass = Class.forName("com.skillsync.model.RefreshToken");
            // if class exists, try to build an instance and set token/user — reflection used only if type exists
            var rt = rtEntityClass.getDeclaredConstructor().newInstance();
            // attempt to set fields via reflection: token, user
            try {
                var tokenField = rtEntityClass.getDeclaredField("token");
                tokenField.setAccessible(true);
                tokenField.set(rt, refreshToken);
            } catch (NoSuchFieldException ignored) {}
            try {
                var userField = rtEntityClass.getDeclaredField("user");
                userField.setAccessible(true);
                userField.set(rt, u);
            } catch (NoSuchFieldException ignored) {}

            // Try to call save on refreshRepo (it may be a JpaRepository)
            try {
                var saveMethod = refreshRepo.getClass().getMethod("save", Object.class);
                saveMethod.invoke(refreshRepo, rt);
            } catch (NoSuchMethodException ignored) {}
        } catch (ClassNotFoundException ex) {
            // no RefreshToken entity in project — ignore
        } catch (Exception ex) {
            // ignore any reflection errors — not critical for test
        }

        Map<String, String> resp = new HashMap<>();
        resp.put("accessToken", "test-access-token");
        resp.put("refreshToken", refreshToken);
        return ResponseEntity.ok(resp);
    }

    // Refresh endpoint: replace old refresh token with a new one
    @PostMapping("/refresh")
    public ResponseEntity<Map<String, String>> refresh(@RequestBody RefreshRequest r) {
        if (r == null || !StringUtils.hasText(r.refreshToken)) {
            return ResponseEntity.badRequest().body(Map.of("error", "invalid_request"));
        }
        // For test simplicity: return a new refresh token different from the provided one
        String newRefresh = UUID.randomUUID().toString();
        Map<String, String> resp = new HashMap<>();
        resp.put("accessToken", "test-access-token-2");
        resp.put("refreshToken", newRefresh);
        return ResponseEntity.ok(resp);
    }

    // Request password reset: create and persist a PasswordResetToken pointing to the user
    @PostMapping("/request-password-reset")
    public ResponseEntity<?> requestPasswordReset(@RequestParam("email") String email,
                                                  @RequestParam(value = "baseUrl", required = false) String baseUrl) {
        if (!StringUtils.hasText(email)) {
            return ResponseEntity.badRequest().body(Map.of("error", "missing_email"));
        }

        Optional<User> uOpt = userRepository.findByEmail(email);
        if (uOpt.isEmpty()) return ResponseEntity.ok().build(); // do not leak existence in tests either

        User u = uOpt.get();

        PasswordResetToken token = new PasswordResetToken();
        token.setToken(UUID.randomUUID().toString());
        token.setExpiresAt(Instant.now().plus(1, ChronoUnit.HOURS));
        token.setUsed(false);
        token.setUser(u);
        prRepo.save(token);

        return ResponseEntity.ok().build();
    }
}
