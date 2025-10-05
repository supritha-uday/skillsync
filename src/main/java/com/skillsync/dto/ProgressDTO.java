package com.skillsync.dto;

import com.skillsync.model.ProgressStatus;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * ProgressDTO used by service/tests/controllers.
 *
 * IMPORTANT: This class includes a constructor matching the JPQL projection used
 * in ProgressRepository.findProgressDTOsByUserId(...).
 *
 * Constructor signature:
 *   ProgressDTO(Long id, Long userId, String userName, Long activityId, String activityTitle,
 *               ProgressStatus status, String remarks, Integer score,
 *               LocalDate scheduledAt, LocalDateTime startedAt, LocalDateTime completedAt, LocalDateTime updatedAt)
 */
public class ProgressDTO {

    private Long id;
    private Long userId;
    private Long activityId;

    // fields expected by controller tests / UI
    private String userName;
    private String activityTitle;

    private String remarks;
    private Integer score;
    private Integer percent;
    private ProgressStatus status;
    private LocalDateTime startedAt;
    private LocalDateTime completedAt;
    private LocalDate scheduledAt;       // date part of activity scheduled
    private LocalDateTime updatedAt;
    private Integer durationMinutes;

    // human readable duration and streak info
    private String duration;   // e.g. "25m" or "1h 5m"
    private Integer streak;    // e.g. current streak count

    public ProgressDTO() {}

    /**
     * Constructor used by JPQL projection in ProgressRepository.findProgressDTOsByUserId
     * Order must exactly match JPQL select new (...) argument order.
     */
    public ProgressDTO(Long id,
                       Long userId,
                       String userName,
                       Long activityId,
                       String activityTitle,
                       ProgressStatus status,
                       String remarks,
                       Integer score,
                       LocalDate scheduledAt,
                       LocalDateTime startedAt,
                       LocalDateTime completedAt,
                       LocalDateTime updatedAt) {
        this.id = id;
        this.userId = userId;
        this.userName = userName;
        this.activityId = activityId;
        this.activityTitle = activityTitle;
        this.status = status;
        this.remarks = remarks;
        this.score = score;
        this.scheduledAt = scheduledAt;
        this.startedAt = startedAt;
        this.completedAt = completedAt;
        this.updatedAt = updatedAt;
    }

    // --- id / refs ---
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }

    public Long getActivityId() { return activityId; }
    public void setActivityId(Long activityId) { this.activityId = activityId; }

    // --- names/titles ---
    public String getUserName() { return userName; }
    public void setUserName(String userName) { this.userName = userName; }

    public String getActivityTitle() { return activityTitle; }
    public void setActivityTitle(String activityTitle) { this.activityTitle = activityTitle; }

    // --- core fields ---
    public String getRemarks() { return remarks; }
    public void setRemarks(String remarks) { this.remarks = remarks; }

    public Integer getScore() { return score; }
    public void setScore(Integer score) { this.score = score; }

    public Integer getPercent() { return percent; }
    public void setPercent(Integer percent) { this.percent = percent; }

    public ProgressStatus getStatus() { return status; }
    public void setStatus(ProgressStatus status) { this.status = status; }

    public LocalDateTime getStartedAt() { return startedAt; }
    public void setStartedAt(LocalDateTime startedAt) { this.startedAt = startedAt; }

    public LocalDateTime getCompletedAt() { return completedAt; }
    public void setCompletedAt(LocalDateTime completedAt) { this.completedAt = completedAt; }

    public LocalDate getScheduledAt() { return scheduledAt; }
    public void setScheduledAt(LocalDate scheduledAt) { this.scheduledAt = scheduledAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }

    public Integer getDurationMinutes() { return durationMinutes; }
    public void setDurationMinutes(Integer durationMinutes) { this.durationMinutes = durationMinutes; }

    // --- human-friendly extras ---
    public String getDuration() { return duration; }
    public void setDuration(String duration) { this.duration = duration; }

    public Integer getStreak() { return streak; }
    public void setStreak(Integer streak) { this.streak = streak; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;

        ProgressDTO that = (ProgressDTO) o;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() { return Objects.hash(id); }

    @Override
    public String toString() {
        return "ProgressDTO{" +
                "id=" + id +
                ", userId=" + userId +
                ", activityId=" + activityId +
                ", userName='" + userName + '\'' +
                ", activityTitle='" + activityTitle + '\'' +
                ", status=" + status +
                ", percent=" + percent +
                ", duration=" + duration +
                ", streak=" + streak +
                '}';
    }
}
