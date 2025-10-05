package com.skillsync;

import com.skillsync.model.Role;
import com.skillsync.model.User;
import com.skillsync.repository.RoleRepository;
import com.skillsync.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.HashSet;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Integration tests for role-change endpoints.
 *
 * NOTE: Uses a nested @TestConfiguration to enable method security only for this test
 * to avoid circular @Import issues.
 */
@ActiveProfiles("test")
@SpringBootTest
@AutoConfigureMockMvc
@Import({ TestBeansConfig.class }) // keep TestBeansConfig here
public class RoleChangeIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RoleRepository roleRepository;

    private User adminUser;
    private User normalUser;
    private Role roleAdmin;
    private Role roleUser;

    @BeforeEach
    public void setup() {
        // clean DB
        userRepository.deleteAll();
        roleRepository.deleteAll();

        // create persistent roles
        roleAdmin = new Role();
        roleAdmin.setName("ROLE_ADMIN");
        roleAdmin = roleRepository.save(roleAdmin);

        roleUser = new Role();
        roleUser.setName("ROLE_USER");
        roleUser = roleRepository.save(roleUser);

        // create admin user and attach roles (actor resolution uses email)
        adminUser = new User();
        adminUser.setName("Admin");
        adminUser.setEmail("zaza@example.com");
        adminUser.setPassword("pwd");
        adminUser.setEnabled(true);
        adminUser.setRoles(new HashSet<>());
        adminUser.getRoles().add(roleAdmin);
        adminUser.getRoles().add(roleUser);
        adminUser = userRepository.save(adminUser);

        // create normal user with ROLE_USER only
        normalUser = new User();
        normalUser.setName("Bob");
        normalUser.setEmail("bob@example.com");
        normalUser.setPassword("pwd");
        normalUser.setEnabled(true);
        normalUser.setRoles(new HashSet<>());
        normalUser.getRoles().add(roleUser);
        normalUser = userRepository.save(normalUser);
    }

    @Test
    public void adminCanChangeRoles() throws Exception {
        Long targetUserId = normalUser.getId();

        mockMvc.perform(post("/admin/users/{id}/roles", targetUserId)
                        .with(user("zaza@example.com").authorities(
                                new SimpleGrantedAuthority("ROLE_ADMIN"),
                                new SimpleGrantedAuthority("ROLE_USER")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"roles\":[\"ROLE_ADMIN\"]}"))
                .andExpect(status().isOk());
    }

    @Test
    public void nonAdminCannotChangeRoles() throws Exception {
        Long targetUserId = normalUser.getId();

        mockMvc.perform(post("/admin/users/{id}/roles", targetUserId)
                        .with(user("bob@example.com").authorities(
                                new SimpleGrantedAuthority("ROLE_USER")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"roles\":[\"ROLE_ADMIN\"]}"))
                .andDo(print())                  // <-- add this
                .andExpect(status().isForbidden());
    }
    /**
     * Nested test configuration that enables method security for this test class only.
     * Using a nested @TestConfiguration avoids circular @Import problems.
     */
    @TestConfiguration(proxyBeanMethods = false)
    @EnableMethodSecurity
    static class NestedEnableMethodSecurity {
        // intentionally empty — enables @PreAuthorize for this test context only
    }
}
