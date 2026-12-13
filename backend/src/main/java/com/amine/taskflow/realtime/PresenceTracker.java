package com.amine.taskflow.realtime;

import com.amine.taskflow.user.UserRepository;
import com.amine.taskflow.user.dto.UserSummary;
import java.security.Principal;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.event.EventListener;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.MessageHandler;
import org.springframework.messaging.simp.SimpMessageHeaderAccessor;
import org.springframework.messaging.simp.SimpMessageType;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.messaging.simp.broker.SimpleBrokerMessageHandler;
import org.springframework.messaging.support.ExecutorChannelInterceptor;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.messaging.SessionDisconnectEvent;
import org.springframework.web.socket.messaging.SessionUnsubscribeEvent;

/** Who is looking at a board: the users subscribed to its presence destination. */
@Component
class PresenceTracker implements ExecutorChannelInterceptor {

    private record Viewer(String sessionId, String subscriptionId) {
    }

    private record Presence(Long boardId, Long userId) {
    }

    private final Map<Viewer, Presence> viewers = new ConcurrentHashMap<>();
    private final UserRepository users;
    private final SimpMessagingTemplate messaging;

    PresenceTracker(UserRepository users, @Lazy SimpMessagingTemplate messaging) {
        this.users = users;
        this.messaging = messaging;
    }

    /**
     * Runs once the broker has registered the subscription, so that the newcomer receives the list
     * that includes them.
     */
    @Override
    public void afterMessageHandled(Message<?> message, MessageChannel channel, MessageHandler handler,
            Exception failure) {
        if (failure != null || !(handler instanceof SimpleBrokerMessageHandler)) {
            return;
        }
        SimpMessageHeaderAccessor headers = SimpMessageHeaderAccessor.wrap(message);
        String destination = headers.getDestination();
        Principal user = headers.getUser();
        if (headers.getMessageType() == SimpMessageType.SUBSCRIBE && user != null
                && Destinations.isPresence(destination)) {
            Long boardId = Destinations.boardOf(destination).orElseThrow();
            viewers.put(new Viewer(headers.getSessionId(), headers.getSubscriptionId()),
                    new Presence(boardId, Long.valueOf(user.getName())));
            broadcast(boardId);
        }
    }

    @EventListener
    void onUnsubscribe(SessionUnsubscribeEvent event) {
        SimpMessageHeaderAccessor headers = SimpMessageHeaderAccessor.wrap(event.getMessage());
        Presence left = viewers.remove(new Viewer(headers.getSessionId(), headers.getSubscriptionId()));
        if (left != null) {
            broadcast(left.boardId());
        }
    }

    @EventListener
    void onDisconnect(SessionDisconnectEvent event) {
        List<Viewer> gone = viewers.keySet().stream()
                .filter(viewer -> viewer.sessionId().equals(event.getSessionId()))
                .toList();
        gone.stream()
                .map(viewers::remove)
                .filter(presence -> presence != null)
                .map(Presence::boardId)
                .distinct()
                .forEach(this::broadcast);
    }

    private void broadcast(Long boardId) {
        List<Long> userIds = viewers.values().stream()
                .filter(presence -> presence.boardId().equals(boardId))
                .map(Presence::userId)
                .distinct()
                .toList();
        List<UserSummary> present = users.findAllById(userIds).stream()
                .map(user -> new UserSummary(user.getId(), user.getUsername()))
                .sorted(Comparator.comparing(UserSummary::username))
                .toList();
        messaging.convertAndSend(Destinations.presence(boardId), present);
    }
}
