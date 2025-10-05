package com.skillsync.integration;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.skillsync.service.RoleService;
import com.skillsync.test.TestMocksConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import({ TestMocksConfig.class, RoleSecurityIntegrationTest.MockRoleConfig.class })
public class RoleSecurityIntegrationTest {

    @Autowired
    MockMvc mockMvc;

    @Autowired
    ObjectMapper objectMapper;

    /**
     * Provide a mock RoleService so controller calls do not fail due to missing DB state
     * or validation inside service. This keeps the integration test focused on web/security mapping.
     */
    @TestConfiguration
    static class MockRoleConfig {
        @Bean
        public RoleService roleService() {
            return org.mockito.Mockito.mock(RoleService.class);
        }
    }

    @Test
    void adminCanChangeRoles() throws Exception {
        String payload = objectMapper.writeValueAsString(java.util.Map.of("roles", java.util.List.of("ROLE_MANAGER")));

        var result = mockMvc.perform(post("/admin/users/2/roles")
                        // set a principal with ROLE_ADMIN
                        .with(user("admin").roles("ADMIN"))
                        .with(csrf())
                        .contentType("application/json")
                        .content(payload))
                .andReturn();

        int status = result.getResponse().getStatus();
        String body = result.getResponse().getContentAsString();

        if (status != 200) {
            System.err.println("=== RoleSecurityIntegrationTest debug ===");
            System.err.println("Status: " + status);
            System.err.println("Response body: " + body);
        }

        org.junit.jupiter.api.Assertions.assertEquals(200, status, "Expected 200 OK from admin role change");
    }

    @Test
    void nonAdminForbidden() throws Exception {
        String payload = objectMapper.writeValueAsString(java.util.Map.of("roles", java.util.List.of("ROLE_MANAGER")));

        var result = mockMvc.perform(post("/admin/users/2/roles")
                        .with(user("plainuser").roles("USER"))
                        .with(csrf())
                        .contentType("application/json")
                        .content(payload))
                .andReturn();

        int status = result.getResponse().getStatus();
        String body = result.getResponse().getContentAsString();

        if (status != 403) {
            System.err.println("=== RoleSecurityIntegrationTest (nonAdmin) debug ===");
            System.err.println("Status: " + status);
            System.err.println("Response body: " + body);
        }

        org.junit.jupiter.api.Assertions.assertEquals(403, status, "Expected 403 Forbidden for non-admin");
    }
}
