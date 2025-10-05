package com.skillsync.service;

import com.skillsync.dto.ActivityDTO;
import com.skillsync.mapper.ActivityMapper;
import com.skillsync.model.Activity;
import com.skillsync.model.User;
import com.skillsync.repository.ActivityRepository;
import com.skillsync.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class ActivityService {

    private final ActivityRepository activityRepository;
    private final UserRepository userRepository;

    public ActivityService(ActivityRepository activityRepository, UserRepository userRepository) {
        this.activityRepository = activityRepository;
        this.userRepository = userRepository;
    }

    public Activity createActivity(Long userId, Activity activity) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found: " + userId));
        activity.setUser(user);
        if (activity.getCreatedAt() == null) activity.setCreatedAt(LocalDateTime.now());
        activity.setUpdatedAt(LocalDateTime.now());
        if (activity.getStatus() == null) activity.setStatus(com.skillsync.model.ActivityStatus.NOT_STARTED);
        return activityRepository.save(activity);
    }

    public List<Activity> getActivitiesByUser(Long userId) {
        return activityRepository.findByUserId(userId);
    }

    public Activity createActivity(Activity activity) {
        if (activity.getCreatedAt() == null) activity.setCreatedAt(LocalDateTime.now());
        activity.setUpdatedAt(LocalDateTime.now());
        if (activity.getStatus() == null) activity.setStatus(com.skillsync.model.ActivityStatus.NOT_STARTED);
        return activityRepository.save(activity);
    }

    public Activity findById(Long id) {
        return activityRepository.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Activity not found: " + id));
    }
}
