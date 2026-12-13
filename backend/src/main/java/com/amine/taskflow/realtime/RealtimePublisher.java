package com.amine.taskflow.realtime;

import com.amine.taskflow.common.event.BoardEvent;
import com.amine.taskflow.notification.NotificationCreatedEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

/** Broadcasts only what has been committed: a rolled back change is never announced. */
@Component
@RequiredArgsConstructor
class RealtimePublisher {

    private final SimpMessagingTemplate messaging;

    @TransactionalEventListener
    void onBoardEvent(BoardEvent event) {
        messaging.convertAndSend(Destinations.board(event.boardId()),
                new BoardMessage(event.type(), event.boardId(), event.cardId(), event.actorId(), event.payload()));
    }

    @TransactionalEventListener
    void onNotification(NotificationCreatedEvent event) {
        messaging.convertAndSendToUser(event.recipientId().toString(), Destinations.NOTIFICATIONS,
                event.notification());
    }
}
