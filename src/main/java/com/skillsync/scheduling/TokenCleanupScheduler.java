package com.skillsync.scheduling;

import com.skillsync.repository.EmailVerificationTokenRepository;
import com.skillsync.repository.PasswordResetTokenRepository;
import com.skillsync.repository.RefreshTokenRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Component
public class TokenCleanupScheduler {

    private static final Logger log = LoggerFactory.getLogger(TokenCleanupScheduler.class);

    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final EmailVerificationTokenRepository emailVerificationTokenRepository;

    public TokenCleanupScheduler(RefreshTokenRepository refreshTokenRepository,
                                 PasswordResetTokenRepository passwordResetTokenRepository,
                                 EmailVerificationTokenRepository emailVerificationTokenRepository) {
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordResetTokenRepository = passwordResetTokenRepository;
        this.emailVerificationTokenRepository = emailVerificationTokenRepository;
    }

    /**
     * Use fixedDelayString with a numeric string property (no inline comments).
     * Default is 3600000 ms (1 hour).
     */
    @Scheduled(fixedDelayString = "${app.token.cleanup.delay-ms:3600000}")
    @Transactional
    public void cleanup() {
        Instant cutoff = Instant.now();
        int refreshDeleted = 0;
        int prtDeleted = 0;
        int evtDeleted = 0;

        try { refreshDeleted = refreshTokenRepository.deleteByExpiryDateBefore(cutoff); }
        catch (Exception ex) { log.error("Refresh token cleanup failed", ex); }

        try { prtDeleted = passwordResetTokenRepository.deleteExpiredOrUsed(cutoff); }
        catch (Exception ex) { log.error("Password reset token cleanup failed", ex); }

        try { evtDeleted = emailVerificationTokenRepository.deleteExpiredOrUsed(cutoff); }
        catch (Exception ex) { log.error("Email verification token cleanup failed", ex); }

        log.info("Token cleanup @ {} -> refresh: {} | reset: {} | verify: {}",
                cutoff, refreshDeleted, prtDeleted, evtDeleted);
    }
}
