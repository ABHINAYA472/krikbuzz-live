
package com.krikbuzz.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.krikbuzz.auth.Role;
import com.krikbuzz.auth.User;
import com.krikbuzz.auth.UserRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.UUID;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthRoleTest {

    @Autowired
    MockMvc mvc;

    @Autowired
    UserRepository users;

    @Autowired
    PasswordEncoder encoder;

    @Autowired
    ObjectMapper mapper;

    private final String adminEmail = "admin-test@krikbuzz.com";
    private final String adminPassword = "AdminTest@2026Secure";

    @BeforeEach
    void createAdmin() {
        if (!users.existsByEmail(adminEmail)) {
            users.save(new User(
                adminEmail,
                encoder.encode(adminPassword),
                "Test Admin",
                Role.ADMIN
            ));
        }
    }

    @Test
    void fanCanSignupAndLogin() throws Exception {

        String email = "fan-" + UUID.randomUUID()
                + "@krikbuzz.com";

        String signup = """
            {
                "email": "%s",
                "password": "FanTest@2026",
                "name": "Test Fan"
            }
            """.formatted(email);

        mvc.perform(post("/api/auth/signup")
                .contentType(MediaType.APPLICATION_JSON)
                .content(signup))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.user.role").value("FAN"));

        String login = """
            {
                "email": "%s",
                "password": "FanTest@2026"
            }
            """.formatted(email);

        mvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(login))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.token").isNotEmpty())
            .andExpect(jsonPath("$.user.role").value("FAN"));
    }

    @Test
    void fanCannotAccessAdminEndpoint() throws Exception {

        String email = "fan-" + UUID.randomUUID()
                + "@krikbuzz.com";

        String signup = """
            {
                "email": "%s",
                "password": "FanTest@2026",
                "name": "Test Fan"
            }
            """.formatted(email);

        String response = mvc.perform(post("/api/auth/signup")
                .contentType(MediaType.APPLICATION_JSON)
                .content(signup))
            .andExpect(status().isCreated())
            .andReturn()
            .getResponse()
            .getContentAsString();

        String token = mapper.readTree(response)
                .path("token").asText();

        mvc.perform(get("/api/auth/admin-check")
                .header("Authorization", "Bearer " + token))
            .andExpect(status().isForbidden());
    }

    @Test
    void adminCanAccessAdminEndpoint() throws Exception {

        String login = """
            {
                "email": "%s",
                "password": "%s"
            }
            """.formatted(adminEmail, adminPassword);

        String response = mvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(login))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.user.role").value("ADMIN"))
            .andReturn()
            .getResponse()
            .getContentAsString();

        JsonNode json = mapper.readTree(response);
        String token = json.path("token").asText();

        mvc.perform(get("/api/auth/admin-check")
                .header("Authorization", "Bearer " + token))
            .andExpect(status().isOk())
            .andExpect(content().string(
                "Admin access verified successfully!"
            ));
    }
}
