package com.skillsync.service;

import com.skillsync.dto.UserCreateRequest;
import com.skillsync.dto.UserResponse;
import com.skillsync.model.User;
import com.skillsync.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder; // provided by SecurityConfig

    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    // --- register method matching controller signature ---
    public UserResponse register(UserCreateRequest req) {
        if (req == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "request body required");
        if (req.getEmail() == null || req.getEmail().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "email required");
        }
        if (req.getPassword() == null || req.getPassword().length() < 6) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "password must be at least 6 chars");
        }
        if (userRepository.existsByEmail(req.getEmail())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "email already exists");
        }

        User u = new User();
        u.setName(req.getName());
        u.setEmail(req.getEmail());
        u.setPassword(passwordEncoder.encode(req.getPassword()));

        User saved = userRepository.save(u);

        UserResponse out = new UserResponse();
        out.setId(saved.getId());
        out.setName(saved.getName());
        out.setEmail(saved.getEmail());
        return out;
    }

    public UserResponse getById(Long id) {
        User u = userRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "user not found"));
        UserResponse out = new UserResponse();
        out.setId(u.getId());
        out.setName(u.getName());
        out.setEmail(u.getEmail());
        return out;
    }

    /**
     * Change a user's password.
     * Verifies current password, enforces a minimum length on new password, then saves hashed new password.
     */
    public com.skillsync.dto.UserResponse changePassword(Long userId, com.skillsync.dto.PasswordChangeRequest req) {
        if (req == null) {
            throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.BAD_REQUEST, "request body required");
        }
        if (req.getNewPassword() == null || req.getNewPassword().length() < 6) {
            throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.BAD_REQUEST, "new password must be at least 6 characters");
        }
        // load user
        com.skillsync.model.User user = userRepository.findById(userId)
                .orElseThrow(() -> new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.NOT_FOUND, "user not found"));

        // verify current password provided
        if (req.getCurrentPassword() == null || !passwordEncoder.matches(req.getCurrentPassword(), user.getPassword())) {
            throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.FORBIDDEN, "current password is incorrect");
        }

        // disallow same password
        if (passwordEncoder.matches(req.getNewPassword(), user.getPassword())) {
            throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.BAD_REQUEST, "new password must be different from current password");
        }

        // set new hashed password and save
        user.setPassword(passwordEncoder.encode(req.getNewPassword()));
        userRepository.save(user);

        // return the standard UserResponse (no password)
        com.skillsync.dto.UserResponse out = new com.skillsync.dto.UserResponse();
        out.setId(user.getId());
        out.setName(user.getName());
        out.setEmail(user.getEmail());
        return out;
    }


}
