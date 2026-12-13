package com.amine.taskflow.comment;

import java.util.Set;

public record UsersMentionedEvent(Long boardId, Long cardId, String cardTitle, Long authorId, Set<Long> userIds) {
}
