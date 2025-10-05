package com.skillsync;

import com.skillsync.security.JwtUtil;
import com.skillsync.service.CustomUserDetailsService;
import org.mockito.ArgumentMatchers;
import org.mockito.stubbing.Answer;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Map;
import java.util.HashMap;

import static org.mockito.Mockito.*;

@TestConfiguration
public class TestBeansConfig {

    @Bean
    @Primary
    public PasswordEncoder testPasswordEncoder() {
        // Use BCrypt to better reflect production behavior. If you prefer no-op, replace with NoOpPasswordEncoder.
        return new BCryptPasswordEncoder();
    }

    @Bean
    public JwtUtil jwtUtil() {
        JwtUtil jwt = mock(JwtUtil.class);
        // Keep validateToken true so security checks that rely on it pass during tests
        when(jwt.validateToken(ArgumentMatchers.anyString())).thenAnswer(invocation -> {
            Object arg = invocation.getArgument(0);
            if (arg == null) return false;
            String token = arg.toString();
            // allow tokens with or without "Bearer " prefix
            token = token.startsWith("Bearer ") ? token.substring(7) : token;
            return switch (token) {
                case "admin-token", "user-token", "valid-token" -> true;
                default -> false;
            };
        });

        // Map tokens to usernames. Add tokens your tests use here.
        when(jwt.getUsernameFromToken(ArgumentMatchers.anyString())).thenAnswer((Answer<String>) invocation -> {
            Object arg = invocation.getArgument(0);
            if (arg == null) return "zaza@example.com";
            String token = arg.toString();
            token = token.startsWith("Bearer ") ? token.substring(7) : token;
            return switch (token) {
                case "admin-token" -> "zaza@example.com";  // admin
                case "test-token" -> "bob@example.com";

                case "user-token" -> "bob@example.com";    // normal user
                case "valid-token" -> "integration.bob@example.com"; // used by some tests
                default -> "bob@example.com";
            };
        });

        return jwt;
    }

    @Bean
    @Primary
    public CustomUserDetailsService customUserDetailsService() {
        CustomUserDetailsService svc = mock(CustomUserDetailsService.class);

        UserDetails adminDetails = org.springframework.security.core.userdetails.User
                .withUsername("zaza@example.com")
                .password("unused")
                .authorities(List.of(new SimpleGrantedAuthority("ROLE_ADMIN"), new SimpleGrantedAuthority("ROLE_USER")))
                .accountExpired(false).accountLocked(false).credentialsExpired(false).disabled(false)
                .build();

        UserDetails userDetails = org.springframework.security.core.userdetails.User
                .withUsername("bob@example.com")
                .password("unused")
                .authorities(List.of(new SimpleGrantedAuthority("ROLE_USER")))
                .accountExpired(false).accountLocked(false).credentialsExpired(false).disabled(false)
                .build();

        try {
            when(svc.loadUserByUsername(eq("zaza@example.com"))).thenReturn(adminDetails);
            when(svc.loadUserByUsername(eq("bob@example.com"))).thenReturn(userDetails);
            when(svc.loadUserByUsername(anyString())).thenAnswer(invocation -> {
                String username = invocation.getArgument(0);
                if ("zaza@example.com".equals(username)) return adminDetails;
                if ("bob@example.com".equals(username)) return userDetails;
                return userDetails;
            });
        } catch (Exception e) {
            throw new RuntimeException(e);
        }

        return svc;
    }
}
