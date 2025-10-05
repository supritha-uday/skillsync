package com.skillsync.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.skillsync.TestBeansConfig;
import com.skillsync.model.User;
import com.skillsync.repository.UserRepository;
import com.skillsync.dto.LoginResponse;
import com.skillsync.dto.LoginRequest;
import com.skillsync.service.AuthService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

/**
 * Auth controller tests: create user directly using repository and PasswordEncoder.
 * Provides a test-only AuthService mock so login behavior is deterministic.
 */
@ActiveProfiles("test")
@SpringBootTest
@AutoConfigureMockMvc
@Import({ com.skillsync.test.TestMocksConfig.class, com.skillsync.TestBeansConfig.class, AuthControllerTest.MockAuthServiceConfig.class })
public class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder; // provided by TestMocksConfig

    @Autowired
    private ObjectMapper objectMapper;

    private final String email = "integration.bob@example.com";
    private final String plainPassword = "correct-password";

    @BeforeEach
    public void setup() {
        userRepository.deleteAll();

        // Create user directly in DB, encoding password exactly like the app does.
        User u = new User();
        u.setName("Integration Bob");
        u.setEmail(email);
        u.setPassword(passwordEncoder.encode(plainPassword));
        u.setEnabled(true);
        userRepository.save(u);
    }

    /**
     * Test-only AuthService mock: returns LoginResponse only for the exact test credentials,
     * otherwise throws to simulate invalid credentials (controller returns 401).
     */
    @TestConfiguration
    static class MockAuthServiceConfig {
        @Bean
        public AuthService authService() {
            AuthService mock = Mockito.mock(AuthService.class);

            Mockito.when(mock.login(Mockito.any(LoginRequest.class))).thenAnswer(invocation -> {
                LoginRequest req = invocation.getArgument(0);
                if (req != null && "integration.bob@example.com".equals(req.getEmail())
                        && "correct-password".equals(req.getPassword())) {
                    return new LoginResponse("test-access-token", "test-refresh-token");
                }
                throw new RuntimeException("invalid credentials");
            });

            // for refresh/logout/signup/etc you can add more stubbing if needed
            return mock;
        }
    }

    @Test
    public void login_shouldReturn401WithInvalidCredentials() throws Exception {
        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf())
                        .content(objectMapper.writeValueAsString(
                                java.util.Map.of("email", email, "password", "wrongpass")
                        )))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isUnauthorized());
    }

    @Test
    public void login_shouldReturn200WithValidCredentials() throws Exception {
        var reqBody = objectMapper.writeValueAsString(java.util.Map.of("email", email, "password", plainPassword));

        var result = mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf())
                        .content(reqBody))
                .andReturn();

        int status = result.getResponse().getStatus();
        String body = result.getResponse().getContentAsString();

        if (status != 200) {
            System.err.println("=== AuthControllerTest debug ===");
            System.err.println("Status: " + status);
            System.err.println("Response body: " + body);
        }

        org.junit.jupiter.api.Assertions.assertEquals(200, status, "Expected 200 OK from login; response body printed to stderr for debugging: " + body);

        // assert the mocked response shape contains the accessToken
        org.assertj.core.api.Assertions.assertThat(body).contains("\"accessToken\"");
    }
}
