package com.skillsync;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
public class AdminRoleChangeE2E {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;

    private String loginAndGetToken(String username, String password) throws Exception {
        var res = mvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of("username", username, "password", password))))
                .andReturn().getResponse().getContentAsString();
        Map body = mapper.readValue(res, Map.class);
        return (String) (body.getOrDefault("accessToken", body.get("token")));
    }

    @Test
    void nonAdminCannotChangeRoles() throws Exception {
        String token = loginAndGetToken("nonadmin@example.com", "userpass");
        var body = Map.of("actorId", 2, "roles", java.util.List.of("ROLE_MANAGER"));
        mvc.perform(post("/admin/users/1/roles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", "Bearer " + token)
                        .content(mapper.writeValueAsString(body)))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminCanChangeRoles() throws Exception {
        String token = loginAndGetToken("admin@example.com", "adminpass");
        var body = Map.of("actorId", 1, "roles", java.util.List.of("ROLE_MANAGER"));
        mvc.perform(post("/admin/users/1/roles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", "Bearer " + token)
                        .content(mapper.writeValueAsString(body)))
                .andExpect(status().isOk());
    }
}
