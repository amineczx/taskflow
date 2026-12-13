package com.amine.taskflow.board;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.amine.taskflow.support.AbstractIntegrationTest;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

class BoardPermissionIntegrationTest extends AbstractIntegrationTest {

    private record Fixture(TestUser owner, long workspace, long board, long list, long card, long label,
            long item) {
    }

    @Test
    void aViewerReadsEverythingButModifiesNothing() throws Exception {
        Fixture f = fixture();
        TestUser viewer = join(f.owner(), f.workspace(), "VIEWER");

        mockMvc.perform(as(viewer, get("/api/boards/" + f.board())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("VIEWER"));
        mockMvc.perform(as(viewer, get("/api/cards/" + f.card()))).andExpect(status().isOk());

        List<MockHttpServletRequestBuilder> writes = new ArrayList<>(adminWrites(f));
        writes.addAll(memberWrites(f));
        for (MockHttpServletRequestBuilder write : writes) {
            mockMvc.perform(as(viewer, write)).andExpect(status().isForbidden());
        }
    }

    @Test
    void aMemberWorksOnCardsButNotOnTheStructure() throws Exception {
        Fixture f = fixture();
        TestUser member = join(f.owner(), f.workspace(), "MEMBER");

        for (MockHttpServletRequestBuilder write : adminWrites(f)) {
            mockMvc.perform(as(member, write)).andExpect(status().isForbidden());
        }
        for (MockHttpServletRequestBuilder write : memberWrites(f)) {
            mockMvc.perform(as(member, write)).andExpect(status().is2xxSuccessful());
        }
    }

    @Test
    void aStrangerSeesNothing() throws Exception {
        Fixture f = fixture();
        TestUser stranger = register();

        mockMvc.perform(as(stranger, get("/api/boards/" + f.board()))).andExpect(status().isNotFound());
        mockMvc.perform(as(stranger, get("/api/cards/" + f.card()))).andExpect(status().isNotFound());
        mockMvc.perform(as(stranger, delete("/api/cards/" + f.card()))).andExpect(status().isNotFound());
        mockMvc.perform(as(stranger, get("/api/boards/recent")))
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void anArchivedBoardIsReadOnlyAndLeavesTheRecentOnes() throws Exception {
        Fixture f = fixture();

        mockMvc.perform(as(f.owner(), post("/api/boards/" + f.board() + "/archive")))
                .andExpect(jsonPath("$.archived").value(true));

        mockMvc.perform(as(f.owner(), jsonPost("/api/lists/" + f.list() + "/cards", Map.of("title", "No"))))
                .andExpect(status().isConflict());
        mockMvc.perform(as(f.owner(), get("/api/boards/recent"))).andExpect(jsonPath("$.totalElements").value(0));
        mockMvc.perform(as(f.owner(), get("/api/workspaces/" + f.workspace() + "/boards?archived=true")))
                .andExpect(jsonPath("$.totalElements").value(1));
        mockMvc.perform(as(f.owner(), post("/api/boards/" + f.board() + "/restore")))
                .andExpect(status().isOk());
    }

    @Test
    void deletingABoardRemovesWhatItContains() throws Exception {
        Fixture f = fixture();

        mockMvc.perform(as(f.owner(), delete("/api/boards/" + f.board()))).andExpect(status().isNoContent());

        mockMvc.perform(as(f.owner(), get("/api/cards/" + f.card()))).andExpect(status().isNotFound());
    }

    private Fixture fixture() throws Exception {
        TestUser owner = register();
        long workspace = createWorkspace(owner);
        long board = createBoard(owner, workspace);
        long list = createList(owner, board, "To do");
        long card = createCard(owner, list, "First");
        long label = create(owner, "/api/boards/" + board + "/labels", Map.of("name", "Bug", "color", "#ef4444"));
        long item = create(owner, "/api/cards/" + card + "/checklist", Map.of("text", "Step"));
        return new Fixture(owner, workspace, board, list, card, label, item);
    }

    /** Every route that changes the structure of a board. */
    private List<MockHttpServletRequestBuilder> adminWrites(Fixture f) throws Exception {
        Map<String, String> board = Map.of("title", "Other", "color", "#000000");
        return List.of(
                jsonPost("/api/workspaces/" + f.workspace() + "/boards", board),
                withJson(patch("/api/boards/" + f.board()), board),
                post("/api/boards/" + f.board() + "/archive"),
                delete("/api/boards/" + f.board()),
                jsonPost("/api/boards/" + f.board() + "/lists", Map.of("title", "New")),
                withJson(patch("/api/lists/" + f.list()), Map.of("title", "New")),
                withJson(put("/api/lists/" + f.list() + "/position"), Map.of()),
                delete("/api/lists/" + f.list()),
                jsonPost("/api/boards/" + f.board() + "/labels", Map.of("name", "New", "color", "#000000")),
                withJson(patch("/api/labels/" + f.label()), Map.of("name", "New", "color", "#000000")),
                delete("/api/labels/" + f.label()));
    }

    /** Every route that changes a card, in an order in which each still has its target. */
    private List<MockHttpServletRequestBuilder> memberWrites(Fixture f) throws Exception {
        String card = "/api/cards/" + f.card();
        return List.of(
                jsonPost("/api/lists/" + f.list() + "/cards", Map.of("title", "Second")),
                withJson(put(card), Map.of("title", "Edited", "version", 0)),
                withJson(put(card + "/position"), Map.of("listId", f.list())),
                put(card + "/labels/" + f.label()),
                delete(card + "/labels/" + f.label()),
                jsonPost(card + "/checklist", Map.of("text", "More")),
                withJson(patch("/api/checklist/" + f.item()), Map.of("done", true)),
                delete("/api/checklist/" + f.item()),
                post(card + "/archive"),
                post(card + "/restore"),
                delete(card));
    }
}
