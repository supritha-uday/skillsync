package com.skillsync.controller;

import com.skillsync.dto.ActivityDTO;
import com.skillsync.dto.ActivityResponse;
import com.skillsync.mapper.ActivityMapper;
import com.skillsync.model.Activity;
import com.skillsync.service.ActivityService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/activities")
@Tag(name = "Activities", description = "Activity endpoints")
public class ActivityController {

    private final ActivityService activityService;

    public ActivityController(ActivityService activityService) {
        this.activityService = activityService;
    }

    @Operation(summary = "Create Activity")
    @PostMapping
    public ResponseEntity<ActivityResponse> createActivity(@Valid @RequestBody ActivityDTO dto) {
        Activity entity = new Activity();
        entity.setTitle(dto.getTitle());
        entity.setType(dto.getType() == null ? com.skillsync.model.ActivityType.ASSIGNMENT: dto.getType());
        entity.setStatus(dto.getStatus() == null ? com.skillsync.model.ActivityStatus.PENDING : dto.getStatus());
        entity.setDescription(dto.getDescription());
        entity.setCategory(dto.getCategory());
        entity.setScheduledAt(dto.getScheduledAt());
        entity.setDurationMinutes(dto.getDurationMinutes());

        Activity saved = activityService.createActivity(dto.getUserId(), entity);
        return ResponseEntity.status(HttpStatus.CREATED).body(ActivityMapper.toDto(saved));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ActivityResponse> getActivity(@PathVariable Long id) {
        Activity a = activityService.findById(id);
        return ResponseEntity.ok(ActivityMapper.toDto(a));
    }
}
