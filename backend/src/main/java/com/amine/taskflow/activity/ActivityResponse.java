package com.amine.taskflow.activity;

import com.amine.taskflow.common.event.BoardEventType;
import com.amine.taskflow.user.dto.UserSummary;
import java.time.Instant;
import java.util.Map;

/** {@code actor} is null once the account has been deleted. */
public record ActivityResponse(Long id, Long cardId, UserSummary actor, BoardEventType type,
        Map<String, Object> payload, Instant createdAt) {
}
