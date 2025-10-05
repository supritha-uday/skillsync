package com.skillsync.repository;

import com.skillsync.dto.ProgressDTO;
import com.skillsync.model.Progress;
import com.skillsync.model.ProgressStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface ProgressRepository extends JpaRepository<Progress, Long> {

    List<Progress> findByUserId(Long userId);

    Optional<Progress> findByUserIdAndActivityId(Long userId, Long activityId);

    List<Progress> findByUserIdAndStatusInAndScheduledAtBefore(Long userId, Collection<ProgressStatus> statuses, LocalDate beforeDate);

    List<Progress> findByUserIdOrderByScheduledAtDesc(Long userId);

    boolean existsByUserIdAndActivityIdAndStatusAndScheduledAt(Long userId, Long activityId, ProgressStatus status, LocalDate scheduledAt);

    // JPQL projections returning ProgressDTO (optional)
    @Query("SELECT new com.skillsync.dto.ProgressDTO(" +
            "p.id, p.user.id, p.user.name, p.activity.id, p.activity.title, p.status, p.remarks, p.score, " +
            "p.scheduledAt, p.startedAt, p.completedAt, p.updatedAt) " +
            "FROM Progress p " +
            "WHERE p.user.id = :userId")
    Page<ProgressDTO> findProgressDTOsByUserId(@Param("userId") Long userId, Pageable pageable);

    // helper that checks completed within day range (used by computeStreakOnDate via existsCompletedOnDate)
    @Query("SELECT CASE WHEN COUNT(p) > 0 THEN true ELSE false END " +
            "FROM Progress p " +
            "WHERE p.user.id = :userId " +
            "  AND p.activity.id = :activityId " +
            "  AND p.status = com.skillsync.model.ProgressStatus.COMPLETED " +
            "  AND p.completedAt >= :start " +
            "  AND p.completedAt < :end")
    boolean existsCompletedOnDate(@Param("userId") Long userId,
                                  @Param("activityId") Long activityId,
                                  @Param("start") LocalDateTime start,
                                  @Param("end") LocalDateTime end);
}
