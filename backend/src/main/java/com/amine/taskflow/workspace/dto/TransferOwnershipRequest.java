package com.amine.taskflow.workspace.dto;

import jakarta.validation.constraints.NotNull;

public record TransferOwnershipRequest(@NotNull Long userId) {
}
