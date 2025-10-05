package com.skillsync.controller;

import com.skillsync.dto.RolesChangeRequest;
import com.skillsync.model.User;
import com.skillsync.repository.UserRepository;
import com.skillsync.service.RoleService;
import com.skillsync.service.AuditService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.access.prepost.PreAuthorize;

import jakarta.servlet.http.HttpServletRequest;
import java.util.Map;
import java.util.HashSet;

@RestController
@RequestMapping("/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {
    private static final Logger log = LoggerFactory.getLogger(AdminController.class);

    private final RoleService roleService;
    private final AuditService auditService;
    private final UserRepository userRepository;

    public AdminController(RoleService roleService,
                           AuditService auditService,
                           UserRepository userRepository) {
        this.roleService = roleService;
        this.auditService = auditService;
        this.userRepository = userRepository;
    }

    @PostMapping("/users/{id}/roles")
    public ResponseEntity<?> changeRoles(@PathVariable("id") Long userId,
                                         @RequestBody RolesChangeRequest req,
                                         HttpServletRequest request) {

        // Resolve actor id from current authentication (do NOT trust actorId from client)
        String actorEmail = null;
        try {
            var auth = org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
            if (auth != null && auth.isAuthenticated()) actorEmail = auth.getName();
        } catch (Exception ignore) {}

        Long actorId = null;
        if (actorEmail != null) {
            actorId = userRepository.findByEmail(actorEmail).map(User::getId).orElse(null);
        }

        // Capture client IP (X-Forwarded-For preferred)
        String ip = request.getHeader("X-Forwarded-For");
        if (ip == null || ip.isBlank()) ip = request.getRemoteAddr();

        // Let method security / exceptions bubble up so the GlobalExceptionHandler handles them.
        roleService.changeUserRoles(actorId, userId, new HashSet<>(req.getRoles()), ip);

        return ResponseEntity.ok(Map.of("message", "roles_updated"));
    }
}
