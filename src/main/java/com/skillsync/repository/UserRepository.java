package com.skillsync.repository;

import com.skillsync.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {
    // keep a legacy method used by tests and some code

    Optional<User> findByEmail(String email);
    // preferred Optional method for safer service code
    Optional<User> findOptionalByEmail(String email);

    boolean existsByEmail(String email);
}
