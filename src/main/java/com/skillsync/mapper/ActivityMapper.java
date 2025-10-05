package com.skillsync.mapper;

import com.skillsync.dto.ActivityResponse;
import com.skillsync.model.Activity;

public class ActivityMapper {
    public static ActivityResponse toDto(Activity a) {
        if (a == null) return null;
        return ActivityResponse.builder()
                .id(a.getId())
                .title(a.getTitle())
                .type(a.getType())
                .status(a.getStatus())
                .description(a.getDescription())
                .category(a.getCategory())
                .scheduledAt(a.getScheduledAt())
                .durationMinutes(a.getDurationMinutes())
                .userId(a.getUser() != null ? a.getUser().getId() : null)
                .userName(a.getUser() != null ? a.getUser().getName() : null)
                .createdAt(a.getCreatedAt())
                .updatedAt(a.getUpdatedAt())
                .build();
    }
}
