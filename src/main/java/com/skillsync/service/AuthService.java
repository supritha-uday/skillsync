package com.skillsync.service;

import com.skillsync.dto.*;
import com.skillsync.model.*;
import com.skillsync.repository.*;
import com.skillsync.security.JwtUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

/**
 * AuthService implemented to match AuthController usage.
 *
 * NOTE: Replace TODO blocks with your actual logic where indicated.
 */
@Service
public class AuthService {
    private static final Logger log = LoggerFactory.getLogger(AuthService.class);

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final EmailVerificationTokenRepository emailVerificationTokenRepository;
    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final JwtUtil jwtUtil;
    private final MailService mailService;
    private final PasswordEncoder passwordEncoder;
    private final AuditService auditService;

    public AuthService(UserRepository userRepository,
                       RefreshTokenRepository refreshTokenRepository,
                       EmailVerificationTokenRepository emailVerificationTokenRepository,
                       PasswordResetTokenRepository passwordResetTokenRepository,
                       JwtUtil jwtUtil,
                       MailService mailService,
                       PasswordEncoder passwordEncoder,
                       AuditService auditService) {
        this.userRepository = userRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.emailVerificationTokenRepository = emailVerificationTokenRepository;
        this.passwordResetTokenRepository = passwordResetTokenRepository;
        this.jwtUtil = jwtUtil;
        this.mailService = mailService;
        this.passwordEncoder = passwordEncoder;
        this.auditService = auditService;
    }

    /**
     * Signup a user and send verification email.
     * Controller calls this and ignores return value, so we make it void.
     */
    @Transactional
    public void signup(SignupRequest req, String baseUrl) {
        if (req == null) {
            throw new IllegalArgumentException("signup request is required");
        }
        if (userRepository.existsByEmail(req.getEmail())) {
            throw new RuntimeException("email exists");
        }

        User user = new User();
        user.setName(req.getName());
        user.setEmail(req.getEmail());
        user.setPassword(passwordEncoder.encode(req.getPassword()));
        user.setEnabled(false);
        userRepository.save(user);

        // create email verification token
        String token = UUID.randomUUID().toString();
        EmailVerificationToken evt = new EmailVerificationToken();
        evt.setToken(token);
        evt.setUser(user);
        evt.setExpiresAt(Instant.now().plusSeconds(60 * 60 * 24)); // 24h
        evt.setUsed(false);
        emailVerificationTokenRepository.save(evt);

        String link = baseUrl + "/auth/verify?token=" + token;
        mailService.sendHtml(user.getEmail(), "Verify your email", "<p>Verify: <a href=\"" + link + "\">" + link + "</a></p>");

        log.info("Signup created for email={}, verification token id={}", user.getEmail(), evt.getId());
    }

    /**
     * Called by controller: verifyEmailToken
     * Throws TokenNotFoundException or TokenExpiredException for controller to handle.
     */
    @Transactional
    public void verifyEmailToken(String token) throws TokenNotFoundException, TokenExpiredException {
        if (token == null || token.isBlank()) {
            throw new TokenNotFoundException("token is missing");
        }

        EmailVerificationToken evt = emailVerificationTokenRepository.findByToken(token)
                .orElseThrow(() -> new TokenNotFoundException("token not found"));

        if (evt.isUsed()) {
            throw new TokenExpiredException("token already used");
        }
        if (evt.getExpiresAt() != null && evt.getExpiresAt().isBefore(Instant.now())) {
            throw new TokenExpiredException("token expired");
        }

        User u = evt.getUser();
        u.setEnabled(true);
        evt.setUsed(true);

        userRepository.save(u);
        emailVerificationTokenRepository.save(evt);

        log.info("Email verified for userId={}", u.getId());
    }

    /**
     * Request password reset - keep existing behavior.
     */
    @Transactional
    public void requestPasswordReset(String email, String baseUrl) {
        Optional<User> optUser = userRepository.findOptionalByEmail(email);
        optUser.ifPresent(user -> {
            String token = UUID.randomUUID().toString();
            PasswordResetToken prt = new PasswordResetToken();
            prt.setToken(token);
            prt.setUser(user);
            prt.setExpiresAt(Instant.now().plusSeconds(60 * 60)); // 1 hour
            prt.setUsed(false);
            passwordResetTokenRepository.save(prt);
            String link = baseUrl + "/auth/reset-password?token=" + token;
            mailService.sendHtml(user.getEmail(), "Reset your password", "<p>Reset: <a href=\"" + link + "\">" + link + "</a></p>");
            log.info("Password reset requested for userId={}", user.getId());
        });
    }

