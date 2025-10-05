package com.skillsync.dto;

import com.skillsync.model.ActivityStatus;

public class StatusUpdateRequest {
    private ActivityStatus status;

    public ActivityStatus getStatus() {
        return status;
    }

    public void setStatus(ActivityStatus status) {
        this.status = status;
    }
}
