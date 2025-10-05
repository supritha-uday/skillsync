package com.skillsync.service;

import com.skillsync.TestBeansConfig;
import com.skillsync.dto.ProgressDTO;
import com.skillsync.model.Activity;
import com.skillsync.model.ActivityStatus;
import com.skillsync.model.ActivityType;
import com.skillsync.model.ProgressStatus;
import com.skillsync.model.User;
import com.skillsync.repository.ActivityRepository;
import com.skillsync.repository.UserRepository;
import jakarta.transaction.Transactional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Data-jpa slice test that imports ProgressService and TestBeansConfig.
 *
 * Using @DataJpaTest keeps the context small (repositories + JPA) which avoids
 * many auto-configuration related ApplicationContext failures seen in full @SpringBootTest.
 */
@DataJpaTest
@ActiveProfiles("test")
@Import({ProgressService.class, TestBeansConfig.class})
@Transactional
class ProgressServiceIntegrationTest {

    @Autowired
    private ProgressService progressService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ActivityRepository activityRepository;

    @Test
    @DisplayName("startActivity -> completeActivity lifecycle works end-to-end (data-jpa slice)")
    void startAndCompleteActivity_flowWorks() {
        // create user with required fields
        User user = new User();
        user.setName("Integration Bob");
        user.setEmail("integration.bob@example.com");
        user.setPassword("integration-password");
        user.setEnabled(true);
        user = userRepository.save(user);
        assertThat(user.getId()).isNotNull();

        // create activity and attach required fields (including user)
        Activity act = new Activity();
        act.setTitle("Integration Task");
        act.setScheduledAt(LocalDateTime.of(2025, 9, 10, 9, 0));
        act.setUser(user);
        act.setStatus(ActivityStatus.PENDING);
        try {
            act.setType(ActivityType.LESSON);
        } catch (Throwable t) {
            // ignore and rely on whatever default your Activity entity has
        }
        act = activityRepository.save(act);
        assertThat(act.getId()).isNotNull();

        // start
        ProgressDTO started = progressService.startActivity(user.getId(), act.getId());
        assertThat(started).isNotNull();
        assertThat(started.getStatus()).isEqualTo(ProgressStatus.STARTED);
        assertThat(started.getStartedAt()).isNotNull();

        // complete
        ProgressDTO completed = progressService.completeActivity(user.getId(), act.getId());
        assertThat(completed).isNotNull();
        assertThat(completed.getStatus()).isEqualTo(ProgressStatus.COMPLETED);
        assertThat(completed.getCompletedAt()).isNotNull();

        // check that duration and scheduledAt are set in DTO
        assertThat(completed.getDurationMinutes()).isNotNull();
        assertThat(completed.getScheduledAt()).isEqualTo(act.getScheduledAt().toLocalDate());
    }
}
