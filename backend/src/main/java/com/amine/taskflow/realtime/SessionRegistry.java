package com.amine.taskflow.realtime;

import com.amine.taskflow.member.MemberRemovedEvent;
import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.WebSocketSession;

/**
 * The open connections and who owns them. Access is checked when subscribing, so when someone is
 * removed from a workspace their connections are closed: on reconnecting they are checked again.
 */
@Slf4j
@Component
class SessionRegistry {

    private final Map<String, WebSocketSession> sessions = new ConcurrentHashMap<>();
    private final Map<String, Long> owners = new ConcurrentHashMap<>();

    void opened(WebSocketSession session) {
        sessions.put(session.getId(), session);
    }

    void authenticated(String sessionId, Long userId) {
        owners.put(sessionId, userId);
    }

    void closed(String sessionId) {
        sessions.remove(sessionId);
        owners.remove(sessionId);
    }

    @TransactionalEventListener
    void onMemberRemoved(MemberRemovedEvent event) {
        owners.forEach((sessionId, userId) -> {
            WebSocketSession session = sessions.get(sessionId);
            if (userId.equals(event.userId()) && session != null) {
                try {
                    session.close(CloseStatus.POLICY_VIOLATION);
                } catch (IOException e) {
                    log.warn("Could not close WebSocket session {}", sessionId, e);
                }
            }
        });
    }
}
