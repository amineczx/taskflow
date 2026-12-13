package com.amine.taskflow.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.amine.taskflow.support.AbstractIntegrationTest;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.ResultActions;

class AuthIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void registerOpensASessionAndMeReturnsTheProfile() throws Exception {
        TestUser user = register();

        mockMvc.perform(as(user, get("/api/auth/me")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(user.email()))
                .andExpect(jsonPath("$.username").value(user.username()))
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
    }

    @Test
    void passwordsAndRefreshTokensAreNeverStoredInClear() throws Exception {
        TestUser user = register();

        assertThat(jdbc.queryForObject("SELECT password_hash FROM users WHERE id = ?", String.class, user.id()))
                .startsWith("$2");
        assertThat(jdbc.queryForList("SELECT token_hash FROM refresh_tokens WHERE user_id = ?", String.class,
                user.id())).doesNotContain(user.refreshToken()).allMatch(hash -> hash.length() == 64);
    }

    @Test
    void invalidRegistrationListsEveryFaultyField() throws Exception {
        mockMvc.perform(jsonPost("/api/auth/register",
                        Map.of("email", "nope", "username", "a b", "password", "short")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[*].field", containsInAnyOrder("email", "username", "password")))
                .andExpect(jsonPath("$.trace").doesNotExist());
    }

    @Test
    void duplicatedEmailIsAConflictOnThatField() throws Exception {
        TestUser user = register();

        mockMvc.perform(jsonPost("/api/auth/register",
                        Map.of("email", user.email().toUpperCase(), "username", "other_name", "password", PASSWORD)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errors[0].field").value("email"));
    }

    @Test
    void wrongPasswordAndUnknownEmailAreIndistinguishable() throws Exception {
        TestUser user = register();

        for (String email : new String[] {user.email(), "nobody@taskflow.test"}) {
            mockMvc.perform(jsonPost("/api/auth/login", Map.of("email", email, "password", "wrong-password-1"))
                            .with(fromNewAddress()))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.detail").value("Email ou mot de passe incorrect"));
        }
    }

    @Test
    void sixthLoginAttemptInAMinuteIsRejected() throws Exception {
        Map<String, String> credentials = Map.of("email", "nobody@taskflow.test", "password", "wrong-password-1");
        for (int attempt = 1; attempt <= 5; attempt++) {
            mockMvc.perform(jsonPost("/api/auth/login", credentials).with(fromAddress("192.0.2.1")))
                    .andExpect(status().isUnauthorized());
        }

        mockMvc.perform(jsonPost("/api/auth/login", credentials).with(fromAddress("192.0.2.1")))
                .andExpect(status().isTooManyRequests())
                .andExpect(header().exists("Retry-After"));
        mockMvc.perform(jsonPost("/api/auth/login", credentials).with(fromAddress("192.0.2.2")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void refreshRotatesTheToken() throws Exception {
        TestUser user = register();

        String next = json(refresh(user.refreshToken()).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString()).get("refreshToken").asText();

        assertThat(next).isNotEqualTo(user.refreshToken());
        refresh(next).andExpect(status().isOk());
    }

    @Test
    void reusingARotatedTokenRevokesEverySession() throws Exception {
        TestUser user = register();
        String otherDevice = json(mockMvc.perform(jsonPost("/api/auth/login",
                        Map.of("email", user.email(), "password", PASSWORD)).with(fromNewAddress()))
                .andReturn().getResponse().getContentAsString()).get("refreshToken").asText();
        String next = json(refresh(user.refreshToken()).andReturn().getResponse().getContentAsString())
                .get("refreshToken").asText();

        refresh(user.refreshToken()).andExpect(status().isUnauthorized());

        refresh(next).andExpect(status().isUnauthorized());
        refresh(otherDevice).andExpect(status().isUnauthorized());
    }

    @Test
    void logoutRevokesOnlyThatSession() throws Exception {
        TestUser user = register();
        String otherDevice = json(mockMvc.perform(jsonPost("/api/auth/login",
                        Map.of("email", user.email(), "password", PASSWORD)).with(fromNewAddress()))
                .andReturn().getResponse().getContentAsString()).get("refreshToken").asText();

        mockMvc.perform(jsonPost("/api/auth/logout", Map.of("refreshToken", user.refreshToken())))
                .andExpect(status().isNoContent());

        refresh(user.refreshToken()).andExpect(status().isUnauthorized());
        refresh(otherDevice).andExpect(status().isOk());
    }

    @Test
    void expiredTokenCannotBeRefreshed() throws Exception {
        TestUser user = register();
        jdbc.update("UPDATE refresh_tokens SET expires_at = now() - interval '1 second' WHERE user_id = ?",
                user.id());

        refresh(user.refreshToken()).andExpect(status().isUnauthorized());
    }

    @Test
    void protectedRoutesRejectMissingOrForgedTokens() throws Exception {
        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string("Content-Type", "application/problem+json"));
        mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer not.a.token"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void theFrontendOriginIsAllowedByCors() throws Exception {
        mockMvc.perform(options("/api/auth/login")
                        .header("Origin", "http://localhost:4200")
                        .header("Access-Control-Request-Method", "POST"))
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:4200"));
        mockMvc.perform(options("/api/auth/login")
                        .header("Origin", "http://evil.example")
                        .header("Access-Control-Request-Method", "POST"))
                .andExpect(status().isForbidden());
    }

    private ResultActions refresh(String token) throws Exception {
        return mockMvc.perform(jsonPost("/api/auth/refresh", Map.of("refreshToken", token)));
    }
}
