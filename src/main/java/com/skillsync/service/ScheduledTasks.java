// src/main/java/com/skillsync/service/ScheduledTasks.java
package com.skillsync.service;

import com.skillsync.repository.ProgressRepository;
import com.skillsync.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.ZoneId;
import java.util.List;

@Component
public class ScheduledTasks {

    private final Logger log = LoggerFactory.getLogger(ScheduledTasks.class);
    private final ProgressBusinessService progressBusinessService;
    private final UserRepository userRepository; // to get user ids

    public ScheduledTasks(ProgressBusinessService progressBusinessService,
                          UserRepository userRepository) {
        this.progressBusinessService = progressBusinessService;
        this.userRepository = userRepository;
    }

    /**
     * Runs daily at 00:05 Asia/Kolkata (IST) and marks overdue progress as MISSED.
     * Cron format: second, minute, hour, day, month, day-of-week
     */
    @Scheduled(cron = "0 5 0 * * *", zone = "Asia/Kolkata")
    public void markMissedDaily() {
        log.info("ScheduledTasks.markMissedDaily - starting missed detection job");
        List<Long> userIds = userRepository.findAll()
                .stream()
                .map(u -> u.getId())
                .toList();

        ZoneId zone = ZoneId.of("Asia/Kolkata");
        for (Long userId : userIds) {
            try {
                progressBusinessService.applyMissed(userId, zone);
            } catch (Exception ex) {
                log.error("Error marking missed for user {}: {}", userId, ex.getMessage(), ex);
            }
        }
        log.info("ScheduledTasks.markMissedDaily - completed missed detection job for {} users", userIds.size());
    }
}
