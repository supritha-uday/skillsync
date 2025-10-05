package com.skillsync.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Test configuration that provides a no-op "jwtFilter" bean to replace the real JwtFilter during tests.
 */
@TestConfiguration
public class TestJwtFilterConfig {

    @Bean(name = "jwtFilter")
    @Primary
    public OncePerRequestFilter jwtFilter() {
        return new OncePerRequestFilter() {
            @Override
            protected void doFilterInternal(
                    HttpServletRequest request,
                    HttpServletResponse response,
                    FilterChain filterChain) throws ServletException, IOException {
                // Allow all test requests to pass through
                filterChain.doFilter(request, response);
            }
        };
    }
}
