package com.skillsync.dto;

import com.skillsync.model.ActivityStatus;
import com.skillsync.model.ActivityType;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class ActivityResponse {
    private Long id;
    private String title;
    private ActivityType type;
    private ActivityStatus status;
    private String description;
    private String category;
    private LocalDateTime scheduledAt;
    private Integer durationMinutes;
    private Long userId;
    private String userName;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
