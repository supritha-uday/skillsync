package com.skillsync.repository;

import com.skillsync.model.Activity;
import com.skillsync.model.ActivityStatus;
import com.skillsync.model.ActivityType;
import com.skillsync.model.Progress;
import com.skillsync.model.ProgressStatus;
import com.skillsync.model.User;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class ProgressRepositoryTest {

    @Autowired
    private ProgressRepository progressRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ActivityRepository activityRepository;

    private User createUser(String email, String name) {
        User u = new User();
        u.setEmail(email);
        u.setName(name);
        // set required fields
        u.setPassword("test-password");
        u.setEnabled(true);
        return userRepository.save(u);
    }


    /**
     * Helper that sets all required non-null fields for Activity so tests don't hit DB NOT NULL constraints.
     * - type (ActivityType, non-null)
     * - title (String, non-null)
     * - scheduledAt (nullable in entity, but tests set it)
     * - user (ManyToOne, non-null)
     * - status (enum, non-null)
     */
    private Activity createActivity(User user, String title, LocalDateTime scheduledAt) {
        Activity a = new Activity();
        a.setTitle(title);
        a.setScheduledAt(scheduledAt);
        a.setUser(user);
        a.setStatus(ActivityStatus.PENDING);

        // set a reasonable ActivityType; adjust constant to match your enum values
        a.setType(ActivityType.LESSON);



        return activityRepository.save(a);
    }

    @Test
    @DisplayName("existsByUserIdAndActivityIdAndStatusAndScheduledAt returns true when a completed progress for that date exists")
    void existsByUserIdAndActivityIdAndStatusAndScheduledAt_returnsTrueWhenCompleted() {
        // create and save user
        User user = createUser("alice@example.com", "Alice");

        // create and save activity (helper sets required fields)
        Activity act = createActivity(user, "Demo Activity", LocalDateTime.of(2025, 9, 5, 9, 0));

        // create and save progress
        Progress progress = new Progress();
        progress.setUser(user);
        progress.setActivity(act);
        progress.setStatus(ProgressStatus.COMPLETED);
        progress.setScheduledAt(LocalDate.of(2025, 9, 5));
        progress.setStartedAt(LocalDateTime.of(2025, 9, 5, 9, 30));
        progress.setCompletedAt(LocalDateTime.of(2025, 9, 5, 10, 0));
        progressRepository.save(progress);

        boolean exists = progressRepository.existsByUserIdAndActivityIdAndStatusAndScheduledAt(
                user.getId(), act.getId(), ProgressStatus.COMPLETED, LocalDate.of(2025, 9, 5));

        assertThat(exists).isTrue();
    }

    @Test
    @DisplayName("findByUserIdAndStatusInAndScheduledAtBefore returns overdue items")
    void findByUserIdAndStatusInAndScheduledAtBefore_returnsOverdue() {
        User user = createUser("bob@example.com", "Bob");

        Activity act = createActivity(user, "Practice", LocalDateTime.of(2025, 9, 1, 9, 0));

        Progress p1 = new Progress();
        p1.setUser(user);
        p1.setActivity(act);
        p1.setStatus(ProgressStatus.NOT_STARTED);
        p1.setScheduledAt(LocalDate.of(2025, 9, 1));
        progressRepository.save(p1);

        Progress p2 = new Progress();
        p2.setUser(user);
        p2.setActivity(act);
        p2.setStatus(ProgressStatus.COMPLETED);
        p2.setScheduledAt(LocalDate.of(2025, 9, 2));
        progressRepository.save(p2);

        // fetch items scheduled before 2025-09-03 and with statuses NOT_STARTED/STARTED/IN_PROGRESS
        List<Progress> overdue = progressRepository.findByUserIdAndStatusInAndScheduledAtBefore(
                user.getId(),
                List.of(ProgressStatus.NOT_STARTED, ProgressStatus.STARTED, ProgressStatus.IN_PROGRESS),
                LocalDate.of(2025, 9, 3)
        );

        // Expect p1 included (NOT_STARTED scheduled 2025-09-01), p2 excluded (COMPLETED)
        assertThat(overdue).isNotEmpty();
        assertThat(overdue).extracting(Progress::getScheduledAt).contains(LocalDate.of(2025, 9, 1));
        assertThat(overdue).extracting(Progress::getStatus).doesNotContain(ProgressStatus.COMPLETED);
    }
}
