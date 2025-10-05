package com.skillsync.security;

import com.skillsync.model.User;
import com.skillsync.model.Role;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;
import java.util.stream.Collectors;

public class CustomUserDetails implements UserDetails {

    private final User user;
    private final List<GrantedAuthority> authorities;

    public CustomUserDetails(User user) {
        this.user = user;
        // Map role names — assume roles in DB are stored WITHOUT "ROLE_" prefix (e.g. "MANAGER", "ADMIN")
        this.authorities = user.getRoles().stream()
                .map(Role::getName)
                .map(rn -> rn.startsWith("ROLE_") ? rn : "ROLE_" + rn)
                .map(SimpleGrantedAuthority::new)
                .collect(Collectors.toList());
    }

    @Override public Collection<? extends GrantedAuthority> getAuthorities() { return authorities; }
    @Override public String getPassword() { return user.getPassword(); }
    @Override public String getUsername() { return user.getEmail(); }
    @Override public boolean isAccountNonExpired() { return true; }
    @Override public boolean isAccountNonLocked() { return true; }
    @Override public boolean isCredentialsNonExpired() { return true; }
    @Override public boolean isEnabled() { return user.isEnabled(); }
}
