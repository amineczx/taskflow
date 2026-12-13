package com.amine.taskflow.board.dto;

import java.time.Instant;

public record BoardResponse(Long id, Long workspaceId, String title, String color, boolean archived,
        Instant updatedAt) {
}
