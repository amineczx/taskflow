package com.amine.taskflow.member;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.amine.taskflow.support.AbstractIntegrationTest;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

class MemberIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private JdbcTemplate jdbc;

    @ParameterizedTest
    @ValueSource(strings = {"VIEWER", "MEMBER"})
    void viewersAndMembersManageNobody(String role) throws Exception {
        TestUser owner = register();
        long id = createWorkspace(owner);
        TestUser user = join(owner, id, role);
        String base = "/api/workspaces/" + id;

        mockMvc.perform(as(user, get(base + "/members"))).andExpect(status().isOk());
        mockMvc.perform(as(user, jsonPost(base + "/invitations",
                Map.of("email", "x@taskflow.test", "role", "MEMBER")))).andExpect(status().isForbidden());
        mockMvc.perform(as(user, get(base + "/invitations"))).andExpect(status().isForbidden());
        mockMvc.perform(as(user, withJson(patch(base + "/members/" + owner.id()), Map.of("role", "VIEWER"))))
                .andExpect(status().isForbidden());
        mockMvc.perform(as(user, delete(base + "/members/" + owner.id()))).andExpect(status().isForbidden());
    }

    @Test
    void anAdminInvitesButDoesNotChangeRoles() throws Exception {
        TestUser owner = register();
        long id = createWorkspace(owner);
        TestUser admin = join(owner, id, "ADMIN");
        TestUser viewer = join(admin, id, "VIEWER");

        mockMvc.perform(as(admin, withJson(patch("/api/workspaces/" + id + "/members/" + viewer.id()),
                Map.of("role", "ADMIN")))).andExpect(status().isForbidden());
        mockMvc.perform(as(owner, withJson(patch("/api/workspaces/" + id + "/members/" + viewer.id()),
                        Map.of("role", "MEMBER"))))
                .andExpect(jsonPath("$.role").value("MEMBER"));
    }

    @Test
    void theLastOwnerCannotLeaveNorStepDown() throws Exception {
        TestUser owner = register();
        long id = createWorkspace(owner);
        TestUser member = join(owner, id, "MEMBER");
        String self = "/api/workspaces/" + id + "/members/" + owner.id();

        mockMvc.perform(as(owner, delete(self))).andExpect(status().isConflict());
        mockMvc.perform(as(owner, withJson(patch(self), Map.of("role", "ADMIN"))))
                .andExpect(status().isConflict());

        mockMvc.perform(as(owner, withJson(patch("/api/workspaces/" + id + "/members/" + member.id()),
                Map.of("role", "OWNER")))).andExpect(status().isOk());
        mockMvc.perform(as(owner, delete(self))).andExpect(status().isNoContent());
    }

    @Test
    void aMemberCanLeave() throws Exception {
        TestUser owner = register();
        long id = createWorkspace(owner);
        TestUser viewer = join(owner, id, "VIEWER");

        mockMvc.perform(as(viewer, delete("/api/workspaces/" + id + "/members/" + viewer.id())))
                .andExpect(status().isNoContent());
        mockMvc.perform(as(viewer, get("/api/workspaces/" + id))).andExpect(status().isNotFound());
    }

    @Test
    void anInvitationIsPreviewedWithoutAccountButOnlyItsRecipientJoins() throws Exception {
        TestUser owner = register();
        long id = createWorkspace(owner);
        TestUser invited = register();
        TestUser other = register();
        String token = invite(owner, id, invited.email());

        mockMvc.perform(get("/api/invitations/" + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.workspaceName").value("Team"))
                .andExpect(jsonPath("$.role").value("MEMBER"));
        mockMvc.perform(as(other, post("/api/invitations/" + token + "/accept")))
                .andExpect(status().isForbidden());
        mockMvc.perform(as(invited, post("/api/invitations/" + token + "/accept")))
                .andExpect(jsonPath("$.workspaceId").value(id));
        mockMvc.perform(as(invited, post("/api/invitations/" + token + "/accept")))
                .andExpect(status().isGone());
    }

    @Test
    void anExpiredOrReplacedInvitationNoLongerWorks() throws Exception {
        TestUser owner = register();
        long id = createWorkspace(owner);
        TestUser invited = register();
        String first = invite(owner, id, invited.email());
        String second = invite(owner, id, invited.email().toUpperCase());

        mockMvc.perform(get("/api/invitations/" + first)).andExpect(status().isGone());
        jdbc.update("UPDATE invitations SET expires_at = now() - interval '1 second' WHERE workspace_id = ?", id);
        mockMvc.perform(as(invited, post("/api/invitations/" + second + "/accept")))
                .andExpect(status().isGone());
        mockMvc.perform(get("/api/invitations/unknown")).andExpect(status().isNotFound());
    }

    @Test
    void ownershipCannotBeInvitedAndMembersAreNotInvitedTwice() throws Exception {
        TestUser owner = register();
        long id = createWorkspace(owner);
        String url = "/api/workspaces/" + id + "/invitations";

        mockMvc.perform(as(owner, jsonPost(url, Map.of("email", "x@taskflow.test", "role", "OWNER"))))
                .andExpect(status().isBadRequest());
        mockMvc.perform(as(owner, jsonPost(url, Map.of("email", owner.email(), "role", "MEMBER"))))
                .andExpect(status().isConflict());
    }

    private String invite(TestUser admin, long workspaceId, String email) throws Exception {
        return json(mockMvc.perform(as(admin, jsonPost("/api/workspaces/" + workspaceId + "/invitations",
                        Map.of("email", email, "role", "MEMBER"))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString()).get("token").asText();
    }
}