    /**
     * Reset password using token.
     */
    @Transactional
    public void resetPassword(String token, String newPassword) {
        PasswordResetToken prt = passwordResetTokenRepository.findByToken(token)
                .orElseThrow(() -> new RuntimeException("invalid token"));
        if (prt.isUsed() || prt.getExpiresAt().isBefore(Instant.now())) {
            throw new RuntimeException("invalid or expired token");
        }
        User user = prt.getUser();
        user.setPassword(passwordEncoder.encode(newPassword));
        prt.setUsed(true);
        passwordResetTokenRepository.save(prt);

        // Revoke existing refresh tokens for security
        refreshTokenRepository.findByUserId(user.getId()).forEach(rt -> {
            rt.setRevoked(true);
            refreshTokenRepository.save(rt);
        });

        userRepository.save(user);
        log.info("Password reset for userId={}", user.getId());
    }

    /**
     * Controller expects login(LoginRequest) -> LoginResponse
     */
    @Transactional
    public LoginResponse login(LoginRequest req) {
        if (req == null || req.getEmail() == null) {
            throw new RuntimeException("invalid credentials");
        }

        // Find user by email
        User user = userRepository.findOptionalByEmail(req.getEmail())
                .orElseThrow(() -> new RuntimeException("user not found"));

        // check password
        if (!passwordEncoder.matches(req.getPassword(), user.getPassword())) {
            throw new RuntimeException("invalid credentials");
        }

        if (!user.isEnabled()) {
            throw new RuntimeException("email not verified");
        }

        // generate tokens
        String accessToken = jwtUtil.generateAccessToken(user.getEmail(), java.util.Map.of("name", user.getName()));
        String refreshTokenStr = jwtUtil.generateRefreshToken(user.getEmail());

        // persist refresh token
        RefreshToken rt = new RefreshToken();
        rt.setToken(refreshTokenStr);
        rt.setUser(user);
        rt.setIssuedAt(Instant.now());
        rt.setExpiryDate(Instant.now().plusSeconds(jwtUtil.getRefreshTokenExpiryDays() * 24L * 3600L));
        rt.setRevoked(false);
        refreshTokenRepository.save(rt);
        log.info("Issued refresh token for userId={} refreshId={}", user.getId(), rt.getId());

        // return LoginResponse (assumes a constructor LoginResponse(access, refresh))
        return new LoginResponse(accessToken, refreshTokenStr);
    }

    /**
     * Controller expects refresh(String) -> LoginResponse
     * We'll validate and rotate refresh token and issue a new access token and new refresh token.
     */
    @Transactional
    public LoginResponse refresh(String oldRefreshToken) {
        if (oldRefreshToken == null || oldRefreshToken.isBlank()) {
            throw new RuntimeException("refresh token required");
        }

        RefreshToken old = refreshTokenRepository.findByToken(oldRefreshToken)
                .orElseThrow(() -> new RuntimeException("invalid refresh token"));

        if (old.isRevoked() || old.getExpiryDate() == null || old.getExpiryDate().isBefore(Instant.now())) {
            // best practice: delete/mark old
            refreshTokenRepository.delete(old);
            throw new RuntimeException("invalid refresh token");
        }

        // create rotated refresh token
        String newToken = jwtUtil.generateRefreshToken(old.getUser().getEmail());
        RefreshToken created = new RefreshToken();
        created.setToken(newToken);
        created.setUser(old.getUser());
        created.setIssuedAt(Instant.now());
        created.setExpiryDate(Instant.now().plusSeconds(jwtUtil.getRefreshTokenExpiryDays() * 24L * 3600L));
        created.setRevoked(false);
        refreshTokenRepository.save(created);

        // mark old revoked, set replacedBy for auditability
        old.setRevoked(true);
        old.setReplacedBy(newToken);
        refreshTokenRepository.save(old);

        log.info("Rotated refresh token: oldId={} newId={} userId={}", old.getId(), created.getId(), old.getUser().getId());

        // issue new access token
        String accessToken = jwtUtil.generateAccessToken(old.getUser().getEmail(), java.util.Map.of("name", old.getUser().getName()));

        return new LoginResponse(accessToken, newToken);
    }

    /**
     * Logout - revoke/delete refresh token
     */
    @Transactional
    public void logout(String refreshToken) {
        if (refreshToken == null || refreshToken.isBlank()) {
            return;
        }
        refreshTokenRepository.findByToken(refreshToken).ifPresent(rt -> {
            refreshTokenRepository.delete(rt);
            log.info("Logout: refresh token deleted id={}", rt.getId());
        });
    }

    /* -------------------------------
       Exceptions expected by controller
       ------------------------------- */

    public static class TokenNotFoundException extends Exception {
        public TokenNotFoundException() { super(); }
        public TokenNotFoundException(String message) { super(message); }
        public TokenNotFoundException(String message, Throwable cause) { super(message, cause); }
    }

    public static class TokenExpiredException extends Exception {
        public TokenExpiredException() { super(); }
        public TokenExpiredException(String message) { super(message); }
        public TokenExpiredException(String message, Throwable cause) { super(message, cause); }
    }
}
