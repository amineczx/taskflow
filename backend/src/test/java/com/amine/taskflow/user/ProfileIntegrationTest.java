package com.amine.taskflow.user;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.amine.taskflow.support.AbstractIntegrationTest;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ProfileIntegrationTest extends AbstractIntegrationTest {

    @Test
    void usernameCanBeChangedUnlessTaken() throws Exception {
        TestUser user = register();
        TestUser other = register();

        mockMvc.perform(as(user, withJson(patch("/api/users/me"), Map.of("username", other.username()))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errors[0].field").value("username"));
        mockMvc.perform(as(user, withJson(patch("/api/users/me"), Map.of("username", "renamed_" + user.id()))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("renamed_" + user.id()));
    }

    @Test
    void changingThePasswordRevokesTheSessions() throws Exception {
        TestUser user = register();

        mockMvc.perform(as(user, withJson(put("/api/users/me/password"),
                        Map.of("currentPassword", "wrong-password-1", "newPassword", "another-password-2"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("currentPassword"));
        mockMvc.perform(as(user, withJson(put("/api/users/me/password"),
                        Map.of("currentPassword", PASSWORD, "newPassword", "another-password-2"))))
                .andExpect(status().isNoContent());

        mockMvc.perform(jsonPost("/api/auth/refresh", Map.of("refreshToken", user.refreshToken())))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(jsonPost("/api/auth/login",
                        Map.of("email", user.email(), "password", "another-password-2")).with(fromNewAddress()))
                .andExpect(status().isOk());
    }

    @Test
    void deletingTheAccountNeedsThePassword() throws Exception {
        TestUser user = register();

        mockMvc.perform(as(user, withJson(delete("/api/users/me"), Map.of("password", "wrong-password-1"))))
                .andExpect(status().isBadRequest());
        mockMvc.perform(as(user, withJson(delete("/api/users/me"), Map.of("password", PASSWORD))))
                .andExpect(status().isNoContent());

        mockMvc.perform(as(user, get("/api/auth/me"))).andExpect(status().isUnauthorized());
    }
}
