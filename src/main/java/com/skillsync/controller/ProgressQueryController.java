package com.skillsync.controller;

import com.skillsync.dto.ProgressDTO;
import com.skillsync.service.ProgressQueryService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Query endpoints for Progress. Mapped under /api/progress/query to avoid duplicate mappings
 * with the command-style ProgressController which uses /api/progress.
 */
@RestController
@RequestMapping("/api/progress/query")
public class ProgressQueryController {

    private final ProgressQueryService progressQueryService;

    public ProgressQueryController(ProgressQueryService progressQueryService) {
        this.progressQueryService = progressQueryService;
    }

    /**
     * Non-paged list of progress DTOs for a user.
     */
    @GetMapping("/user/{userId}")
    public ResponseEntity<List<ProgressDTO>> listForUser(@PathVariable("userId") Long userId) {
        List<ProgressDTO> list = progressQueryService.listForUser(userId);
        return ResponseEntity.ok(list);
    }

    /**
     * Paged list of progress DTOs for a user.
     */
    @GetMapping("/user/{userId}/paged")
    public ResponseEntity<Page<ProgressDTO>> listForUserPaged(@PathVariable("userId") Long userId, Pageable pageable) {
        Page<ProgressDTO> page = progressQueryService.listForUserPaged(userId, pageable);
        return ResponseEntity.ok(page);
    }

    /**
     * Get a single progress DTO by id.
     * Note: this path intentionally changed to avoid clash with other controller mapped at /api/progress/{id}.
     */
    @GetMapping("/id/{id}")
    public ResponseEntity<ProgressDTO> getById(@PathVariable("id") Long id) {
        ProgressDTO dto = progressQueryService.getById(id);
        return ResponseEntity.ok(dto);
    }
}
