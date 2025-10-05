package com.skillsync.repository;

import com.skillsync.model.EmailVerificationToken;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface EmailVerificationTokenRepository extends CrudRepository<EmailVerificationToken, Long> {

    Optional<EmailVerificationToken> findByToken(String token);

    List<EmailVerificationToken> findByUserId(Long userId);

    @Modifying
    @Query("DELETE FROM EmailVerificationToken e WHERE e.expiresAt < :cutoff OR e.used = true")
    int deleteExpiredOrUsed(@Param("cutoff") Instant cutoff);
}


