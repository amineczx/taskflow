package com.amine.taskflow.common.event;

import java.util.Map;

/**
 * Something changed on a board. Published by the services inside their transaction: the activity log
 * is written with the change itself, the WebSocket broadcast only once it is committed.
 *
 * @param cardId  the card concerned, null when there is none or when it no longer exists
 * @param payload what a human readable history needs (titles, names), never entities
 */
public record BoardEvent(Long boardId, Long actorId, BoardEventType type, Long cardId,
        Map<String, Object> payload) {
}
