package com.skillsync.web;

import com.skillsync.service.AuditService;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;

import java.util.Map;

@ControllerAdvice
public class WebRestExceptionHandler {
    private static final Logger log = LoggerFactory.getLogger(WebRestExceptionHandler.class);
    private final AuditService auditService;

    public WebRestExceptionHandler(AuditService auditService) {
        this.auditService = auditService;
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<?> handleAccessDenied(AccessDeniedException ex, HttpServletRequest req,
                                                jakarta.servlet.http.HttpServletRequest request) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String principal = (auth == null) ? "anonymous" : String.valueOf(auth.getName());
        String authorities = (auth == null || auth.getAuthorities() == null) ? "none" : auth.getAuthorities().toString();
        String ip = req.getHeader("X-Forwarded-For");
        if (ip == null || ip.isBlank()) ip = req.getRemoteAddr();

        log.warn("ACCESS_DENIED principal={} authorities={} ip={} path={} message={}",
                principal, authorities, ip, req.getRequestURI(), ex.getMessage());

        // record to audit_log (actorId null because we don't have numeric id here)
        String details = "principal=" + principal + ";authorities=" + authorities + ";path=" + req.getRequestURI();
        auditService.record(null, null, "ACCESS_DENIED", details, ip);

        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(Map.of("error", "access_denied", "message", "You do not have permission to perform this action."));
    }
}
