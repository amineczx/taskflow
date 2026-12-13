package com.amine.taskflow.realtime;

import com.amine.taskflow.common.event.BoardEventType;
import java.util.Map;

/** What subscribers of a board receive: what changed, so that they can refresh it. */
public record BoardMessage(BoardEventType type, Long boardId, Long cardId, Long actorId,
        Map<String, Object> payload) {
}
