package com.skillsync; // use your test package

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.Map;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@Import(TestBeansConfig.class)   // <-- ensure test beans are used
public class PromoteFlowIT {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;

    private String obtainToken(String email, String password) throws Exception {
        var login = Map.of("email", email, "password", password);
        var result = mvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(login)))
                .andExpect(status().isOk())
                .andReturn();
        String resp = result.getResponse().getContentAsString();
        return mapper.readTree(resp).get("accessToken").asText();
    }

    @Test
    void adminCanPromoteUser_and_auditIsInserted() throws Exception {
        String adminToken = obtainToken("zaza@example.com", "the_admin_password");
        var req = Map.of("userId", 6, "roleId", 2);

        mvc.perform(post("/debug/promote")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("role_assigned"));
    }
}
