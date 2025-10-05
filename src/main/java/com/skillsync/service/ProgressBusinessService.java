package com.skillsync.service;

import com.skillsync.dto.ProgressDTO;
import com.skillsync.exception.BusinessException;
import com.skillsync.model.Progress;
import com.skillsync.model.ProgressStatus;
import com.skillsync.repository.ProgressRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.*;
import java.util.ArrayList;
import java.util.List;

@Service
public class ProgressBusinessService {

    private final ProgressRepository repo;
    private final ProgressService progressService; // reuse DTO-returning service

    public ProgressBusinessService(ProgressRepository repo, ProgressService progressService) {
        this.repo = repo;
        this.progressService = progressService;
    }

    @Transactional
    public void applyMissed(Long userId, ZoneId zone) {
        LocalDate today = LocalDate.now(zone);
        List<Progress> overdue = repo.findByUserIdAndStatusInAndScheduledAtBefore(
                userId,
                List.of(ProgressStatus.NOT_STARTED, ProgressStatus.IN_PROGRESS),
                today
        );
        for (Progress p : overdue) {
            p.setStatus(ProgressStatus.MISSED);
            p.setUpdatedAt(LocalDateTime.now(zone));
        }
        if (!overdue.isEmpty()) repo.saveAll(overdue);
    }

    @Transactional(readOnly = true)
    public List<ProgressDTO> listForUser(Long userId, ZoneId zone) {
        applyMissed(userId, zone);
        List<Progress> list = repo.findByUserIdOrderByScheduledAtDesc(userId);
        List<ProgressDTO> out = new ArrayList<>(list.size());
        for (Progress p : list) {
            ProgressDTO dto = progressService.toDto(p); // service mapper
            // compute duration (clamped to scheduled day)
            dto.setDuration(formatDuration(computeDuration(p, zone)));
            dto.setDurationMinutes(extractMinutesFromFormatted(dto.getDuration()));
            // streak: only if current day's progress is COMPLETED
            int s = 0;
            if (p.getStatus() == ProgressStatus.COMPLETED && p.getScheduledAt() != null) {
                s = computeStreakOnDate(p.getUser().getId(), p.getActivity().getId(), p.getScheduledAt(), zone);
            }
            dto.setStreak(s);
            out.add(dto);
        }
        return out;
    }

    @Transactional
    public ProgressDTO startByProgressId(Long progressId, ZoneId zone) {
        Progress p = repo.findById(progressId).orElseThrow(() -> new BusinessException("Progress not found"));
        if (p.getStatus() == ProgressStatus.COMPLETED) throw new BusinessException("Already completed");
        if (p.getStatus() == ProgressStatus.MISSED) throw new BusinessException("Marked as missed");
        p.setStatus(ProgressStatus.IN_PROGRESS);
        if (p.getStartedAt() == null) p.setStartedAt(LocalDateTime.now(zone));
        p.setUpdatedAt(LocalDateTime.now(zone));
        Progress saved = repo.save(p);

        ProgressDTO dto = progressService.toDto(saved);
        dto.setDuration(formatDuration(computeDuration(saved, zone)));
        dto.setDurationMinutes(extractMinutesFromFormatted(dto.getDuration()));
        dto.setStreak(saved.getStatus() == ProgressStatus.COMPLETED ? computeStreakOnDate(saved.getUser().getId(), saved.getActivity().getId(), saved.getScheduledAt(), zone) : 0);
        return dto;
    }

    @Transactional
    public ProgressDTO completeByProgressId(Long progressId, ZoneId zone) {
        Progress p = repo.findById(progressId).orElseThrow(() -> new BusinessException("Progress not found"));

        if (p.getStatus() == ProgressStatus.COMPLETED) throw new BusinessException("Already completed");
        if (p.getStatus() == ProgressStatus.MISSED) throw new BusinessException("Marked as missed and cannot be completed");

        if (p.getStartedAt() == null) p.setStartedAt(LocalDateTime.now(zone));

        LocalDateTime now = LocalDateTime.now(zone);
        p.setCompletedAt(now);
        p.setStatus(ProgressStatus.COMPLETED);
        p.setUpdatedAt(now);
        Progress saved = repo.save(p);

        int streak = computeStreakOnDate(saved.getUser().getId(), saved.getActivity().getId(), saved.getCompletedAt().toLocalDate(), zone);

        ProgressDTO dto = progressService.toDto(saved);
        dto.setDuration(formatDuration(computeDuration(saved, zone)));
        dto.setDurationMinutes(extractMinutesFromFormatted(dto.getDuration()));
        dto.setStreak(streak);
        return dto;
    }

    // ---------------- helpers ----------------

    private long computeDuration(Progress p, ZoneId zone) {
        if (p == null || p.getCompletedAt() == null) return 0L;

        LocalDate scheduled = p.getScheduledAt();
        LocalDateTime completed = p.getCompletedAt();
        LocalDateTime started = p.getStartedAt();

        if (scheduled == null) {
            if (started == null) return 0L;
            return Duration.between(started, completed).toMinutes();
        }

        LocalDateTime dayStart = scheduled.atStartOfDay();
        LocalDateTime dayEnd = dayStart.plusDays(1); // exclusive

        if (started == null) {
            started = dayStart.plusHours(7); // default fallback
        }

        LocalDateTime effectiveStart = started.isBefore(dayStart) ? dayStart : started;
        LocalDateTime effectiveEnd = completed.isAfter(dayEnd) ? dayEnd : completed;

        long mins = Duration.between(effectiveStart, effectiveEnd).toMinutes();
        return Math.max(0L, mins);
    }

    private String formatDuration(long mins) {
        if (mins <= 0) return "0 minutes";
        if (mins < 60) return mins + " minutes";
        long hrs = mins / 60;
        long rem = mins % 60;
        if (rem == 0) return hrs + " h";
        return hrs + " h " + rem + " min";
    }

    private Integer extractMinutesFromFormatted(String formatted) {
        if (formatted == null) return null;
        try {
            String digits = formatted.replaceAll("[^0-9]", "");
            if (digits.isEmpty()) return null;
            return Integer.parseInt(digits);
        } catch (Exception ex) {
            return null;
        }
    }

    /**
     * Compute consecutive-day streak ending at refDate (inclusive).
     * This method calls repository.existsByUserIdAndActivityIdAndStatusAndScheduledAt(...)
     * which is consistent with unit tests that stub that method.
     */
    private int computeStreakOnDate(Long userId, Long activityId, LocalDate refDate, ZoneId zone) {
        if (userId == null || activityId == null || refDate == null) return 0;
        int streak = 0;
        LocalDate day = refDate;
        while (true) {
            // Use the repository method expected by unit tests (date-equality version)
            boolean completed = repo.existsByUserIdAndActivityIdAndStatusAndScheduledAt(
                    userId, activityId, ProgressStatus.COMPLETED, day);
            if (completed) {
                streak++;
                day = day.minusDays(1);
            } else {
                break;
            }
        }
        return streak;
    }
}
