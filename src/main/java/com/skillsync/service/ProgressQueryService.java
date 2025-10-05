package com.skillsync.service;

import com.skillsync.dto.ProgressDTO;
import com.skillsync.mapper.ProgressMapper;
import com.skillsync.model.Progress;
import com.skillsync.repository.ProgressRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Query service for progress retrieval operations.
 *
 * - Supports pageable/projection query when repository projection method is available.
 * - Falls back to entity -> DTO mapping when projection isn't used.
 */
@Service
public class ProgressQueryService {

    private final ProgressRepository progressRepository;

    public ProgressQueryService(ProgressRepository progressRepository) {
        this.progressRepository = progressRepository;
    }

    /**
     * Return a pageable list of ProgressDTOs for a user.
     * Uses repository projection (JPQL new ...) if available; otherwise maps entities.
     */
    @Transactional(readOnly = true)
    public Page<ProgressDTO> listForUserPaged(Long userId, Pageable pageable) {
        // If repository provides a Page<ProgressDTO> projection method, use it directly.
        // Our ProgressRepository declares findProgressDTOsByUserId(:userId, Pageable)
        Page<ProgressDTO> dtoPage = progressRepository.findProgressDTOsByUserId(userId, pageable);
        // ensure non-null content and basic enrichment if necessary (duration/streak handled elsewhere)
        return dtoPage;
    }

    /**
     * Return all progress DTOs for a user (non-paged). Falls back to mapping entities if repository
     * does not expose a direct DTO query for the non-paged variant.
     */
    @Transactional(readOnly = true)
    public List<ProgressDTO> listForUser(Long userId) {
        // Use repository entity query and map to DTO
        List<Progress> list = progressRepository.findByUserIdOrderByScheduledAtDesc(userId);
        return list.stream()
                .map(ProgressMapper::toDto)
                .collect(Collectors.toList());
    }

    /**
     * Return a single ProgressDTO by id.
     */
    @Transactional(readOnly = true)
    public ProgressDTO getById(Long progressId) {
        Progress p = progressRepository.findById(progressId)
                .orElseThrow(() -> new IllegalArgumentException("Progress not found: " + progressId));
        return ProgressMapper.toDto(p);
    }
}
