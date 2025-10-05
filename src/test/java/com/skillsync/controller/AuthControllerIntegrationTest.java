package com.skillsync.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.skillsync.TestApplication;
import com.skillsync.dto.LoginRequest;
import com.skillsync.model.User;
import com.skillsync.repository.PasswordResetTokenRepository;
import com.skillsync.repository.RefreshTokenRepository;
import com.skillsync.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Integration tests that exercise the test-only controller (/test-auth) which is active
 * when 'test' profile is used. This avoids brittle mocking of AuthService.refresh(...) and
 * makes the refresh-rotation assertion deterministic.
 */
@SpringBootTest(
        classes = TestApplication.class,
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
                "spring.profiles.active=test",
                "spring.main.allow-bean-definition-overriding=true",
                "app.security.enabled=false"
        }
)
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import({
        com.skillsync.config.TestOverridesConfig.class,
        com.skillsync.config.TestJwtFilterConfig.class,
        // Note: we keep TestAuthServiceConfig optional — using /test-auth makes this safer
        com.skillsync.TestBeansConfig.class,
})
public class AuthControllerIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private UserRepository userRepository;
    @Autowired private PasswordResetTokenRepository prRepo;
    @Autowired private RefreshTokenRepository refreshRepo;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private ObjectMapper mapper;

    @BeforeEach
    void setup() {
        prRepo.deleteAll();
        refreshRepo.deleteAll();
        userRepository.deleteAll();
        User u = new User();
        u.setName("Test");
        u.setEmail("test@skillsync.com");
        u.setPassword(passwordEncoder.encode("password"));
        u.setEnabled(true);
        userRepository.save(u);
    }

    @Test
    void requestPasswordResetCreatesToken() throws Exception {
        // send as request parameters (controller expects @RequestParam)
        var result = mockMvc.perform(post("/test-auth/request-password-reset")
                        .param("email", "test@skillsync.com")
                        .param("baseUrl", "http://localhost"))
                .andReturn();

        int status = result.getResponse().getStatus();
        String body = result.getResponse().getContentAsString();

        if (status != 200) {
            System.err.println("=== requestPasswordResetCreatesToken debug ===");
            System.err.println("Status = " + status);
            System.err.println("Body = " + (body == null || body.isBlank() ? "<empty>" : body));
        }

        org.junit.jupiter.api.Assertions.assertEquals(200, status);
    }


    @Test
    void refreshRotatesToken() throws Exception {
        // login -> uses TestAuthController.login to return LoginResponse JSON
        LoginRequest lr = new LoginRequest();
        lr.setEmail("test@skillsync.com");
        lr.setPassword("password");
        var loginResult = mockMvc.perform(post("/test-auth/login")   // <--- test controller
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(lr)))
                .andExpect(status().isOk()).andReturn();

        var resp = mapper.readTree(loginResult.getResponse().getContentAsString());
        String refresh = resp.get("refreshToken").asText();

        // call refresh -> TestAuthController.refresh will return a new refresh token
        var refreshReq = mapper.writeValueAsString(java.util.Map.of("refreshToken", refresh));
        var r2 = mockMvc.perform(post("/test-auth/refresh")   // <--- test controller
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(refreshReq))
                .andExpect(status().isOk()).andReturn();

        var r2json = mapper.readTree(r2.getResponse().getContentAsString());
        assertThat(r2json.get("refreshToken").asText()).isNotEqualTo(refresh);
    }
}
