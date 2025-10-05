package com.skillsync.test;

import com.skillsync.service.AuditService;
import org.mockito.Mockito;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * Replacement for deprecated @MockBean usage.
 * Provides a Mockito mock of AuditService and a PasswordEncoder for tests.
 */
@TestConfiguration
public class TestMocksConfig {

    @Bean
    public AuditService auditService() {
        // Mockito.mock is now the recommended approach in test configuration
        return Mockito.mock(AuditService.class);
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
