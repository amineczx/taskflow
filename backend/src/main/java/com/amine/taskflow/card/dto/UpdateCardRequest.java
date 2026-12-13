package com.amine.taskflow.card.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;

/**
 * Replaces the editable fields: a null description, due date or assignee clears it. {@code version}
 * is the one the client read; if the card changed since, the update is refused with 409.
 */
public record UpdateCardRequest(
        @NotBlank @Size(max = 200) String title,
        @Size(max = 10000) String description,
        Instant dueDate,
        Long assigneeId,
        @NotNull Long version) {
}
