package com.amine.taskflow.comment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItems;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.amine.taskflow.notification.DueSoonJob;
import com.amine.taskflow.support.AbstractIntegrationTest;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class CollaborationIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private DueSoonJob dueSoonJob;

    private TestUser owner;
    private TestUser member;
    private TestUser viewer;
    private long board;
    private long list;
    private long card;

    @BeforeEach
    void createACardSharedByATeam() throws Exception {
        owner = register();
        long workspace = createWorkspace(owner);
        member = join(owner, workspace, "MEMBER");
        viewer = join(owner, workspace, "VIEWER");
        board = createBoard(owner, workspace);
        list = createList(owner, board, "To do");
        card = createCard(owner, list, "Release");
    }

    @Test
    void onlyTheAuthorEditsOrDeletesAComment() throws Exception {
        long comment = create(member, "/api/cards/" + card + "/comments", Map.of("content", "First"));

        mockMvc.perform(as(owner, withJson(patch("/api/comments/" + comment), Map.of("content", "Changed"))))
                .andExpect(status().isForbidden());
        mockMvc.perform(as(owner, delete("/api/comments/" + comment))).andExpect(status().isForbidden());
        mockMvc.perform(as(member, withJson(patch("/api/comments/" + comment), Map.of("content", "Changed"))))
                .andExpect(jsonPath("$.content").value("Changed"))
                .andExpect(jsonPath("$.editedAt").exists());
        mockMvc.perform(as(viewer, get("/api/cards/" + card + "/comments")))
                .andExpect(jsonPath("$.totalElements").value(1));
        mockMvc.perform(as(viewer, jsonPost("/api/cards/" + card + "/comments", Map.of("content", "No"))))
                .andExpect(status().isForbidden());
        mockMvc.perform(as(member, delete("/api/comments/" + comment))).andExpect(status().isNoContent());
    }

    @Test
    void aMentionNotifiesTheMemberOnce() throws Exception {
        TestUser stranger = register();
        long comment = create(owner, "/api/cards/" + card + "/comments",
                Map.of("content", "@" + member.username() + " and @" + stranger.username()));
        mockMvc.perform(as(owner, withJson(patch("/api/comments/" + comment),
                Map.of("content", "Again @" + member.username())))).andExpect(status().isOk());

        mockMvc.perform(as(member, get("/api/notifications")))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].type").value("MENTIONED"))
                .andExpect(jsonPath("$.content[0].payload.actor").value(owner.username()));
        mockMvc.perform(as(stranger, get("/api/notifications"))).andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void assignmentNotifiesAndNotificationsAreMarkedRead() throws Exception {
        assign(card, member, null);

        String body = mockMvc.perform(as(member, get("/api/notifications?unreadOnly=true")))
                .andExpect(jsonPath("$.content[0].type").value("ASSIGNED"))
                .andReturn().getResponse().getContentAsString();
        long id = json(body).at("/content/0/id").asLong();
        mockMvc.perform(as(owner, post("/api/notifications/" + id + "/read"))).andExpect(status().isNotFound());
        mockMvc.perform(as(member, post("/api/notifications/" + id + "/read")))
                .andExpect(status().isNoContent());
        mockMvc.perform(as(member, get("/api/notifications/unread-count"))).andExpect(jsonPath("$.count").value(0));
    }

    @Test
    void aCardDueWithinADayIsRemindedOnce() throws Exception {
        assign(card, member, Instant.now().plus(5, ChronoUnit.HOURS));
        long later = createCard(owner, list, "Later");
        assign(later, member, Instant.now().plus(3, ChronoUnit.DAYS));

        dueSoonJob.run();
        dueSoonJob.run();

        String body = mockMvc.perform(as(member, get("/api/notifications")))
                .andReturn().getResponse().getContentAsString();
        assertThat(json(body).get("content").findValuesAsText("type")).filteredOn("DUE_SOON"::equals).hasSize(1);
    }

    @Test
    void theBoardAndTheCardKeepTheirHistory() throws Exception {
        assign(card, member, null);
        create(member, "/api/cards/" + card + "/comments", Map.of("content", "Done"));

        mockMvc.perform(as(viewer, get("/api/boards/" + board + "/activities?size=50")))
                .andExpect(jsonPath("$.content[0].type").value("COMMENT_ADDED"))
                .andExpect(jsonPath("$.content[0].actor.username").value(member.username()))
                .andExpect(jsonPath("$.content[*].type",
                        hasItems("BOARD_CREATED", "LIST_CREATED", "CARD_CREATED", "CARD_ASSIGNED")));
        mockMvc.perform(as(viewer, get("/api/cards/" + card + "/activities")))
                .andExpect(jsonPath("$.content[*].type", hasItems("CARD_CREATED", "CARD_UPDATED")));
    }

    @Test
    void cardsAreSearchedByTextAssigneeLabelAndDueDate() throws Exception {
        long other = createCard(owner, list, "Write 100% of the docs");
        assign(other, member, Instant.now().minus(1, ChronoUnit.DAYS));
        long label = create(owner, "/api/boards/" + board + "/labels", Map.of("name", "Docs", "color", "#000000"));
        mockMvc.perform(as(owner, put("/api/cards/" + other + "/labels/" + label))).andExpect(status().isOk());
        String base = "/api/boards/" + board + "/cards";

        expectOnly(base + "?q=releas", card);
        expectOnly(base + "?q=100%", other);
        expectOnly(base + "?assigneeId=" + member.id(), other);
        expectOnly(base + "?labelId=" + label, other);
        expectOnly(base + "?due=OVERDUE", other);
        expectOnly(base + "?due=NONE", card);
        mockMvc.perform(as(viewer, get(base + "?q=_"))).andExpect(jsonPath("$.totalElements").value(0));
    }

    private void expectOnly(String url, long expected) throws Exception {
        mockMvc.perform(as(viewer, get(url)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].id").value(expected));
    }

    private void assign(long cardId, TestUser assignee, Instant dueDate) throws Exception {
        Map<String, Object> body = new java.util.HashMap<>(Map.of(
                "title", "Release", "assigneeId", assignee.id(), "version", 0));
        if (dueDate != null) {
            body.put("dueDate", dueDate.toString());
        }
        if (cardId != card) {
            String current = mockMvc.perform(as(owner, get("/api/cards/" + cardId)))
                    .andReturn().getResponse().getContentAsString();
            body.put("title", json(current).get("title").asText());
        }
        mockMvc.perform(as(owner, withJson(put("/api/cards/" + cardId), body))).andExpect(status().isOk());
    }
}
