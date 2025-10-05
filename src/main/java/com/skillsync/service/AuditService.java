package com.skillsync.service;

import com.skillsync.model.AuditLog;
import com.skillsync.repository.AuditLogRepository;
import org.springframework.stereotype.Service;

import java.time.Instant;

@Service
public class AuditService {
    private final AuditLogRepository repo;

    public AuditService(AuditLogRepository repo) {
        this.repo = repo;
    }

    /**
     * Primary record method (includes ip).
     */
    public void record(Long actorId, Long userId, String action, String details, String ip) {
        AuditLog a = new AuditLog();
        a.setActorId(actorId);
        a.setUserId(userId);
        a.setAction(action);
        a.setDetails(details);
        a.setIp(ip);
        a.setPerformedAt(Instant.now());
        repo.save(a);
    }

    /**
     * Backwards-compatible: older callers with 4 args (no ip).
     */
    public void record(Long actorId, Long userId, String action, String details) {
        record(actorId, userId, action, details, null);
    }

    /**
     * Convenience method specifically for role change events (with IP).
     */
    public void logRoleChange(Long actorId, Long userId, String oldRoles, String newRoles, String ip) {
        String details = "from=" + (oldRoles == null ? "" : oldRoles) +
                ";to=" + (newRoles == null ? "" : newRoles);
        record(actorId, userId, "ROLE_CHANGE", details, ip);
    }

    /**
     * Backwards-compatible convenience method (no ip).
     */
    public void logRoleChange(Long actorId, Long userId, String oldRoles, String newRoles) {
        logRoleChange(actorId, userId, oldRoles, newRoles, null);
    }
}
