package com.amine.taskflow.workspace;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.amine.taskflow.support.AbstractIntegrationTest;
import java.util.Map;
import org.junit.jupiter.api.Test;

class WorkspaceIntegrationTest extends AbstractIntegrationTest {

    @Test
    void theCreatorOwnsTheWorkspaceAndSeesItInTheirList() throws Exception {
        TestUser owner = register();
        long id = createWorkspace(owner);

        mockMvc.perform(as(owner, get("/api/workspaces")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].id").value(id))
                .andExpect(jsonPath("$.content[0].role").value("OWNER"))
                .andExpect(jsonPath("$.content[0].memberCount").value(1));
    }

    @Test
    void pageSizeIsCappedAndSortIsRestricted() throws Exception {
        TestUser owner = register();

        mockMvc.perform(as(owner, get("/api/workspaces?size=500")))
                .andExpect(jsonPath("$.size").value(50));
        mockMvc.perform(as(owner, get("/api/workspaces?sort=passwordHash")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("sort"));
    }

    @Test
    void aStrangerCannotEvenTellThatAWorkspaceExists() throws Exception {
        long id = createWorkspace(register());
        TestUser stranger = register();

        mockMvc.perform(as(stranger, get("/api/workspaces/" + id))).andExpect(status().isNotFound());
        mockMvc.perform(as(stranger, delete("/api/workspaces/" + id))).andExpect(status().isNotFound());
    }

    @Test
    void onlyAnOwnerRenamesOrDeletes() throws Exception {
        TestUser owner = register();
        long id = createWorkspace(owner);
        TestUser admin = join(owner, id, "ADMIN");

        mockMvc.perform(as(admin, withJson(patch("/api/workspaces/" + id), Map.of("name", "Mine"))))
                .andExpect(status().isForbidden());
        mockMvc.perform(as(admin, delete("/api/workspaces/" + id))).andExpect(status().isForbidden());
        mockMvc.perform(as(owner, withJson(patch("/api/workspaces/" + id), Map.of("name", "Renamed"))))
                .andExpect(jsonPath("$.name").value("Renamed"));
        mockMvc.perform(as(owner, delete("/api/workspaces/" + id))).andExpect(status().isNoContent());
        mockMvc.perform(as(admin, get("/api/workspaces/" + id))).andExpect(status().isNotFound());
    }

    @Test
    void ownershipCanBeTransferred() throws Exception {
        TestUser owner = register();
        long id = createWorkspace(owner);
        TestUser member = join(owner, id, "MEMBER");

        mockMvc.perform(as(owner, jsonPost("/api/workspaces/" + id + "/transfer", Map.of("userId", member.id()))))
                .andExpect(status().isNoContent());

        mockMvc.perform(as(member, get("/api/workspaces/" + id))).andExpect(jsonPath("$.role").value("OWNER"));
        mockMvc.perform(as(owner, get("/api/workspaces/" + id))).andExpect(jsonPath("$.role").value("ADMIN"));
    }

    @Test
    void deletingTheOnlyOwnerOfASharedWorkspaceIsRefused() throws Exception {
        TestUser owner = register();
        long shared = createWorkspace(owner);
        TestUser member = join(owner, shared, "MEMBER");

        mockMvc.perform(as(owner, withJson(delete("/api/users/me"), Map.of("password", PASSWORD))))
                .andExpect(status().isConflict());

        mockMvc.perform(as(owner, jsonPost("/api/workspaces/" + shared + "/transfer",
                Map.of("userId", member.id())))).andExpect(status().isNoContent());
        mockMvc.perform(as(owner, withJson(delete("/api/users/me"), Map.of("password", PASSWORD))))
                .andExpect(status().isNoContent());
        mockMvc.perform(as(member, get("/api/workspaces/" + shared)))
                .andExpect(jsonPath("$.memberCount").value(1));
    }
}
