package com.amine.taskflow.support;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.testcontainers.containers.PostgreSQLContainer;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public abstract class AbstractIntegrationTest {

    protected static final String PASSWORD = "secret-password-1";

    private static final AtomicInteger SEQUENCE = new AtomicInteger();

    // one container for the whole test run, started once and removed by Testcontainers
    @ServiceConnection
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");

    static {
        POSTGRES.start();
    }

    @Autowired
    protected MockMvc mockMvc;

    @Autowired
    protected ObjectMapper objectMapper;

    public record TestUser(long id, String email, String username, String accessToken, String refreshToken) {

        public String bearer() {
            return "Bearer " + accessToken;
        }
    }

    /** Each test works with its own accounts, so the tests share the database without interfering. */
    protected TestUser register() throws Exception {
        String username = "user" + SEQUENCE.incrementAndGet() + "_" + System.nanoTime() % 100_000;
        String email = username + "@taskflow.test";
        JsonNode body = json(mockMvc.perform(jsonPost("/api/auth/register",
                        Map.of("email", email, "username", username, "password", PASSWORD)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString());
        return new TestUser(body.at("/user/id").asLong(), email, username,
                body.get("accessToken").asText(), body.get("refreshToken").asText());
    }

    protected long createWorkspace(TestUser owner) throws Exception {
        return json(mockMvc.perform(as(owner, jsonPost("/api/workspaces", Map.of("name", "Team"))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString()).get("id").asLong();
    }

    /** Creates an account and brings it into the workspace with the given role, through an invitation. */
    protected TestUser join(TestUser admin, long workspaceId, String role) throws Exception {
        TestUser user = register();
        String token = json(mockMvc.perform(as(admin, jsonPost("/api/workspaces/" + workspaceId + "/invitations",
                        Map.of("email", user.email(), "role", role))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString()).get("token").asText();
        mockMvc.perform(as(user, post("/api/invitations/" + token + "/accept")))
                .andExpect(status().isOk());
        return user;
    }

    protected long createBoard(TestUser admin, long workspaceId) throws Exception {
        return create(admin, "/api/workspaces/" + workspaceId + "/boards",
                Map.of("title", "Sprint", "color", "#2563eb"));
    }

    protected long createList(TestUser admin, long boardId, String title) throws Exception {
        return create(admin, "/api/boards/" + boardId + "/lists", Map.of("title", title));
    }

    protected long createCard(TestUser member, long listId, String title) throws Exception {
        return create(member, "/api/lists/" + listId + "/cards", Map.of("title", title));
    }

    /** Posts a resource and returns the id of what was created. */
    protected long create(TestUser user, String url, Object body) throws Exception {
        return json(mockMvc.perform(as(user, jsonPost(url, body)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString()).get("id").asLong();
    }

    protected MockHttpServletRequestBuilder jsonPost(String url, Object body) throws Exception {
        return withJson(post(url), body);
    }

    protected MockHttpServletRequestBuilder withJson(MockHttpServletRequestBuilder request, Object body)
            throws Exception {
        return request.contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(body));
    }

    protected MockHttpServletRequestBuilder as(TestUser user, MockHttpServletRequestBuilder request) {
        return request.header(HttpHeaders.AUTHORIZATION, user.bearer());
    }

    protected JsonNode json(String content) throws Exception {
        return objectMapper.readTree(content);
    }

    /** A client address of its own keeps a test out of the other tests' login rate limit. */
    protected static RequestPostProcessor fromNewAddress() {
        int n = SEQUENCE.incrementAndGet();
        return fromAddress("10.0." + (n / 250) + "." + (n % 250 + 1));
    }

    protected static RequestPostProcessor fromAddress(String address) {
        return request -> {
            request.setRemoteAddr(address);
            return request;
        };
    }
}
