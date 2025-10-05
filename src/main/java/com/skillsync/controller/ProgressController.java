package com.skillsync.controller;

import com.skillsync.dto.ProgressDTO;
import com.skillsync.service.ProgressService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/progress")
@Tag(name = "Progress", description = "Progress endpoints")
public class ProgressController {

    private final ProgressService progressService;

    // Now the controller only depends on the service.
    public ProgressController(ProgressService progressService) {
        this.progressService = progressService;
    }

    @Operation(summary = "Start activity progress for a user")
    @PostMapping("/start/{userId}/{activityId}")
    public ResponseEntity<ProgressDTO> startActivity(@PathVariable Long userId, @PathVariable Long activityId) {
        ProgressDTO dto = progressService.startActivity(userId, activityId);
        return ResponseEntity.ok(dto);
    }

    @Operation(summary = "Mark in-progress")
    @PostMapping("/inprogress/{userId}/{activityId}")
    public ResponseEntity<ProgressDTO> markInProgress(@PathVariable Long userId, @PathVariable Long activityId) {
        return ResponseEntity.ok(progressService.markInProgress(userId, activityId));
    }

    @Operation(summary = "Complete activity")
    @PostMapping("/complete/{userId}/{activityId}")
    public ResponseEntity<ProgressDTO> completeActivity(@PathVariable Long userId, @PathVariable Long activityId) {
        return ResponseEntity.ok(progressService.completeActivity(userId, activityId));
    }

    @Operation(summary = "Cancel activity")
    @PostMapping("/cancel/{userId}/{activityId}")
    public ResponseEntity<ProgressDTO> cancelActivity(@PathVariable Long userId, @PathVariable Long activityId) {
        return ResponseEntity.ok(progressService.cancelActivity(userId, activityId));
    }

    @Operation(summary = "Mark missed")
    @PostMapping("/missed/{userId}/{activityId}")
    public ResponseEntity<ProgressDTO> markMissed(@PathVariable Long userId, @PathVariable Long activityId) {
        return ResponseEntity.ok(progressService.markMissed(userId, activityId));
    }

    @Operation(summary = "Create progress (manual)")
    @PostMapping
    public ResponseEntity<ProgressDTO> createProgress(@RequestBody ProgressDTO dto) {
        // delegate to service which resolves user/activity and performs persistence
        ProgressDTO saved = progressService.createFromDto(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(saved);
    }

    @Operation(summary = "Get progress by id")
    @GetMapping("/{id}")
    public ResponseEntity<ProgressDTO> getProgress(@PathVariable Long id) {
        return ResponseEntity.ok(progressService.getProgressByIdDto(id));
    }

    @Operation(summary = "List progress for user")
    @GetMapping("/user/{userId}")
    public ResponseEntity<List<ProgressDTO>> listForUser(@PathVariable Long userId) {
        return ResponseEntity.ok(progressService.getByUserDtoList(userId));
    }

    /**
     * Update progress partially: only non-null fields from the incoming DTO will overwrite existing values.
     * If status is omitted (null) we preserve the existing status in DB.
     */
    @Operation(summary = "Update an existing progress record")
    @PutMapping("/{id}")
    public ResponseEntity<ProgressDTO> update(
            @PathVariable Long id,
            @RequestBody ProgressDTO dto) {

        ProgressDTO updated = progressService.updateFromDto(id, dto);
        return ResponseEntity.ok(updated);
    }

    @Operation(summary = "Delete progress record")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        progressService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
