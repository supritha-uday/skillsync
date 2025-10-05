package com.skillsync.service;

import com.skillsync.model.Role;
import com.skillsync.model.User;
import com.skillsync.repository.RoleRepository;
import com.skillsync.repository.UserRepository;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * RoleService - manages assignment/removal/replacement of roles and logs role changes via AuditService.
 */
@Service
public class RoleService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final AuditService auditService;

    public RoleService(UserRepository userRepository,
                       RoleRepository roleRepository,
                       AuditService auditService) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.auditService = auditService;
    }

    // -------------------------
    // Assign/remove by roleId (safe primary path)
    // -------------------------
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public void assignRoleToUser(Long actorId, Long userId, Long roleId, String ip) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found id=" + userId));

        Role role = roleRepository.findById(roleId)
                .orElseThrow(() -> new IllegalArgumentException("Role not found id=" + roleId));

        Set<Role> roles = optionalRoleSet(user);

        // if already present, do nothing
        boolean already = roles.stream().anyMatch(r -> r.getId().equals(role.getId()));
        if (already) return;

        String oldRoles = roles.stream().map(Role::getName).sorted().collect(Collectors.joining(","));

        roles.add(role);
        user.setRoles(roles);
        userRepository.save(user);

        String newRoles = roles.stream().map(Role::getName).sorted().collect(Collectors.joining(","));
        auditService.logRoleChange(actorId, userId, oldRoles, newRoles, ip);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public void removeRoleFromUser(Long actorId, Long userId, Long roleId, String ip) {
        Role role = roleRepository.findById(roleId)
                .orElseThrow(() -> new IllegalArgumentException("Role not found id=" + roleId));

        // Prevent self-demotion: if actor == target and role is ADMIN -> reject
        if ("ROLE_ADMIN".equals(role.getName()) && actorId != null && actorId.equals(userId)) {
            throw new IllegalStateException("Self-demotion from ROLE_ADMIN is not allowed");
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found id=" + userId));

        Set<Role> roles = optionalRoleSet(user);
        String oldRoles = roles.stream().map(Role::getName).sorted().collect(Collectors.joining(","));

        boolean removed = roles.removeIf(r -> r.getId().equals(role.getId()));
        if (removed) {
            user.setRoles(roles);
            userRepository.save(user);
            String newRoles = roles.isEmpty() ? "" : roles.stream().map(Role::getName).sorted().collect(Collectors.joining(","));
            auditService.logRoleChange(actorId, userId, oldRoles, newRoles, ip);
        }
    }

    // -------------------------
    // Replace roles for a user (atomic)
    // -------------------------
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public void changeUserRoles(Long actorId, Long targetUserId, Set<String> newRoleNames, String ip) {
        // Prevent actor from removing their own ADMIN role:
        if (actorId != null && actorId.equals(targetUserId)) {
            boolean wouldRemoveAdmin = userRepository.findById(targetUserId).map(user -> {
                boolean hadAdmin = optionalRoleSet(user).stream().anyMatch(r -> "ROLE_ADMIN".equals(r.getName()));
                boolean willHaveAdmin = newRoleNames != null && newRoleNames.stream().anyMatch(n -> "ROLE_ADMIN".equals(n));
                return hadAdmin && !willHaveAdmin;
            }).orElse(false);
            if (wouldRemoveAdmin) {
                throw new IllegalStateException("Self-demotion from ROLE_ADMIN is not allowed");
            }
        }

        User user = userRepository.findById(targetUserId)
                .orElseThrow(() -> new IllegalArgumentException("user not found: " + targetUserId));

        Set<Role> currentRoles = optionalRoleSet(user);
        String oldRoles = currentRoles.stream().map(Role::getName).sorted().collect(Collectors.joining(","));

        Set<Role> newRoles;
        if (newRoleNames == null || newRoleNames.isEmpty()) {
            newRoles = Collections.emptySet();
        } else {
            newRoles = newRoleNames.stream()
                    .map(name -> roleRepository.findByName(name)
                            .orElseGet(() -> {
                                Role r = new Role();
                                r.setName(name);
                                return roleRepository.save(r);
                            }))
                    .collect(Collectors.toSet());
        }

        user.setRoles(newRoles);
        userRepository.save(user);

        String newRolesStr = newRoles.isEmpty() ? "" : newRoles.stream().map(Role::getName).sorted().collect(Collectors.joining(","));
        auditService.logRoleChange(actorId, targetUserId, oldRoles, newRolesStr, ip);
    }

    // -------------------------
    // Helpers
    // -------------------------
    private Set<Role> optionalRoleSet(User user) {
        Set<Role> roles = user.getRoles();
        if (roles == null) {
            roles = new HashSet<>();
            user.setRoles(roles);
        }
        return roles;
    }
}
