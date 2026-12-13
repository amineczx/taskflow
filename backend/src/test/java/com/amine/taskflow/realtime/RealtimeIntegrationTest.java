package com.amine.taskflow.realtime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.amine.taskflow.support.AbstractIntegrationTest;
import com.fasterxml.jackson.databind.JsonNode;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Import;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.messaging.converter.MappingJackson2MessageConverter;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;
import org.springframework.messaging.simp.stomp.StompFrameHandler;
import org.springframework.messaging.simp.stomp.StompHeaders;
import org.springframework.messaging.simp.stomp.StompSession;
import org.springframework.messaging.simp.stomp.StompSessionHandlerAdapter;
import org.springframework.web.socket.WebSocketHttpHeaders;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import org.springframework.web.socket.messaging.WebSocketStompClient;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(RealtimeIntegrationTest.SequentialInboundFrames.class)
class RealtimeIntegrationTest extends AbstractIntegrationTest {

    /** One inbound thread: frames are handled in the order sent, so the tests can wait for them. */
    @TestConfiguration
    static class SequentialInboundFrames implements WebSocketMessageBrokerConfigurer {

        @Override
        public void registerStompEndpoints(StompEndpointRegistry registry) {
            // the endpoint is declared by the application
        }

        @Override
        public void configureClientInboundChannel(ChannelRegistration registration) {
            registration.taskExecutor().corePoolSize(1).maxPoolSize(1);
        }
    }

    /** A connection, and a future completed when the server refuses or closes it. */
    private record Client(StompSession session, CompletableFuture<Void> lost) {
    }

    @LocalServerPort
    private int port;

    private final WebSocketStompClient stomp = new WebSocketStompClient(new StandardWebSocketClient());
    private final List<StompSession> opened = new ArrayList<>();

    private TestUser owner;
    private TestUser member;
    private long workspace;
    private long board;
    private long list;

    @BeforeEach
    void createASharedBoard() throws Exception {
        stomp.setMessageConverter(new MappingJackson2MessageConverter());
        owner = register();
        workspace = createWorkspace(owner);
        member = join(owner, workspace, "MEMBER");
        board = createBoard(owner, workspace);
        list = createList(owner, board, "To do");
    }

    @AfterEach
    void disconnect() {
        opened.stream().filter(StompSession::isConnected).forEach(StompSession::disconnect);
    }

    @Test
    void aChangeIsBroadcastToTheSubscribersOfTheBoard() throws Exception {
        Client client = connect(member.accessToken());
        BlockingQueue<JsonNode> events = subscribe(client, "/topic/boards/" + board);
        awaitSubscriptions(client, board);

        long card = createCard(owner, list, "Live");

        JsonNode event = next(events);
        assertThat(event.get("type").asText()).isEqualTo("CARD_CREATED");
        assertThat(event.get("cardId").asLong()).isEqualTo(card);
        assertThat(event.get("actorId").asLong()).isEqualTo(owner.id());
    }

    @Test
    void notificationsArePushedToTheirRecipient() throws Exception {
        Client client = connect(member.accessToken());
        BlockingQueue<JsonNode> notifications = subscribe(client, "/user/queue/notifications");
        awaitSubscriptions(client, board);
        long card = createCard(owner, list, "Yours");

        mockMvc.perform(as(owner, withJson(put("/api/cards/" + card),
                Map.of("title", "Yours", "assigneeId", member.id(), "version", 0)))).andExpect(status().isOk());

        assertThat(next(notifications).get("type").asText()).isEqualTo("ASSIGNED");
    }

    @Test
    void presenceListsWhoIsLookingAtTheBoard() throws Exception {
        Client first = connect(owner.accessToken());
        BlockingQueue<JsonNode> presence = subscribe(first, "/topic/boards/" + board + "/presence");
        assertThat(next(presence).findValuesAsText("username")).containsExactly(owner.username());

        Client second = connect(member.accessToken());
        subscribe(second, "/topic/boards/" + board + "/presence");
        assertThat(next(presence).findValuesAsText("username"))
                .containsExactlyInAnyOrder(owner.username(), member.username());

        second.session().disconnect();
        assertThat(next(presence).findValuesAsText("username")).containsExactly(owner.username());
    }

    @Test
    void connectingNeedsAValidToken() {
        assertThatThrownBy(() -> connect(null)).isInstanceOf(ExecutionException.class);
        assertThatThrownBy(() -> connect("not.a.token")).isInstanceOf(ExecutionException.class);
    }

    @Test
    void aStrangerCannotSubscribeToTheBoard() throws Exception {
        Client stranger = connect(register().accessToken());

        subscribe(stranger, "/topic/boards/" + board);

        stranger.lost().get(5, TimeUnit.SECONDS);
    }

    @Test
    void wildcardSubscriptionsAndClientMessagesAreRefused() throws Exception {
        Client snoop = connect(member.accessToken());
        subscribe(snoop, "/topic/**");
        snoop.lost().get(5, TimeUnit.SECONDS);

        Client forger = connect(member.accessToken());
        forger.session().send("/topic/boards/" + board, Map.of("type", "CARD_DELETED"));
        forger.lost().get(5, TimeUnit.SECONDS);
    }

    @Test
    void removingAMemberClosesTheirConnection() throws Exception {
        Client client = connect(member.accessToken());
        subscribe(client, "/topic/boards/" + board);
        awaitSubscriptions(client, board);

        mockMvc.perform(as(owner, delete("/api/workspaces/" + workspace + "/members/" + member.id())))
                .andExpect(status().isNoContent());

        client.lost().get(5, TimeUnit.SECONDS);
    }

    private Client connect(String token) throws Exception {
        CompletableFuture<Void> lost = new CompletableFuture<>();
        StompHeaders headers = new StompHeaders();
        if (token != null) {
            headers.add("Authorization", "Bearer " + token);
        }
        StompSession session = stomp.connectAsync("ws://localhost:" + port + "/ws", (WebSocketHttpHeaders) null,
                headers, new StompSessionHandlerAdapter() {
                    @Override
                    public void handleFrame(StompHeaders frame, Object payload) {
                        lost.complete(null);
                    }

                    @Override
                    public void handleTransportError(StompSession failed, Throwable exception) {
                        lost.complete(null);
                    }
                }).get(5, TimeUnit.SECONDS);
        opened.add(session);
        return new Client(session, lost);
    }

    private BlockingQueue<JsonNode> subscribe(Client client, String destination) {
        BlockingQueue<JsonNode> received = new LinkedBlockingQueue<>();
        client.session().subscribe(destination, new StompFrameHandler() {
            @Override
            public Type getPayloadType(StompHeaders headers) {
                return JsonNode.class;
            }

            @Override
            public void handleFrame(StompHeaders headers, Object payload) {
                received.add((JsonNode) payload);
            }
        });
        return received;
    }

    /** Frames are processed in order: once presence answers, the earlier subscriptions are in place. */
    private void awaitSubscriptions(Client client, long boardId) throws InterruptedException {
        next(subscribe(client, "/topic/boards/" + boardId + "/presence"));
    }

    private static JsonNode next(BlockingQueue<JsonNode> queue) throws InterruptedException {
        JsonNode message = queue.poll(5, TimeUnit.SECONDS);
        assertThat(message).as("a message within five seconds").isNotNull();
        return message;
    }
}
