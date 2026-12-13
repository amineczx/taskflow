package com.amine.taskflow.card;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.amine.taskflow.support.AbstractIntegrationTest;
import com.fasterxml.jackson.databind.JsonNode;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.ResultActions;

class CardIntegrationTest extends AbstractIntegrationTest {

    private TestUser owner;
    private long workspace;
    private long board;
    private long todo;
    private long done;

    @BeforeEach
    void createBoardWithTwoLists() throws Exception {
        owner = register();
        workspace = createWorkspace(owner);
        board = createBoard(owner, workspace);
        todo = createList(owner, board, "To do");
        done = createList(owner, board, "Done");
    }

    @Test
    void cardsAreReorderedAndMovedBetweenLists() throws Exception {
        long a = createCard(owner, todo, "a");
        long b = createCard(owner, todo, "b");
        long c = createCard(owner, todo, "c");

        move(c, todo, null).andExpect(status().isOk());
        assertThat(titles(todo)).containsExactly("c", "a", "b");
        move(c, todo, a).andExpect(status().isOk());
        assertThat(titles(todo)).containsExactly("a", "c", "b");
        move(b, done, null).andExpect(status().isOk());
        assertThat(titles(todo)).containsExactly("a", "c");
        assertThat(titles(done)).containsExactly("b");
        move(a, done, c).andExpect(status().isConflict());
    }

    @Test
    void manyMovesIntoTheSameGapKeepTheOrder() throws Exception {
        createCard(owner, todo, "first");
        long x = createCard(owner, todo, "x");
        long y = createCard(owner, todo, "y");
        long first = cardsOf(todo).get(0).get("id").asLong();

        // each move halves the gap after the first card, until the list has to be renumbered
        for (int i = 0; i < 70; i++) {
            move(i % 2 == 0 ? y : x, todo, first).andExpect(status().isOk());
        }

        assertThat(titles(todo)).containsExactly("first", "x", "y");
    }

    @Test
    void listsAreReordered() throws Exception {
        mockMvc.perform(as(owner, withJson(put("/api/lists/" + done + "/position"), Map.of())))
                .andExpect(status().isOk());

        mockMvc.perform(as(owner, get("/api/boards/" + board)))
                .andExpect(jsonPath("$.lists[0].title").value("Done"))
                .andExpect(jsonPath("$.lists[1].title").value("To do"));
    }

    @Test
    void aStaleVersionIsAConflictCarryingTheCurrentState() throws Exception {
        long card = createCard(owner, todo, "Draft");
        update(card, Map.of("title", "Mine", "version", 0))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.version").value(1));

        update(card, Map.of("title", "Theirs", "version", 0))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.current.title").value("Mine"))
                .andExpect(jsonPath("$.current.version").value(1));
    }

    @Test
    void movingOrLabellingACardDoesNotInvalidateAnOpenForm() throws Exception {
        long card = createCard(owner, todo, "Draft");
        long label = create(owner, "/api/boards/" + board + "/labels", Map.of("name", "Ui", "color", "#10b981"));

        move(card, done, null).andExpect(status().isOk());
        mockMvc.perform(as(owner, put("/api/cards/" + card + "/labels/" + label))).andExpect(status().isOk());

        update(card, Map.of("title", "Edited", "version", 0))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.listId").value(done))
                .andExpect(jsonPath("$.labelIds[0]").value(label));
    }

    @Test
    void onlyAWorkspaceMemberCanBeAssignedAndLeavingUnassigns() throws Exception {
        TestUser member = join(owner, workspace, "MEMBER");
        TestUser stranger = register();
        long card = createCard(owner, todo, "Task");

        update(card, Map.of("title", "Task", "assigneeId", stranger.id(), "version", 0))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("assigneeId"));
        update(card, Map.of("title", "Task", "assigneeId", member.id(), "version", 0))
                .andExpect(jsonPath("$.assignee.username").value(member.username()));

        mockMvc.perform(as(owner, delete("/api/workspaces/" + workspace + "/members/" + member.id())))
                .andExpect(status().isNoContent());

        mockMvc.perform(as(owner, get("/api/cards/" + card))).andExpect(jsonPath("$.assignee").doesNotExist());
    }

    @Test
    void theBoardShowsChecklistProgressAndHidesArchivedCards() throws Exception {
        long card = createCard(owner, todo, "Task");
        long item = create(owner, "/api/cards/" + card + "/checklist", Map.of("text", "one"));
        create(owner, "/api/cards/" + card + "/checklist", Map.of("text", "two"));
        mockMvc.perform(as(owner, withJson(
                        org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                                .patch("/api/checklist/" + item), Map.of("done", true))))
                .andExpect(jsonPath("$.done").value(true));

        JsonNode summary = cardsOf(todo).get(0);
        assertThat(summary.get("checklistTotal").asInt()).isEqualTo(2);
        assertThat(summary.get("checklistDone").asInt()).isEqualTo(1);

        mockMvc.perform(as(owner, org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                .post("/api/cards/" + card + "/archive"))).andExpect(jsonPath("$.archived").value(true));
        assertThat(cardsOf(todo)).isEmpty();
    }

    private ResultActions move(long card, long list, Long after) throws Exception {
        Map<String, Object> body = new HashMap<>();
        body.put("listId", list);
        body.put("afterCardId", after);
        return mockMvc.perform(as(owner, withJson(put("/api/cards/" + card + "/position"), body)));
    }

    private ResultActions update(long card, Map<String, Object> body) throws Exception {
        return mockMvc.perform(as(owner, withJson(put("/api/cards/" + card), body)));
    }

    private List<JsonNode> cardsOf(long list) throws Exception {
        JsonNode body = json(mockMvc.perform(as(owner, get("/api/boards/" + board)))
                .andReturn().getResponse().getContentAsString());
        List<JsonNode> cards = new ArrayList<>();
        body.get("lists").forEach(column -> {
            if (column.get("id").asLong() == list) {
                column.get("cards").forEach(cards::add);
            }
        });
        return cards;
    }

    private List<String> titles(long list) throws Exception {
        return cardsOf(list).stream().map(card -> card.get("title").asText()).toList();
    }
}
