package com.amine.taskflow.notification;

import com.amine.taskflow.comment.UsersMentionedEvent;
import com.amine.taskflow.common.event.BoardEvent;
import com.amine.taskflow.common.event.BoardEventType;
import com.amine.taskflow.user.UserRepository;
import java.util.HashMap;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/** Turns what happens on the boards into notifications, in the same transaction. */
@Component
@RequiredArgsConstructor
class NotificationTriggers {

    private final NotificationService notifications;
    private final UserRepository users;

    @EventListener
    void onBoardEvent(BoardEvent event) {
        if (event.type() != BoardEventType.CARD_ASSIGNED) {
            return;
        }
        Long assigneeId = (Long) event.payload().get("assigneeId");
        // no need to tell people what they just did themselves
        if (!assigneeId.equals(event.actorId())) {
            notifications.notify(assigneeId, NotificationType.ASSIGNED,
                    payload(event.boardId(), event.cardId(), (String) event.payload().get("title"), event.actorId()));
        }
    }

    @EventListener
    void onMention(UsersMentionedEvent event) {
        Map<String, Object> payload =
                payload(event.boardId(), event.cardId(), event.cardTitle(), event.authorId());
        event.userIds().forEach(id -> notifications.notify(id, NotificationType.MENTIONED, payload));
    }

    private Map<String, Object> payload(Long boardId, Long cardId, String cardTitle, Long actorId) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("boardId", boardId);
        payload.put("cardId", cardId);
        payload.put("cardTitle", cardTitle);
        users.findById(actorId).ifPresent(actor -> payload.put("actor", actor.getUsername()));
        return payload;
    }
}
