package com.amine.taskflow.card.dto;

import com.amine.taskflow.checklist.dto.ChecklistItemResponse;
import com.amine.taskflow.user.dto.UserSummary;
import java.time.Instant;
import java.util.List;

public record CardDetail(Long id, Long boardId, Long listId, String title, String description, Instant dueDate,
        UserSummary assignee, List<Long> labelIds, List<ChecklistItemResponse> checklist, boolean archived,
        long version, Instant createdAt, Instant updatedAt) {
}
