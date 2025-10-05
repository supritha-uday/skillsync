package com.skillsync.service;

import com.skillsync.model.User;
import com.skillsync.repository.UserRepository;
import com.skillsync.security.CustomUserDetails;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CustomUserDetailsService implements UserDetailsService {

    @Autowired
    private UserRepository userRepository;

    @Transactional
    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        User user = userRepository.findOptionalByEmail(email)
                .orElseThrow(() -> new UsernameNotFoundException("User not found with email: " + email));

        // ensure roles are loaded (avoid lazy-init). With EAGER this is optional.
        user.getRoles().size();

        // Build authorities correctly: use role name as-is if it already contains ROLE_ prefix
        String[] authorities = user.getRoles().stream()
                .map(r -> {
                    String rn = r.getName();
                    return (rn != null && rn.startsWith("ROLE_")) ? rn : ("ROLE_" + rn);
                })
                .toArray(String[]::new);

        return org.springframework.security.core.userdetails.User.builder()
                .username(user.getEmail())
                .password(user.getPassword())
                .disabled(!user.isEnabled())
                .authorities(authorities)
                .build();
    }
}
