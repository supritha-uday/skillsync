package com.skillsync.mapper;

import com.skillsync.dto.ProgressDTO;
import com.skillsync.model.Progress;

import java.time.Duration;

/**
 * Simple, null-safe mapper between Progress and ProgressDTO.
 */
public final class ProgressMapper {

    private ProgressMapper() {}

    public static ProgressDTO toDto(Progress p) {
        if (p == null) return null;

        ProgressDTO dto = new ProgressDTO();

        dto.setId(p.getId());

        if (p.getUser() != null) {
            dto.setUserId(p.getUser().getId());
            dto.setUserName(p.getUser().getName());
        }
        if (p.getActivity() != null) {
            dto.setActivityId(p.getActivity().getId());
            dto.setActivityTitle(p.getActivity().getTitle());
        }

        dto.setRemarks(p.getRemarks());
        dto.setScore(p.getScore());
        dto.setPercent(p.getPercent());
        dto.setStatus(p.getStatus());
        dto.setStartedAt(p.getStartedAt());
        dto.setCompletedAt(p.getCompletedAt());
        dto.setUpdatedAt(p.getUpdatedAt());
        dto.setDurationMinutes(p.getDurationMinutes());

        // scheduledAt on DTO is LocalDate: prefer entity value, fallback to activity.scheduledAt (if LocalDateTime -> convert)
        if (p.getScheduledAt() != null) {
            dto.setScheduledAt(p.getScheduledAt());
        } else if (p.getActivity() != null && p.getActivity().getScheduledAt() != null) {
            try {
                dto.setScheduledAt(p.getActivity().getScheduledAt().toLocalDate());
            } catch (Exception ignored) { }
        }

        // compute duration if both timestamps present
        try {
            if (p.getStartedAt() != null && p.getCompletedAt() != null) {
                long mins = Duration.between(p.getStartedAt(), p.getCompletedAt()).toMinutes();
                dto.setDurationMinutes((int) mins);
                long hrs = mins / 60;
                long rem = mins % 60;
                dto.setDuration(hrs > 0 ? (hrs + "h " + rem + "m") : (rem + "m"));
            }
        } catch (Exception ignored) { }

        return dto;
    }

    public static Progress fromDto(ProgressDTO dto) {
        if (dto == null) return null;
        Progress p = new Progress();
        p.setId(dto.getId());
        p.setRemarks(dto.getRemarks());
        p.setScore(dto.getScore());
        p.setPercent(dto.getPercent());
        p.setStatus(dto.getStatus());
        p.setStartedAt(dto.getStartedAt());
        p.setCompletedAt(dto.getCompletedAt());
        p.setUpdatedAt(dto.getUpdatedAt());
        p.setDurationMinutes(dto.getDurationMinutes());

        // scheduledAt in DTO is LocalDate
        if (dto.getScheduledAt() != null) p.setScheduledAt(dto.getScheduledAt());

        // NOTE: we don't populate user/activity here because mapping them requires repository lookups
        return p;
    }
}
