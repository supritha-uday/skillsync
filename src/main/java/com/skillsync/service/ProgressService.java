package com.skillsync.service;

import com.skillsync.dto.ProgressDTO;
import com.skillsync.exception.BusinessException;
import com.skillsync.mapper.ProgressMapper;
import com.skillsync.model.Activity;
import com.skillsync.model.Progress;
import com.skillsync.model.ProgressStatus;
import com.skillsync.model.User;
import com.skillsync.repository.ActivityRepository;
import com.skillsync.repository.ProgressRepository;
import com.skillsync.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * ProgressService with defensive mapping to ensure DTOs are never null.
 */
@Service
public class ProgressService {

    private final ProgressRepository progressRepository;
    private final ActivityRepository activityRepository;
    private final UserRepository userRepository;

    public ProgressService(ProgressRepository progressRepository,
                           ActivityRepository activityRepository,
                           UserRepository userRepository) {
        this.progressRepository = progressRepository;
        this.activityRepository = activityRepository;
        this.userRepository = userRepository;
    }

    // ----------- DTO-based helpers for controller (new) ------------

    /**
     * Create a progress from a DTO; service resolves User and Activity entities.
     */
    @Transactional
    public ProgressDTO createFromDto(ProgressDTO dto) {
        if (dto == null) throw new IllegalArgumentException("dto is null");

        Progress p = new Progress();
        p.setRemarks(dto.getRemarks());
        p.setScore(dto.getScore());
        p.setPercent(dto.getPercent());
        p.setStatus(dto.getStatus());
        p.setScheduledAt(dto.getScheduledAt());
        p.setStartedAt(dto.getStartedAt());
        p.setCompletedAt(dto.getCompletedAt());

        if (dto.getUserId() != null) {
            User u = userRepository.findById(dto.getUserId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found with id: " + dto.getUserId()));
            p.setUser(u);
        }

        if (dto.getActivityId() != null) {
            Activity a = activityRepository.findById(dto.getActivityId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Activity not found with id: " + dto.getActivityId()));
            p.setActivity(a);
        }

        return create(p);
    }

    /**
     * Update an existing progress partially using values from the DTO.
     * This method delegates to the existing update(Progress) implementation.
     */
    @Transactional
    public ProgressDTO updateFromDto(Long id, ProgressDTO dto) {
        if (id == null) throw new IllegalArgumentException("id is null");

        Progress incoming = new Progress();
        incoming.setId(id);

        incoming.setRemarks(dto.getRemarks());
        incoming.setScore(dto.getScore());
        incoming.setPercent(dto.getPercent());
        incoming.setStartedAt(dto.getStartedAt());
        incoming.setCompletedAt(dto.getCompletedAt());
        incoming.setScheduledAt(dto.getScheduledAt());

        incoming.setStatus(dto.getStatus());

        if (dto.getUserId() != null) {
            User u = userRepository.findById(dto.getUserId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found with id: " + dto.getUserId()));
            incoming.setUser(u);
        }
        if (dto.getActivityId() != null) {
            Activity a = activityRepository.findById(dto.getActivityId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Activity not found with id: " + dto.getActivityId()));
            incoming.setActivity(a);
        }

        return update(incoming);
    }

    // ---------------- existing service methods (unchanged except minor organization) ----------------

    public ProgressDTO create(Progress progress) {
        if (progress == null) throw new IllegalArgumentException("progress is null");
        if (progress.getStatus() == null) progress.setStatus(ProgressStatus.NOT_STARTED);
        LocalDateTime now = LocalDateTime.now();
        progress.setUpdatedAt(now);
        Progress saved = progressRepository.save(progress);

        ProgressDTO dto = ProgressMapper.toDto(saved);
        return dto != null ? dto : buildDtoFromEntity(saved);
    }

    public ProgressDTO update(Progress progress) {
        if (progress == null || progress.getId() == null) {
            throw new IllegalArgumentException("progress or id is null");
        }
        Progress existing = progressRepository.findById(progress.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Progress not found: " + progress.getId()));

        if (progress.getRemarks() != null) existing.setRemarks(progress.getRemarks());
        if (progress.getScore() != null) existing.setScore(progress.getScore());
        if (progress.getPercent() != null) existing.setPercent(progress.getPercent());
        if (progress.getStartedAt() != null) existing.setStartedAt(progress.getStartedAt());
        if (progress.getCompletedAt() != null) existing.setCompletedAt(progress.getCompletedAt());
        if (progress.getScheduledAt() != null) existing.setScheduledAt(progress.getScheduledAt());

        if (progress.getStatus() != null) {
            existing.setStatus(progress.getStatus());
        } else if (existing.getStatus() == null) {
            existing.setStatus(ProgressStatus.NOT_STARTED);
        }

        if (progress.getUser() != null) existing.setUser(progress.getUser());
        if (progress.getActivity() != null) existing.setActivity(progress.getActivity());

        existing.setUpdatedAt(LocalDateTime.now());
        Progress saved = progressRepository.save(existing);

        ProgressDTO dto = ProgressMapper.toDto(saved);
        return dto != null ? dto : buildDtoFromEntity(saved);
    }

    public void delete(Long id) {
        if (!progressRepository.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Progress not found: " + id);
        }
        progressRepository.deleteById(id);
    }

    public ProgressDTO getProgressByIdDto(Long id) {
        Progress p = progressRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Progress not found: " + id));
        ProgressDTO dto = ProgressMapper.toDto(p);
        return dto != null ? dto : buildDtoFromEntity(p);
    }

    public List<ProgressDTO> getByUserDtoList(Long userId) {
        if (!userRepository.existsById(userId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found: " + userId);
        }
        return progressRepository.findByUserId(userId)
                .stream()
                .map(p -> {
                    ProgressDTO dto = ProgressMapper.toDto(p);
                    return dto != null ? dto : buildDtoFromEntity(p);
                })
                .collect(Collectors.toList());
    }

    @Transactional
    public ProgressDTO startActivity(Long userId, Long activityId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found: " + userId));
        Activity activity = activityRepository.findById(activityId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Activity not found: " + activityId));

        Optional<Progress> opt = progressRepository.findByUserIdAndActivityId(userId, activityId);
        LocalDateTime now = LocalDateTime.now();

        Progress p = opt.orElseGet(() -> {
            Progress np = new Progress();
            np.setUser(user);
            np.setActivity(activity);
            np.setScore(0);
            if (activity.getScheduledAt() != null) np.setScheduledAt(activity.getScheduledAt().toLocalDate());
            else np.setScheduledAt(LocalDate.now());
            np.setStatus(ProgressStatus.STARTED);
            np.setStartedAt(now);
            np.setUpdatedAt(now);
            return np;
        });

        // Ensure user/activity are set (defensive)
        if (p.getUser() == null) p.setUser(user);
        if (p.getActivity() == null) p.setActivity(activity);

        if (p.getStatus() == ProgressStatus.NOT_STARTED) {
            p.setStatus(ProgressStatus.STARTED);
        }
        if (p.getStartedAt() == null) p.setStartedAt(now);
        p.setUpdatedAt(now);

        Progress saved = progressRepository.save(p);

        ProgressDTO dto = ProgressMapper.toDto(saved);
        return dto != null ? dto : buildDtoFromEntity(saved);
    }

    @Transactional
    public ProgressDTO markInProgress(Long userId, Long activityId) {
        Progress p = getOrCreateProgressFor(userId, activityId);
        p.setStatus(ProgressStatus.IN_PROGRESS);
        if (p.getStartedAt() == null) p.setStartedAt(LocalDateTime.now());
        p.setUpdatedAt(LocalDateTime.now());
        Progress saved = progressRepository.save(p);

        ProgressDTO dto = ProgressMapper.toDto(saved);
        return dto != null ? dto : buildDtoFromEntity(saved);
    }

    @Transactional
    public ProgressDTO completeActivity(Long userId, Long activityId) {
        Progress p = getOrCreateProgressFor(userId, activityId);

        if (p.getStatus() == ProgressStatus.COMPLETED) {
            ProgressDTO dtoExisting = ProgressMapper.toDto(p);
            return dtoExisting != null ? dtoExisting : buildDtoFromEntity(p);
        }

        p.setStatus(ProgressStatus.COMPLETED);
        if (p.getStartedAt() == null) p.setStartedAt(LocalDateTime.now().minusMinutes(1));
        LocalDateTime now = LocalDateTime.now();
        p.setCompletedAt(now);

        Integer computedPercent = computePercentByDuration(p);
        p.setPercent(computedPercent == null ? 100 : computedPercent);

        if (p.getPercent() != null && (p.getScore() == null || p.getScore() == 0)) {
            p.setScore(p.getPercent());
        }

        p.setUpdatedAt(now);
        Progress saved = progressRepository.save(p);

        ProgressDTO dto = ProgressMapper.toDto(saved);
        return dto != null ? dto : buildDtoFromEntity(saved);
    }

    private Integer computePercentByDuration(Progress p) {
        if (p == null || p.getStartedAt() == null || p.getCompletedAt() == null) return null;
        if (p.getActivity() == null || p.getActivity().getDurationMinutes() == null) return null;

        long actual = java.time.Duration.between(p.getStartedAt(), p.getCompletedAt()).toMinutes();
        int expected = p.getActivity().getDurationMinutes();

        if (actual <= 0) return 100;
        double ratio = ((double) expected) / actual;
        int percent = (int) Math.round(ratio * 100.0);
        if (percent > 100) percent = 100;
        if (percent < 50) percent = 50;
        return percent;
    }

    @Transactional
    public ProgressDTO cancelActivity(Long userId, Long activityId) {
        Progress p = getOrCreateProgressFor(userId, activityId);
        p.setStatus(ProgressStatus.CANCELLED);
        p.setUpdatedAt(LocalDateTime.now());
        Progress saved = progressRepository.save(p);

        ProgressDTO dto = ProgressMapper.toDto(saved);
        return dto != null ? dto : buildDtoFromEntity(saved);
    }

    @Transactional
    public ProgressDTO markMissed(Long userId, Long activityId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found: " + userId));
        Activity activity = activityRepository.findById(activityId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Activity not found: " + activityId));
        Optional<Progress> maybeProgress = progressRepository.findByUserIdAndActivityId(userId, activityId);
        Progress p = maybeProgress.orElseGet(() -> {
            Progress newP = new Progress();
            newP.setUser(user);
            newP.setActivity(activity);
            newP.setScore(0);
            if (activity.getScheduledAt() != null) newP.setScheduledAt(activity.getScheduledAt().toLocalDate());
            else newP.setScheduledAt(LocalDate.now());
            newP.setUpdatedAt(LocalDateTime.now());
            return newP;
        });
        p.setStatus(ProgressStatus.MISSED);
        p.setUpdatedAt(LocalDateTime.now());
        Progress saved = progressRepository.save(p);

        ProgressDTO dto = ProgressMapper.toDto(saved);
        return dto != null ? dto : buildDtoFromEntity(saved);
    }

    private Progress getOrCreateProgressFor(Long userId, Long activityId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found: " + userId));
        Activity activity = activityRepository.findById(activityId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Activity not found: " + activityId));

        return progressRepository.findByUserIdAndActivityId(userId, activityId)
                .orElseGet(() -> {
                    Progress np = new Progress();
                    np.setUser(user);
                    np.setActivity(activity);
                    np.setScore(0);
                    if (activity.getScheduledAt() != null) np.setScheduledAt(activity.getScheduledAt().toLocalDate());
                    else np.setScheduledAt(LocalDate.now());
                    np.setUpdatedAt(LocalDateTime.now());
                    return progressRepository.save(np);
                });
    }

    public ProgressDTO toDto(Progress p) {
        ProgressDTO dto = ProgressMapper.toDto(p);
        return dto != null ? dto : buildDtoFromEntity(p);
    }

    /**
     * Build a ProgressDTO from the entity as a safe fallback in case the mapper returns null.
     * Adjust field names to match your ProgressDTO.
     */
    private ProgressDTO buildDtoFromEntity(Progress p) {
        if (p == null) return null;
        ProgressDTO dto = new ProgressDTO();

        // Basic fields - adapt these lines if ProgressDTO has different setter names
        dto.setId(p.getId());
        dto.setRemarks(p.getRemarks());
        dto.setScore(p.getScore());
        dto.setPercent(p.getPercent());
        dto.setStatus(p.getStatus());
        dto.setStartedAt(p.getStartedAt());
        dto.setCompletedAt(p.getCompletedAt());
        dto.setScheduledAt(p.getScheduledAt());
        dto.setUpdatedAt(p.getUpdatedAt());

        if (p.getUser() != null) dto.setUserId(p.getUser().getId());
        if (p.getActivity() != null) dto.setActivityId(p.getActivity().getId());

        // If your DTO exposes activity scheduled date as LocalDate, keep as is; adjust if necessary
        if (p.getScheduledAt() != null) dto.setScheduledAt(p.getScheduledAt());

        // compute durationMinutes (if DTO has that field)
        try {
            if (p.getStartedAt() != null && p.getCompletedAt() != null) {
                long minutes = java.time.Duration.between(p.getStartedAt(), p.getCompletedAt()).toMinutes();
                dto.setDurationMinutes((int) minutes);
            }
        } catch (Exception ignored) { }

        return dto;
    }
}
