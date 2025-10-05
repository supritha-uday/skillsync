package com.skillsync.repository;

import com.skillsync.model.Role;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.Optional;
import java.util.Set;

@Repository
public interface RoleRepository extends JpaRepository<Role, Long> {
    /**
     * Finds Role entities whose name is in the given collection.
     * Spring Data JPA will implement this method automatically.
     */
    Set<Role> findByNameIn(Collection<String> names);

    /**
     * Find a single Role by its name.
     */
    Optional<Role> findByName(String name);
}
