package com.skillsync.controller;

import com.skillsync.repository.UserRepository;
import com.skillsync.service.RoleService;
import com.skillsync.scheduling.TokenCleanupScheduler;
import com.skillsync.security.JwtUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpServletRequest;
import java.util.Map;

/**
 * DebugController - lightweight debug/admin helpers.
 *
 * NOTE: keep debug endpoints out of production or guard them behind roles (see @PreAuthorize).
 */
@RestController
@RequestMapping("/debug")
public class DebugController {
    private static final Logger log = LoggerFactory.getLogger(DebugController.class);

    private final TokenCleanupScheduler cleanupScheduler;
    private final RoleService roleService;
    private final JwtUtil jwtUtil;
    private final UserRepository userRepository;

    public DebugController(TokenCleanupScheduler cleanupScheduler,
                           RoleService roleService,
                           JwtUtil jwtUtil,
                           UserRepository userRepository) {
        this.cleanupScheduler = cleanupScheduler;
        this.roleService = roleService;
        this.jwtUtil = jwtUtil;
        this.userRepository = userRepository;
    }

    @PostMapping("/run-cleanup")
    public ResponseEntity<?> runCleanup() {
        cleanupScheduler.cleanup();
        return ResponseEntity.ok(Map.of("message", "cleanup_run"));
    }

    @GetMapping("/debug/tokeninfo")
    public ResponseEntity<?> tokenInfo(@RequestParam String token) {
        try {
            String username = jwtUtil.getUsernameFromToken(token);
            boolean valid = jwtUtil.validateToken(token);
            return ResponseEntity.ok(Map.of("username", username, "valid", valid));
        } catch (Exception ex) {
            return ResponseEntity.badRequest().body(Map.of("error", ex.getMessage()));
        }
    }

    // Promote endpoint request DTO
    public static class PromoteRequest {
        public Long userId;
        public Long roleId;

        public PromoteRequest() {}

        public Long getUserId() { return userId; }
        public Long getRoleId() { return roleId; }
        public void setUserId(Long userId) { this.userId = userId; }
        public void setRoleId(Long roleId) { this.roleId = roleId; }
    }


    // PUT this into DebugController (or another dev-only controller)
    @GetMapping("/debug/whoami")
    public ResponseEntity<?> whoami() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null) {
            return ResponseEntity.ok(Map.of("isAuthenticated", false));
        }
        return ResponseEntity.ok(Map.of(
                "isAuthenticated", auth.isAuthenticated(),
                "name", auth.getName(),
                "authorities", auth.getAuthorities()
        ));
    }


    /**
     * Promote a user by assigning an existing role (roleId).
     * Uses new RoleService.assignRoleToUser(actorId, userId, roleId, ip)
     */
    @PostMapping("/promote")
    @PreAuthorize("hasRole('ADMIN')") // require ADMIN here; adjust if you want MANAGER able to call
    public ResponseEntity<?> promote(@RequestBody PromoteRequest req, HttpServletRequest request) {
        if (req == null || req.getUserId() == null || req.getRoleId() == null) {
            return ResponseEntity.badRequest().body(Map.of("error", "invalid_request", "message", "userId and roleId are required"));
        }

        try {
            // Resolve actor id from authentication (do not trust client-supplied actorId)
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            Long actorId = null;
            if (auth != null && auth.isAuthenticated() && auth.getName() != null) {
                actorId = userRepository.findByEmail(auth.getName()).map(u -> u.getId()).orElse(null);
            }

            // Resolve IP
            String ip = request.getHeader("X-Forwarded-For");
            if (ip == null || ip.isBlank()) ip = request.getRemoteAddr();

            // Call the new signature (actorId + ip)
            roleService.assignRoleToUser(actorId, req.getUserId(), req.getRoleId(), ip);

            return ResponseEntity.ok(Map.of("message", "role_assigned"));
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(Map.of("error", "invalid_request", "message", ex.getMessage()));
        } catch (Exception ex) {
            log.error("assign role failed", ex);
            return ResponseEntity.status(500).body(Map.of("error", "internal_error", "message", ex.getMessage()));
        }
    }
}
