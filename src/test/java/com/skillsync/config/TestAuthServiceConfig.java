package com.skillsync.config;

import com.skillsync.dto.LoginRequest;
import com.skillsync.dto.LoginResponse;
import com.skillsync.service.AuthService;
import org.mockito.Mockito;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;

/**
 * Test-only AuthService mock used by integration tests.
 * - login(...) returns a deterministic access + refresh token pair
 * - refresh(oldRefreshToken) returns a rotated token pair
 *
 * Keep this class under src/test so it never affects production.
 */
@TestConfiguration
public class TestAuthServiceConfig {

    @Bean
    public AuthService authService() {
        AuthService mock = Mockito.mock(AuthService.class);

        // login(...) -> return predictable tokens
        Mockito.when(mock.login(Mockito.any(LoginRequest.class)))
                .thenAnswer(inv -> new LoginResponse("test-access-token", "test-refresh-token-1"));

        // refresh(...) -> return rotated tokens (must be present)
        Mockito.when(mock.refresh(Mockito.anyString()))
                .thenAnswer(inv -> new LoginResponse("test-access-token-rotated", "test-refresh-token-2"));

        // If other methods are used by tests, stub them here (no-op or deterministic)
        // e.g. Mockito.doNothing().when(mock).logout(Mockito.anyString());

        return mock;
    }
}
