package com.skillsync;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.skillsync.model.Activity;
import com.skillsync.model.ActivityStatus;
import com.skillsync.model.ActivityType;
import com.skillsync.model.User;
import com.skillsync.repository.ActivityRepository;
import com.skillsync.repository.UserRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.Rollback;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Integration test that performs activity -> progress lifecycle.
 *
 * Notes:
 *  - We disable security auto-config globally for tests via src/test/resources/application.properties.
 *  - We do NOT pass spring.autoconfigure.exclude in @SpringBootTest to avoid overriding the full list.
 */
@SpringBootTest
@AutoConfigureMockMvc(addFilters = false)
@Transactional
@Rollback
public class ProgressLifecycleIntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;
    @Autowired UserRepository userRepository;
    @Autowired ActivityRepository activityRepository;

    @PersistenceContext
    private EntityManager em;

    private User user;
    private Activity activity;

    @BeforeEach
    public void setup() {
        // Order matters for FK constraints: delete activities first
        activityRepository.deleteAll();
        activityRepository.flush();
        userRepository.deleteAll();
        userRepository.flush();

        // Create user (no id); persist via EntityManager so the same persistence context manages it
        User u = new User();
        u.setName("Test User");
        u.setEmail("testuser@example.com");
        u.setPassword("password");
        u.setEnabled(true);

        em.persist(u);
        em.flush();

        this.user = u; // managed instance

        // Create activity attached to managed user (no detached problems)
        Activity act = new Activity();
        act.setTitle("Test Activity");
        act.setType(ActivityType.LESSON);
        act.setStatus(ActivityStatus.PENDING);
        act.setUser(this.user);
        act.setScheduledAt(LocalDateTime.now().plusDays(1));

        em.persist(act);
        em.flush();

        this.activity = act; // managed instance with generated id
    }

    @Test
    public void startActivity_createsProgress() throws Exception {
        mvc.perform(post("/api/progress/start/" + user.getId() + "/" + activity.getId())
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk());
    }

    @Test
    public void completeActivity_flow() throws Exception {
        mvc.perform(post("/api/progress/start/" + user.getId() + "/" + activity.getId())
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk());

        mvc.perform(post("/api/progress/complete/" + user.getId() + "/" + activity.getId())
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk());
    }

    @Test
    public void getUserProgress_returnsList() throws Exception {
        mvc.perform(post("/api/progress/start/" + user.getId() + "/" + activity.getId())
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk());

        mvc.perform(get("/api/progress/user/" + user.getId())
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk());
    }
}
