package com.skillsync.mapper;

import com.skillsync.dto.ProgressDTO;
import com.skillsync.model.Progress;

import java.time.Duration;

/**
 * Simple, null-safe mapper between Progress and ProgressDTO.
 * This uses only getters that are commonly present on Progress entity.
 * Adjust property names if your entity differs.
 */
public final class ProgressMapper {

    private ProgressMapper() {}

    public static ProgressDTO toDto(Progress p) {
        if (p == null) return null;

        ProgressDTO dto = new ProgressDTO();

        dto.setId(p.getId());

        if (p.getUser() != null) dto.setUserId(p.getUser().getId());
        if (p.getActivity() != null) dto.setActivityId(p.getActivity().getId());

        dto.setRemarks(p.getRemarks());
        dto.setScore(p.getScore());
        dto.setPercent(p.getPercent());
        dto.setStatus(p.getStatus());
        dto.setStartedAt(p.getStartedAt());
        dto.setCompletedAt(p.getCompletedAt());
        dto.setUpdatedAt(p.getUpdatedAt());

        // scheduledAt on DTO is LocalDate (date part), while entity may store LocalDate or LocalDateTime
        if (p.getScheduledAt() != null) {
            dto.setScheduledAt(p.getScheduledAt());
        } else if (p.getActivity() != null && p.getActivity().getScheduledAt() != null) {
            // if activity scheduledAt is LocalDateTime, convert to LocalDate
            try {
                dto.setScheduledAt(p.getActivity().getScheduledAt().toLocalDate());
            } catch (Exception ignored) { }
        }

        // compute duration if both timestamps present
        try {
            if (p.getStartedAt() != null && p.getCompletedAt() != null) {
                long mins = Duration.between(p.getStartedAt(), p.getCompletedAt()).toMinutes();
                dto.setDurationMinutes((int) mins);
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
        // NOTE: we don't set user/activity here because mapping those requires repositories
        return p;
    }
}
