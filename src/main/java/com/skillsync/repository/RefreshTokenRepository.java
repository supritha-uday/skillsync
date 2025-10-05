package com.skillsync.repository;

import com.skillsync.model.RefreshToken;
import com.skillsync.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Repository
public interface RefreshTokenRepository extends JpaRepository<RefreshToken, Long> {
    Optional<RefreshToken> findByToken(String token);
    int deleteByUser(User user); // existing
    List<RefreshToken> findByUserId(Long userId);
    List<RefreshToken> findByExpiryDateBefore(Instant cutoff);
    void deleteByRevokedIsTrueAndExpiryDateBefore(Instant cutoff);

    @Modifying
    @Query("DELETE FROM RefreshToken rt WHERE rt.expiryDate < :cutoff")
    int deleteByExpiryDateBefore(@Param("cutoff") Instant cutoff);

    // Optionally, if you prefer method name parsing and if Spring data supports it for delete,
    // you can also define: int deleteByExpiryDateBefore(Instant cutoff);
    // but adding @Modifying @Query is explicit and reliable.

}
