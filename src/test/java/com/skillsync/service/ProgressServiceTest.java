package com.skillsync.service;

import com.skillsync.dto.ProgressDTO;
import com.skillsync.model.Activity;
import com.skillsync.model.Progress;
import com.skillsync.model.ProgressStatus;
import com.skillsync.model.User;
import com.skillsync.repository.ActivityRepository;
import com.skillsync.repository.ProgressRepository;
import com.skillsync.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for ProgressService.startActivity and completeActivity.
 */
@ExtendWith(MockitoExtension.class)
class ProgressServiceTest {

    @Mock
    private ProgressRepository progressRepository;

    @Mock
    private ActivityRepository activityRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private ProgressService progressService;

    @Captor
    private ArgumentCaptor<Progress> progressCaptor;

    private User sampleUser;
    private Activity sampleActivity;

    @BeforeEach
    void setUp() {
        // mock user and activity entities (no-arg constructors expected by JPA entities)
        sampleUser = new User();
        sampleUser.setId(100L);
        sampleUser.setName("alice");

        sampleActivity = new Activity();
        sampleActivity.setId(200L);
        sampleActivity.setTitle("Demo Activity");
        // set scheduledAt on Activity as LocalDateTime so ProgressService picks a scheduled date
        sampleActivity.setScheduledAt(LocalDateTime.of(2025, 9, 10, 9, 0));
    }

    @Test
    @DisplayName("startActivity: when progress exists, update status and startedAt if necessary")
    void startActivity_existing() {
        Long userId = sampleUser.getId();
        Long activityId = sampleActivity.getId();

        // existing progress (previously NOT_STARTED)
        Progress existing = new Progress();
        existing.setId(500L);
        existing.setUser(sampleUser);
        existing.setActivity(sampleActivity);
        existing.setStatus(ProgressStatus.NOT_STARTED);
        existing.setStartedAt(null);

        when(userRepository.findById(userId)).thenReturn(Optional.of(sampleUser));
        when(activityRepository.findById(activityId)).thenReturn(Optional.of(sampleActivity));
        when(progressRepository.findByUserIdAndActivityId(userId, activityId)).thenReturn(Optional.of(existing));
        when(progressRepository.save(any(Progress.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ProgressDTO dto = progressService.startActivity(userId, activityId);

        assertNotNull(dto);
        assertEquals(userId, dto.getUserId());
        assertEquals(activityId, dto.getActivityId());
        assertEquals(ProgressStatus.STARTED, dto.getStatus());

        verify(progressRepository).save(progressCaptor.capture());
        Progress saved = progressCaptor.getValue();
        assertEquals(ProgressStatus.STARTED, saved.getStatus());
        assertNotNull(saved.getStartedAt(), "startedAt should be set when starting activity");
        assertNotNull(saved.getUpdatedAt());
    }

    @Test
    @DisplayName("startActivity: when no progress exists, create a new one and persist")
    void startActivity_createsNew() {
        Long userId = sampleUser.getId();
        Long activityId = sampleActivity.getId();

        when(userRepository.findById(userId)).thenReturn(Optional.of(sampleUser));
        when(activityRepository.findById(activityId)).thenReturn(Optional.of(sampleActivity));
        when(progressRepository.findByUserIdAndActivityId(userId, activityId)).thenReturn(Optional.empty());
        when(progressRepository.save(any(Progress.class))).thenAnswer(invocation -> {
            Progress p = invocation.getArgument(0);
            p.setId(777L);
            return p;
        });

        ProgressDTO dto = progressService.startActivity(userId, activityId);

        assertNotNull(dto);
        assertEquals(777L, dto.getId());
        assertEquals(ProgressStatus.STARTED, dto.getStatus());
        assertEquals(userId, dto.getUserId());
        assertEquals(activityId, dto.getActivityId());

        verify(progressRepository).save(progressCaptor.capture());
        Progress saved = progressCaptor.getValue();
        assertEquals(ProgressStatus.STARTED, saved.getStatus());
        assertNotNull(saved.getScheduledAt(), "scheduledAt should be set from the Activity scheduledAt when creating progress");
        assertNotNull(saved.getStartedAt());
    }

    @Test
    @DisplayName("completeActivity: completes an existing progress (sets completedAt and status COMPLETED)")
    void completeActivity_existing() {
        Long userId = sampleUser.getId();
        Long activityId = sampleActivity.getId();

        // existing started progress
        Progress existing = new Progress();
        existing.setId(888L);
        existing.setUser(sampleUser);
        existing.setActivity(sampleActivity);
        existing.setStatus(ProgressStatus.STARTED);
        existing.setStartedAt(LocalDateTime.of(2025, 9, 1, 9, 0));

        when(userRepository.findById(userId)).thenReturn(Optional.of(sampleUser));
        when(activityRepository.findById(activityId)).thenReturn(Optional.of(sampleActivity));
        when(progressRepository.findByUserIdAndActivityId(userId, activityId)).thenReturn(Optional.of(existing));
        when(progressRepository.save(any(Progress.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ProgressDTO dto = progressService.completeActivity(userId, activityId);

        assertNotNull(dto);
        assertEquals(ProgressStatus.COMPLETED, dto.getStatus());
        assertNotNull(dto.getCompletedAt());

        verify(progressRepository).save(progressCaptor.capture());
        Progress saved = progressCaptor.getValue();
        assertEquals(ProgressStatus.COMPLETED, saved.getStatus());
        assertNotNull(saved.getCompletedAt());
    }

    @Test
    @DisplayName("completeActivity: when no user/activity exist -> throws NOT_FOUND")
    void completeActivity_missingUserOrActivity_throws() {
        Long userId = 9999L;
        Long activityId = 1234L;

        when(userRepository.findById(userId)).thenReturn(Optional.empty());

        assertThrows(ResponseStatusException.class, () -> progressService.completeActivity(userId, activityId));
    }
}
