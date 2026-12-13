package com.amine.taskflow.card.dto;

import com.amine.taskflow.user.dto.UserSummary;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/** What a card shows on the board. */
public record CardSummary(Long id, Long listId, String title, BigDecimal position, Instant dueDate,
        UserSummary assignee, List<Long> labelIds, boolean hasDescription, long checklistTotal,
        long checklistDone, long commentCount, long version) {
}
