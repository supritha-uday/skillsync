package com.skillsync.web;

import com.skillsync.service.AuditService;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authorization.AuthorizationDeniedException;
import org.springframework.security.access.AuthorizationServiceException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.http.HttpStatus;

import java.util.Map;
import java.util.Objects;

@ControllerAdvice
public class GlobalExceptionHandler {
    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);
    private final AuditService auditService;

    public GlobalExceptionHandler(AuditService auditService) {
        this.auditService = auditService;
    }

    /**
     * AccessDeniedException from Spring Security (user is authenticated but lacks permission).
     * Record an audit event and return 403 with JSON body.
     */
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<?> handleAccessDenied(AccessDeniedException ex, HttpServletRequest req) {
        String principal = (req.getUserPrincipal() != null) ? req.getUserPrincipal().getName() : "anonymous";
        String action = req.getMethod() + " " + req.getRequestURI();
        String details = "access_denied; reason=" + ex.getMessage();

        log.warn("Access denied: principal={} action={} ip={} message={}",
                principal, action, req.getRemoteAddr(), ex.getMessage());

        // actorId unknown here (leave null); include principal in details so AuditService can store it
        try {
            auditService.record(null, null, "ACCESS_DENIED",
                    "principal=" + principal + ";action=" + action + ";ip=" + req.getRemoteAddr() + ";" + details);
        } catch (Exception auditEx) {
            // Audit should never break response; just log if audit recording fails
            log.error("Failed to record audit for ACCESS_DENIED: {}", auditEx.getMessage(), auditEx);
        }

        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(Map.of("error", "access_denied", "message", "You do not have permission to perform this action"));
    }

    /**
     * AuthorizationDeniedException / AuthorizationServiceException (programmatic authorization failures)
     */
    @ExceptionHandler({ AuthorizationDeniedException.class, AuthorizationServiceException.class })
    public ResponseEntity<?> handleAuthDenied(Exception ex, HttpServletRequest req) {
        log.warn("Authorization denied: path={} message={}", req.getRequestURI(), ex.getMessage());
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(Map.of("error", "forbidden", "message", Objects.toString(ex.getMessage(), "forbidden")));
    }

    /**
     * Bad request (validation / illegal argument)
     */
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<?> handleBadRequest(IllegalArgumentException ex, HttpServletRequest req) {
        log.info("Bad request: path={} message={}", req.getRequestURI(), ex.getMessage());
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(Map.of("error", "bad_request", "message", Objects.toString(ex.getMessage(), "invalid request")));
    }

    /**
     * Conflict (illegal state)
     */
    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<?> handleConflict(IllegalStateException ex, HttpServletRequest req) {
        log.info("Conflict: path={} message={}", req.getRequestURI(), ex.getMessage());
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(Map.of("error", "conflict", "message", Objects.toString(ex.getMessage(), "conflict occurred")));
    }

    /**
     * Fallback handler for any other exceptions.
     * Keeps response user-friendly while logging full trace server-side.
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<?> handleOther(Exception ex, HttpServletRequest req) {
        log.error("Unhandled exception at path={}: {}", req.getRequestURI(), ex.getMessage(), ex);
        // Don't leak internal details to clients; return message + error code
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(Map.of("error", "server_error", "message", "internal server error"));
    }
}
