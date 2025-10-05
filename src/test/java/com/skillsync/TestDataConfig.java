package com.skillsync;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.security.crypto.password.NoOpPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

@TestConfiguration
public class TestDataConfig {

    @Bean
    @Primary
    @SuppressWarnings("deprecation")
    public PasswordEncoder testPasswordEncoder() {
        // different bean name (method name) so it doesn't clash with SecurityConfig's bean name,
        // and @Primary so autowiring chooses it when a PasswordEncoder is required.
        return NoOpPasswordEncoder.getInstance();
    }
}
