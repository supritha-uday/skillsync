package com.skillsync.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public class ProgressCreateRequest {

    @Size(max = 500)
    private String remarks;

    @NotNull(message = "scheduledAt is required")
    private LocalDate scheduledAt;

    private Integer score;

    // getters & setters
    public String getRemarks() { return remarks; }
    public void setRemarks(String remarks) { this.remarks = remarks; }

    public LocalDate getScheduledAt() { return scheduledAt; }
    public void setScheduledAt(LocalDate scheduledAt) { this.scheduledAt = scheduledAt; }

    public Integer getScore() { return score; }
    public void setScore(Integer score) { this.score = score; }
}
